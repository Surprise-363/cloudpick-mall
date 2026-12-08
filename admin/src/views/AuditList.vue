<template>
  <div class="audits">
    <div class="page-head">
      <div>
        <h2>商品审核</h2>
        <p>商品修改、上下架与删除需另一管理员审核后生效</p>
      </div>
      <el-tag v-if="pendingCount > 0" type="warning" effect="light" size="large">
        待审核 {{ pendingCount }} 条
      </el-tag>
    </div>

    <div class="card-panel">
      <div class="filter-row">
        <el-radio-group v-model="statusFilter" @change="search">
          <el-radio-button value="0">待审核</el-radio-button>
          <el-radio-button value="1">已通过</el-radio-button>
          <el-radio-button value="2">已拒绝</el-radio-button>
          <el-radio-button value="">全部</el-radio-button>
        </el-radio-group>
        <div class="spacer"></div>
        <span class="count">共 {{ total }} 条申请</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="商品" min-width="220">
          <template #default="{ row }">
            <div class="product-cell">
              <span class="product-name">{{ row.productName || '商品 #' + row.productId }}</span>
              <span class="product-id">ID {{ row.productId }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="变更类型" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="actionTagType(row.action)" effect="light">{{ actionLabel(row.action) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submitterName" label="提交人" width="110" />
        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审核信息" min-width="200">
          <template #default="{ row }">
            <template v-if="row.status !== 0">
              <span class="reviewer">{{ row.reviewerName || '—' }}</span>
              <span class="comment" v-if="row.reviewComment">：{{ row.reviewComment }}</span>
            </template>
            <span v-else class="waiting">等待审核</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <template v-if="row.status === 0">
              <el-button link type="success" @click="approve(row)">通过</el-button>
              <el-button link type="danger" @click="reject(row)">驳回</el-button>
            </template>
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

    <el-dialog v-model="dialog" title="审核详情" width="760px" top="6vh" destroy-on-close>
      <template v-if="detail">
        <div class="detail-head">
          <div>
            <div class="detail-title">{{ detail.productName }} · {{ actionLabel(detail.action) }}</div>
            <div class="detail-meta">
              提交人 {{ detail.submitterName || '—' }} · {{ fmt(detail.createdAt) }}
            </div>
          </div>
          <el-tag :type="statusTagType(detail.status)" effect="light">{{ statusLabel(detail.status) }}</el-tag>
        </div>

        <el-alert
          v-if="detail.action === 'DELETE' && detail.status === 0"
          title="审核通过后，该商品及其规格将被删除，相关购物车条目也会清理。"
          type="warning"
          :closable="false"
          show-icon
          class="audit-alert"
        />
        <el-alert
          v-if="detail.action === 'STATUS' && detail.status === 0"
          :title="'申请将商品状态调整为「' + (payload.status === 1 ? '上架' : '下架') + '」'"
          type="info"
          :closable="false"
          show-icon
          class="audit-alert"
        />

        <template v-if="detail.action === 'UPDATE'">
          <div class="section-title">变更对比</div>
          <el-table :data="compareRows" size="small">
            <el-table-column prop="label" label="字段" width="110" />
            <el-table-column prop="before" label="当前值" min-width="200">
              <template #default="{ row }">{{ row.before || '—' }}</template>
            </el-table-column>
            <el-table-column prop="after" label="审核后" min-width="200">
              <template #default="{ row }">{{ row.after || '—' }}</template>
            </el-table-column>
          </el-table>

          <div class="section-title">审核后商品主图</div>
          <img class="preview-cover" :src="payload.cover" />
        </template>

        <div class="detail-foot" v-if="detail.status !== 0">
          审核人 {{ detail.reviewerName || '—' }} · {{ fmt(detail.reviewedAt) }}
          <span v-if="detail.reviewComment"> · 意见：{{ detail.reviewComment }}</span>
        </div>
      </template>

      <template #footer>
        <el-button @click="dialog = false">关闭</el-button>
        <template v-if="detail && detail.status === 0">
          <el-button type="danger" plain @click="reject(detail)">驳回</el-button>
          <el-button type="primary" @click="approve(detail)">通过审核</el-button>
        </template>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import dayjs from 'dayjs';
import {
  getAudits,
  getAudit,
  getPendingAuditCount,
  approveAudit,
  rejectAudit,
  getProduct
} from '../api';

const rows = ref([]);
const total = ref(0);
const loading = ref(false);
const pendingCount = ref(0);
const statusFilter = ref('0');
const query = reactive({ page: 1, size: 10 });

const dialog = ref(false);
const detail = ref(null);
const payload = ref({});
const currentProduct = ref(null);
const currentSkus = ref([]);

const actionLabels = { UPDATE: '修改', STATUS: '上下架', DELETE: '删除' };
const statusLabels = { 0: '待审核', 1: '已通过', 2: '已拒绝' };

const compareRows = computed(() => {
  const p = payload.value || {};
  const current = currentProduct.value;
  if (!detail.value || detail.value.action !== 'UPDATE') {
    return [];
  }
  return [
    { label: '商品名称', before: current?.name, after: p.name },
    { label: '副标题', before: current?.subtitle, after: p.subtitle },
    { label: '售价', before: current ? '¥' + money(current.price) : '', after: '¥' + money(p.price) },
    {
      label: '划线价',
      before: current?.originalPrice ? '¥' + money(current.originalPrice) : '—',
      after: p.originalPrice ? '¥' + money(p.originalPrice) : '—'
    },
    { label: '状态', before: current?.status === 1 ? '上架' : '下架', after: p.status === 1 ? '上架' : '下架' },
    { label: '规格', before: skuSummary(currentSkus.value), after: skuSummary(p.skus) }
  ];
});

function actionLabel(action) {
  return actionLabels[action] || action;
}

function statusLabel(status) {
  return statusLabels[status] || '未知';
}

function actionTagType(action) {
  return { UPDATE: 'primary', STATUS: 'warning', DELETE: 'danger' }[action] || 'info';
}

function statusTagType(status) {
  return { 0: 'warning', 1: 'success', 2: 'danger' }[status] || 'info';
}

function money(v) {
  return Number(v || 0).toFixed(2);
}

function fmt(v) {
  return v ? dayjs(v).format('YYYY-MM-DD HH:mm') : '—';
}

function skuSummary(skus) {
  return (skus || []).map((s) => `${s.name} ¥${money(s.price)} / ${s.stock}件`).join('；');
}

async function load() {
  loading.value = true;
  try {
    const [data, count] = await Promise.all([
      getAudits({
        page: query.page,
        size: query.size,
        status: statusFilter.value === '' ? undefined : Number(statusFilter.value)
      }),
      getPendingAuditCount().catch(() => pendingCount.value)
    ]);
    rows.value = data.records || [];
    total.value = data.total || 0;
    pendingCount.value = Number(count || 0);
  } finally {
    loading.value = false;
  }
}

function search() {
  query.page = 1;
  load();
}

async function openDetail(row) {
  detail.value = await getAudit(row.id);
  try {
    payload.value = detail.value.payload ? JSON.parse(detail.value.payload) : {};
  } catch (e) {
    payload.value = {};
  }
  currentProduct.value = null;
  currentSkus.value = [];
  if (detail.value.action !== 'DELETE') {
    try {
      const data = await getProduct(detail.value.productId);
      currentProduct.value = data.product;
      currentSkus.value = data.skus || [];
    } catch (e) {
      currentProduct.value = null;
    }
  }
  dialog.value = true;
}

async function approve(row) {
  let comment = '';
  try {
    const res = await ElMessageBox.prompt('审核意见（可选）', '通过审核', {
      confirmButtonText: '通过',
      cancelButtonText: '取消',
      inputPlaceholder: '可选，填写审核备注'
    });
    comment = res.value || '';
  } catch (e) {
    return;
  }
  await approveAudit(row.id, comment);
  ElMessage.success('审核通过，变更已生效');
  dialog.value = false;
  load();
}

async function reject(row) {
  let comment = '';
  try {
    const res = await ElMessageBox.prompt('请填写驳回原因', '驳回申请', {
      confirmButtonText: '驳回',
      cancelButtonText: '取消',
      inputPlaceholder: '必填',
      inputValidator: (value) => (value && value.trim() ? true : '请填写驳回原因')
    });
    comment = res.value.trim();
  } catch (e) {
    return;
  }
  await rejectAudit(row.id, comment);
  ElMessage.success('已驳回该变更申请');
  dialog.value = false;
  load();
}

onMounted(load);
</script>

<style scoped>
.filter-row {
  display: flex;
  align-items: center;
  padding: 18px 20px;
}

.spacer {
  flex: 1;
}

.count {
  font-size: 13px;
  color: #8b90a0;
}

.product-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.product-name {
  font-weight: 600;
}

.product-id {
  font-size: 12px;
  color: #a4a9b8;
}

.reviewer {
  color: #4a5060;
}

.comment {
  color: #8b90a0;
  font-size: 12px;
}

.waiting {
  color: #b4b9c8;
  font-size: 12px;
}

.detail-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f1f6;
}

.detail-title {
  font-size: 16px;
  font-weight: 700;
}

.detail-meta {
  margin-top: 5px;
  font-size: 12px;
  color: #a4a9b8;
}

.audit-alert {
  margin-top: 16px;
}

.section-title {
  margin: 20px 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: #4a5060;
}

.preview-cover {
  width: 110px;
  height: 110px;
  border-radius: 10px;
  object-fit: cover;
  background: #f1f2f6;
  margin-top: 4px;
}

.detail-foot {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid #f0f1f6;
  font-size: 12px;
  color: #8b90a0;
}
</style>