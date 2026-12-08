<template>
  <div class="categories">
    <div class="page-head">
      <div>
        <h2>分类管理</h2>
        <p>维护小程序商品分类与展示顺序</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增分类</el-button>
    </div>

    <div class="card-panel">
      <div class="toolbar">
        <span class="hint">分类会按「排序」从小到大展示在小程序分类页与首页金刚区</span>
        <div class="spacer"></div>
        <span class="count">共 {{ rows.length }} 个分类</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="分类名称" min-width="180">
          <template #default="{ row }">
            <div class="cat-cell">
              <span class="cat-dot" :class="'c' + (row.id % 4)"></span>
              <span class="cat-name">{{ row.name }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="100" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light" size="small">
              {{ row.status === 1 ? '启用中' : '已停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">{{ fmt(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑分类' : '新增分类'" width="460px">
      <el-form :model="form" label-width="82px">
        <el-form-item label="分类名称" required>
          <el-input v-model="form.name" placeholder="例如：数码影音" maxlength="20" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" controls-position="right" style="width: 100%" />
          <div class="tip">数值越小越靠前</div>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus } from '@element-plus/icons-vue';
import dayjs from 'dayjs';
import { getCategories, createCategory, updateCategory, deleteCategory } from '../api';

const rows = ref([]);
const loading = ref(false);
const saving = ref(false);
const dialog = ref(false);
const form = reactive({ id: null, name: '', sort: 0, status: 1, icon: '' });

function fmt(v) {
  return v ? dayjs(v).format('YYYY-MM-DD HH:mm') : '—';
}

async function load() {
  loading.value = true;
  try {
    rows.value = await getCategories();
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  Object.assign(form, { id: null, name: '', sort: rows.value.length + 1, status: 1, icon: '' });
  dialog.value = true;
}

function openEdit(row) {
  Object.assign(form, { id: row.id, name: row.name, sort: row.sort, status: row.status, icon: row.icon || '' });
  dialog.value = true;
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请填写分类名称');
    return;
  }
  saving.value = true;
  try {
    const payload = { name: form.name.trim(), sort: form.sort, status: form.status, icon: form.icon };
    if (form.id) {
      await updateCategory(form.id, payload);
      ElMessage.success('分类已更新');
    } else {
      await createCategory(payload);
      ElMessage.success('分类已创建');
    }
    dialog.value = false;
    load();
  } finally {
    saving.value = false;
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定要删除分类「${row.name}」吗？`, '删除分类', {
    type: 'warning',
    confirmButtonText: '删除',
    confirmButtonClass: 'el-button--danger'
  });
  await deleteCategory(row.id);
  ElMessage.success('删除成功');
  load();
}

onMounted(load);
</script>

<style scoped>
.hint {
  font-size: 13px;
  color: #8b90a0;
}

.count {
  font-size: 13px;
  color: #8b90a0;
}

.cat-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cat-dot {
  width: 10px;
  height: 10px;
  border-radius: 3px;
  background: #6d5cff;
}

.cat-dot.c0 {
  background: #6d9bf5;
}

.cat-dot.c1 {
  background: #ffb45c;
}

.cat-dot.c2 {
  background: #4cc9b0;
}

.cat-dot.c3 {
  background: #f08bb4;
}

.cat-name {
  font-weight: 500;
}

.tip {
  width: 100%;
  margin-top: 4px;
  font-size: 12px;
  color: #b4b9c8;
}
</style>