<template>
  <div class="settings">
    <div class="page-head">
      <div>
        <h2>系统设置</h2>
        <p>商城基础信息、交易规则与自动化任务</p>
      </div>
      <el-button type="primary" :loading="saving" @click="save">保存设置</el-button>
    </div>

    <div class="grid">
      <div class="card-panel panel">
        <div class="panel-head">
          <h3>基础信息</h3>
          <p>展示在小程序端的商城信息</p>
        </div>
        <el-form :model="form" label-width="110px">
          <el-form-item label="商城名称">
            <el-input v-model="form.mallName" maxlength="30" placeholder="云选商城" />
          </el-form-item>
          <el-form-item label="客服电话">
            <el-input v-model="form.servicePhone" maxlength="30" placeholder="400-800-8888" />
          </el-form-item>
          <el-form-item label="服务时间">
            <el-input v-model="form.serviceHours" maxlength="60" placeholder="每日 9:00 - 21:00" />
          </el-form-item>
          <el-form-item label="关于文案">
            <el-input v-model="form.aboutText" type="textarea" :rows="3" maxlength="200" show-word-limit />
          </el-form-item>
        </el-form>
      </div>

      <div class="card-panel panel">
        <div class="panel-head">
          <h3>交易规则</h3>
          <p>运费、包邮与订单自动化参数</p>
        </div>
        <el-form :model="form" label-width="150px">
          <el-form-item label="运费金额（元）">
            <el-input-number v-model="form.freightAmount" :min="0" :max="999" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="包邮门槛（元）">
            <el-input-number v-model="form.freeFreightThreshold" :min="0" :max="99999" :precision="2" controls-position="right" style="width: 100%" />
            <div class="tip">商品金额达到门槛时免运费，填 0 表示不包邮</div>
          </el-form-item>
          <el-form-item label="待付款超时（分钟）">
            <el-input-number v-model="form.orderTimeoutMinutes" :min="1" :max="1440" controls-position="right" style="width: 100%" />
            <div class="tip">超时未支付订单将被自动关闭并回滚库存</div>
          </el-form-item>
          <el-form-item label="自动确认收货（天）">
            <el-input-number v-model="form.autoConfirmDays" :min="1" :max="30" controls-position="right" style="width: 100%" />
            <div class="tip">发货后超过该天数未确认收货，自动完成订单</div>
          </el-form-item>
        </el-form>
      </div>
    </div>

    <div class="card-panel panel jobs">
      <div class="panel-head">
        <h3>定时任务</h3>
        <p>服务端每 1 分钟自动检查一次，也可手动触发</p>
      </div>
      <div class="job-row">
        <div class="job-info">
          <div class="job-name">超时未支付自动关单</div>
          <div class="job-desc">关闭创建超过 {{ form.orderTimeoutMinutes }} 分钟的待付款订单，并回滚 SKU 与商品库存</div>
        </div>
        <el-tag type="success" effect="light">运行中</el-tag>
      </div>
      <div class="job-row">
        <div class="job-info">
          <div class="job-name">发货后自动确认收货</div>
          <div class="job-desc">发货超过 {{ form.autoConfirmDays }} 天仍未确认收货的订单，自动完成交易</div>
        </div>
        <el-tag type="success" effect="light">运行中</el-tag>
      </div>
      <div class="job-actions">
        <span class="job-result" v-if="lastResult">上次执行：关闭 {{ lastResult.closed }} 笔，自动确认 {{ lastResult.confirmed }} 笔</span>
        <el-button :loading="running" @click="triggerJobs">立即执行</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { getConfig, saveConfig, runJobs } from '../api';

const saving = ref(false);
const running = ref(false);
const lastResult = ref(null);

const form = reactive({
  mallName: '',
  servicePhone: '',
  serviceHours: '',
  aboutText: '',
  freightAmount: 8,
  freeFreightThreshold: 99,
  orderTimeoutMinutes: 30,
  autoConfirmDays: 7
});

async function load() {
  const data = await getConfig();
  form.mallName = data.mallName || '';
  form.servicePhone = data.servicePhone || '';
  form.serviceHours = data.serviceHours || '';
  form.aboutText = data.aboutText || '';
  form.freightAmount = Number(data.freightAmount || 0);
  form.freeFreightThreshold = Number(data.freeFreightThreshold || 0);
  form.orderTimeoutMinutes = Number(data.orderTimeoutMinutes || 30);
  form.autoConfirmDays = Number(data.autoConfirmDays || 7);
}

async function save() {
  if (!form.mallName.trim()) {
    ElMessage.warning('请填写商城名称');
    return;
  }
  saving.value = true;
  try {
    await saveConfig({
      mallName: form.mallName.trim(),
      servicePhone: form.servicePhone.trim(),
      serviceHours: form.serviceHours.trim(),
      aboutText: form.aboutText.trim(),
      freightAmount: Number(form.freightAmount).toFixed(2),
      freeFreightThreshold: Number(form.freeFreightThreshold).toFixed(2),
      orderTimeoutMinutes: String(form.orderTimeoutMinutes),
      autoConfirmDays: String(form.autoConfirmDays)
    });
    ElMessage.success('设置已保存，小程序下次启动时生效');
  } finally {
    saving.value = false;
  }
}

async function triggerJobs() {
  running.value = true;
  try {
    lastResult.value = await runJobs();
    ElMessage.success(`执行完成：关闭 ${lastResult.value.closed} 笔，自动确认 ${lastResult.value.confirmed} 笔`);
  } finally {
    running.value = false;
  }
}

onMounted(load);
</script>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.panel {
  padding: 22px 24px;
}

.panel-head {
  margin-bottom: 20px;
}

.panel-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
}

.panel-head p {
  margin: 4px 0 0;
  font-size: 12px;
  color: #a4a9b8;
}

.tip {
  width: 100%;
  margin-top: 4px;
  font-size: 12px;
  color: #b4b9c8;
}

.jobs {
  margin-top: 18px;
}

.job-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 16px 0;
  border-bottom: 1px solid #f2f3f7;
}

.job-row:last-of-type {
  border-bottom: none;
}

.job-name {
  font-size: 14px;
  font-weight: 600;
}

.job-desc {
  margin-top: 5px;
  font-size: 12px;
  color: #8b90a0;
}

.job-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 16px;
  padding-top: 14px;
}

.job-result {
  font-size: 12px;
  color: #8b90a0;
}

@media (max-width: 1280px) {
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>