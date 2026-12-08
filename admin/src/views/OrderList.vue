<template>
  <div class="orders">
    <div class="page-head">
      <div>
        <h2>订单管理</h2>
        <p>跟踪订单全流程，及时处理发货与售后</p>
      </div>
    </div>

    <div class="card-panel">
      <div class="filter-row">
        <el-radio-group v-model="statusFilter" @change="search">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="0">待付款</el-radio-button>
          <el-radio-button value="1">待发货</el-radio-button>
          <el-radio-button value="2">待收货</el-radio-button>
          <el-radio-button value="3">已完成</el-radio-button>
          <el-radio-button value="4">已取消</el-radio-button>
        </el-radio-group>
      </div>

      <div class="toolbar">
        <el-input
          v-model="query.orderNo"
          placeholder="搜索订单号"
          clearable
          style="width: 240px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-button type="primary" plain @click="search">查询</el-button>
        <div class="spacer"></div>
        <span class="count">共 {{ total }} 笔订单</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" min-width="180" />
        <el-table-column label="用户" min-width="140">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="avatar-circle">{{ (row.nickname || '云').slice(0, 1) }}</span>
              <span>{{ row.nickname || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="180">
          <template #default="{ row }">
            <div class="goods-cell">
              <img v-if="row.cover" class="thumb" :src="row.cover" />
              <span class="item-count">共 {{ row.itemCount }} 件</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="实付金额" width="120">
          <template #default="{ row }">
            <span class="amount">¥{{ money(row.payAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="下单时间" width="170">
          <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">详情</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="openShip(row)">发货</el-button>
            <el-button v-if="row.status === 0 || row.status === 1" link type="danger" @click="closeHandler(row)">
              关闭
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row" style="padding: 18px 20px">
        <el-pagination
          v-model:current-page="query.page"
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="query.size"
          @current-change="load"
        />
      </div>
    </div>

    <el-drawer v-model="drawer" title="订单详情" size="560px">
      <div v-if="current" class="detail-body">
        <div class="detail-head">
          <div>
            <div class="detail-no">{{ current.orderNo }}</div>
            <div class="detail-time">下单时间 {{ fmt(current.createdAt) }}</div>
          </div>
          <el-tag :type="statusType(current.status)" effect="light">{{ statusText(current.status) }}</el-tag>
        </div>

        <el-steps v-if="current.status !== 4" :active="stepActive" finish-status="success" align-center class="steps">
          <el-step title="提交订单" />
          <el-step title="完成支付" />
          <el-step title="商家发货" />
          <el-step title="交易完成" />
        </el-steps>
        <el-alert v-else title="该订单已取消，库存已回滚" type="info" :closable="false" show-icon />

        <div class="detail-card">
          <div class="detail-label">收货信息</div>
          <div class="receiver">{{ current.receiver }} <span>{{ current.phone }}</span></div>
          <div class="address">{{ current.address }}</div>
        </div>

        <div class="detail-card">
          <div class="detail-label">商品清单</div>
          <el-table :data="current.items" size="small">
            <el-table-column label="商品" min-width="180">
              <template #default="{ row }">
                <div class="goods-cell">
                  <img class="thumb" :src="row.cover" />
                  <div>
                    <div class="goods-name">{{ row.productName }}</div>
                    <div class="goods-sku">{{ row.skuName }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="单价" width="90">
              <template #default="{ row }">¥{{ money(row.price) }}</template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="60" />
            <el-table-column label="小计" width="90">
              <template #default="{ row }">¥{{ money(row.total) }}</template>
            </el-table-column>
          </el-table>
        </div>

        <div class="detail-card">
          <div class="detail-label">订单信息</div>
          <div class="info-row"><span>实付金额</span><b class="amount">¥{{ money(current.payAmount) }}</b></div>
          <div class="info-row"><span>运费</span><span>¥{{ money(current.freight) }}</span></div>
          <div class="info-row" v-if="current.remark"><span>买家备注</span><span>{{ current.remark }}</span></div>
          <div class="info-row" v-if="current.payTime"><span>支付时间</span><span>{{ fmt(current.payTime) }}</span></div>
          <div class="info-row" v-if="current.shipTime"><span>发货时间</span><span>{{ fmt(current.shipTime) }}</span></div>
          <div class="info-row" v-if="current.trackingNo">
            <span>物流信息</span><span>{{ current.trackingCompany }} {{ current.trackingNo }}</span>
          </div>
          <div class="info-row" v-if="current.finishTime"><span>完成时间</span><span>{{ fmt(current.finishTime) }}</span></div>
        </div>

        <div class="detail-actions" v-if="current.status === 0 || current.status === 1">
          <el-button v-if="current.status === 1" type="primary" @click="openShip(current)">立即发货</el-button>
          <el-button type="danger" plain @click="closeHandler(current)">关闭订单</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="shipDialog" title="订单发货" width="420px">
      <el-form :model="shipForm" label-width="86px">
        <el-form-item label="物流公司" required>
          <el-select v-model="shipForm.company" placeholder="请选择物流公司" style="width: 100%">
            <el-option v-for="c in companies" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="运单号" required>
          <el-input v-model="shipForm.trackingNo" placeholder="请输入运单号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipDialog = false">取消</el-button>
        <el-button type="primary" :loading="shipping" @click="submitShip">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search } from '@element-plus/icons-vue';
import dayjs from 'dayjs';
import { getOrders, getOrder, shipOrder, closeOrder } from '../api';

const rows = ref([]);
const total = ref(0);
const loading = ref(false);
const drawer = ref(false);
const current = ref(null);
const statusFilter = ref('');

const query = reactive({ page: 1, size: 10, orderNo: '' });

const shipDialog = ref(false);
const shipping = ref(false);
const shipForm = reactive({ company: '顺丰速运', trackingNo: '' });
const companies = ['顺丰速运', '中通快递', '圆通速递', '韵达快递', '京东物流', '邮政EMS'];

const stepActive = ref(1);

function money(v) {
  return Number(v || 0).toFixed(2);
}

function fmt(v) {
  return v ? dayjs(v).format('YYYY-MM-DD HH:mm') : '—';
}

function statusText(status) {
  return { 0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已取消' }[status] || '未知';
}

function statusType(status) {
  return { 0: 'warning', 1: 'primary', 2: 'info', 3: 'success', 4: 'info' }[status] || 'info';
}

async function load() {
  loading.value = true;
  try {
    const data = await getOrders({
      page: query.page,
      size: query.size,
      orderNo: query.orderNo || undefined,
      status: statusFilter.value === '' ? undefined : Number(statusFilter.value)
    });
    rows.value = data.records || [];
    total.value = data.total || 0;
  } finally {
    loading.value = false;
  }
}

function search() {
  query.page = 1;
  load();
}

async function openDetail(id) {
  current.value = await getOrder(id);
  stepActive.value = Math.min(Math.max((current.value.status || 0) + 1, 1), 4);
  drawer.value = true;
}

function openShip(row) {
  shipForm.company = '顺丰速运';
  shipForm.trackingNo = '';
  current.value = row;
  shipDialog.value = true;
}

async function submitShip() {
  if (!shipForm.company || !shipForm.trackingNo.trim()) {
    ElMessage.warning('请填写物流公司和运单号');
    return;
  }
  shipping.value = true;
  try {
    await shipOrder(current.value.id, {
      company: shipForm.company,
      trackingNo: shipForm.trackingNo.trim()
    });
    ElMessage.success('发货成功');
    shipDialog.value = false;
    load();
    if (drawer.value && current.value?.id) {
      current.value = await getOrder(current.value.id);
      stepActive.value = Math.min(current.value.status + 1, 4);
    }
  } finally {
    shipping.value = false;
  }
}

async function closeHandler(row) {
  await ElMessageBox.confirm(`确定要关闭订单 ${row.orderNo} 吗？关闭后将回滚库存。`, '关闭订单', {
    type: 'warning',
    confirmButtonText: '关闭订单',
    confirmButtonClass: 'el-button--danger'
  });
  await closeOrder(row.id);
  ElMessage.success('订单已关闭');
  load();
  if (drawer.value && current.value?.id === row.id) {
    current.value = await getOrder(row.id);
  }
}

onMounted(load);
</script>

<style scoped>
.filter-row {
  padding: 18px 20px 0;
}

.count {
  font-size: 13px;
  color: #8b90a0;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.goods-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.goods-name {
  font-size: 13px;
  font-weight: 500;
}

.goods-sku {
  margin-top: 2px;
  font-size: 12px;
  color: #a4a9b8;
}

.item-count {
  font-size: 12px;
  color: #8b90a0;
}

.amount {
  color: #ff5a3c;
  font-weight: 600;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding-bottom: 18px;
  border-bottom: 1px solid #f0f1f6;
}

.detail-no {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.detail-time {
  margin-top: 6px;
  font-size: 12px;
  color: #a4a9b8;
}

.steps {
  margin: 26px 0 10px;
}

.detail-card {
  background: #fafafd;
  border-radius: 12px;
  padding: 16px 18px;
  margin-top: 16px;
}

.detail-label {
  font-size: 12px;
  color: #a4a9b8;
  margin-bottom: 10px;
}

.receiver {
  font-size: 15px;
  font-weight: 600;
}

.receiver span {
  margin-left: 10px;
  font-size: 13px;
  font-weight: 400;
  color: #6a7080;
}

.address {
  margin-top: 6px;
  font-size: 13px;
  color: #6a7080;
  line-height: 1.6;
}

.info-row {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  padding: 8px 0;
  font-size: 13px;
  color: #4a5060;
}

.info-row span:first-child {
  color: #8b90a0;
  flex-shrink: 0;
}

.info-row b.amount {
  font-size: 15px;
}

.detail-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}
</style>