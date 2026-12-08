<template>
  <div class="users">
    <div class="page-head">
      <div>
        <h2>用户管理</h2>
        <p>查看小程序注册用户并管理账号状态</p>
      </div>
    </div>

    <div class="card-panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索昵称 / 手机号"
          clearable
          style="width: 240px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-button type="primary" plain @click="search">查询</el-button>
        <div class="spacer"></div>
        <span class="count">共 {{ total }} 位用户</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="avatar-circle" :class="{ disabled: row.status === 0 }">
                {{ (row.nickname || '云').slice(0, 1) }}
              </span>
              <div>
                <div class="nickname">{{ row.nickname }}</div>
                <div class="uid">ID {{ row.id }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="手机号" width="150">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="订单数" width="100">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.orderCount }} 单</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" effect="light" size="small">
              {{ row.status === 1 ? '正常' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="最后登录" width="170">
          <template #default="{ row }">{{ fmt(row.lastLoginAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              :type="row.status === 1 ? 'danger' : 'primary'"
              @click="toggle(row)"
            >{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Search } from '@element-plus/icons-vue';
import dayjs from 'dayjs';
import { getUsers, updateUserStatus } from '../api';

const rows = ref([]);
const total = ref(0);
const loading = ref(false);
const query = reactive({ page: 1, size: 10, keyword: '' });

function fmt(v) {
  return v ? dayjs(v).format('YYYY-MM-DD HH:mm') : '—';
}

async function load() {
  loading.value = true;
  try {
    const data = await getUsers({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined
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

async function toggle(row) {
  const disable = row.status === 1;
  await ElMessageBox.confirm(
    disable ? `确定要禁用用户「${row.nickname}」吗？禁用后将无法登录小程序。` : `确定要恢复用户「${row.nickname}」的使用权限吗？`,
    disable ? '禁用用户' : '启用用户',
    { type: 'warning', confirmButtonText: '确定', confirmButtonClass: disable ? 'el-button--danger' : '' }
  );
  await updateUserStatus(row.id, disable ? 0 : 1);
  ElMessage.success(disable ? '用户已禁用' : '用户已启用');
  load();
}

onMounted(load);
</script>

<style scoped>
.count {
  font-size: 13px;
  color: #8b90a0;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar-circle.disabled {
  background: linear-gradient(135deg, #c3c7d4, #a4a9b8);
}

.nickname {
  font-weight: 600;
  font-size: 13px;
}

.uid {
  margin-top: 2px;
  font-size: 12px;
  color: #b4b9c8;
}
</style>