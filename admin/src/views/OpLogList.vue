<template>
  <div class="logs">
    <div class="page-head">
      <div>
        <h2>操作日志</h2>
        <p>记录商品与审核相关的后台操作，便于追溯</p>
      </div>
    </div>

    <div class="card-panel">
      <div class="toolbar">
        <el-select v-model="query.module" placeholder="全部模块" clearable style="width: 150px" @change="search">
          <el-option label="商品" value="PRODUCT" />
          <el-option label="审核" value="AUDIT" />
        </el-select>
        <el-button type="primary" plain @click="search">查询</el-button>
        <div class="spacer"></div>
        <span class="count">共 {{ total }} 条记录</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="adminName" label="操作人" width="120" />
        <el-table-column label="模块" width="90">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ moduleLabel(row.module) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="动作" width="130">
          <template #default="{ row }">
            <el-tag size="small" :type="actionType(row.action)" effect="light">{{ actionLabel(row.action) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作对象" min-width="200">
          <template #default="{ row }">
            <span class="target">{{ row.targetName || '—' }}</span>
            <span class="target-id" v-if="row.targetId">#{{ row.targetId }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130">
          <template #default="{ row }">{{ row.ip || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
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

    <el-dialog v-model="dialog" title="日志详情" width="640px" destroy-on-close>
      <template v-if="current">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="操作时间">{{ fmt(current.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="操作人">{{ current.adminName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="模块">{{ moduleLabel(current.module) }}</el-descriptions-item>
          <el-descriptions-item label="动作">{{ actionLabel(current.action) }}</el-descriptions-item>
          <el-descriptions-item label="操作对象">
            {{ current.targetName || '—' }}{{ current.targetId ? ' #' + current.targetId : '' }}
          </el-descriptions-item>
          <el-descriptions-item label="IP">{{ current.ip || '—' }}</el-descriptions-item>
        </el-descriptions>
        <div class="detail-title">变更内容</div>
        <pre class="detail-json">{{ prettyDetail }}</pre>
      </template>
      <template #footer>
        <el-button @click="dialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import dayjs from 'dayjs';
import { getLogs } from '../api';

const rows = ref([]);
const total = ref(0);
const loading = ref(false);
const query = reactive({ page: 1, size: 10, module: '' });
const dialog = ref(false);
const current = ref(null);

const actionLabels = {
  CREATE: '创建商品',
  SUBMIT_UPDATE: '提交修改',
  SUBMIT_STATUS: '提交上下架',
  SUBMIT_DELETE: '提交删除',
  UPDATE_APPLIED: '修改生效',
  STATUS_APPLIED: '上下架生效',
  DELETE_APPLIED: '删除生效',
  APPROVE: '审核通过',
  REJECT: '审核驳回'
};

const prettyDetail = computed(() => {
  if (!current.value || !current.value.detail) {
    return '暂无变更内容';
  }
  try {
    return JSON.stringify(JSON.parse(current.value.detail), null, 2);
  } catch (e) {
    return current.value.detail;
  }
});

function moduleLabel(module) {
  return { PRODUCT: '商品', AUDIT: '审核' }[module] || module || '—';
}

function actionLabel(action) {
  return actionLabels[action] || action;
}

function actionType(action) {
  if (action === 'APPROVE' || action.endsWith('_APPLIED')) return 'success';
  if (action === 'REJECT' || action === 'SUBMIT_DELETE') return 'danger';
  if (action === 'CREATE') return 'primary';
  return 'warning';
}

function fmt(v) {
  return v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '—';
}

async function load() {
  loading.value = true;
  try {
    const data = await getLogs({
      page: query.page,
      size: query.size,
      module: query.module || undefined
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

function openDetail(row) {
  current.value = row;
  dialog.value = true;
}

onMounted(load);
</script>

<style scoped>
.count {
  font-size: 13px;
  color: #8b90a0;
}

.target {
  font-weight: 500;
}

.target-id {
  margin-left: 6px;
  font-size: 12px;
  color: #a4a9b8;
}

.detail-title {
  margin: 18px 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: #4a5060;
}

.detail-json {
  margin: 0;
  max-height: 320px;
  overflow: auto;
  padding: 14px 16px;
  border-radius: 10px;
  background: #f7f8fc;
  color: #3d4252;
  font-size: 12px;
  line-height: 1.7;
  font-family: Consolas, Monaco, monospace;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>