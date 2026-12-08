<template>
  <div class="products">
    <div class="page-head">
      <div>
        <h2>商品管理</h2>
        <p>管理商品信息、规格库存与上下架状态</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增商品</el-button>
    </div>

    <div class="card-panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索商品名称"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 150px" @change="search">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="search">
          <el-option label="在售" :value="1" />
          <el-option label="已下架" :value="0" />
        </el-select>
        <el-button type="primary" plain @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="spacer"></div>
        <span class="count">共 {{ total }} 件商品</span>
      </div>

      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="商品" min-width="320">
          <template #default="{ row }">
            <div class="prod-cell">
              <img class="thumb" :src="row.cover" />
              <div class="prod-text">
                <div class="prod-name">
                {{ row.name }}
                <el-tag v-if="isPending(row.id)" size="small" type="warning" effect="light" class="pending-tag">
                  待审核
                </el-tag>
              </div>
                <div class="prod-sub">{{ row.subtitle || '—' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ catName(row.categoryId) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="110">
          <template #default="{ row }"><span class="price">¥{{ money(row.price) }}</span></template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="80" />
        <el-table-column prop="sales" label="销量" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              :disabled="isPending(row.id)"
              @change="(v) => toggleStatus(row, v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="isPending(row.id)" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" :disabled="isPending(row.id)" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑商品（提交审核）' : '新增商品'" width="760px" top="5vh" destroy-on-close>
      <el-alert
        v-if="form.id"
        title="修改内容将提交审核，审核通过后才会生效；同一商品同时只能存在一条待审核变更。"
        type="warning"
        :closable="false"
        show-icon
        style="margin-bottom: 16px"
      />
      <el-form :model="form" label-width="92px">
        <div class="form-grid">
          <el-form-item label="商品名称" required>
            <el-input v-model="form.name" placeholder="请输入商品名称" maxlength="60" />
          </el-form-item>
          <el-form-item label="所属分类" required>
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="副标题">
          <el-input v-model="form.subtitle" placeholder="一句话卖点，展示在商品卡片上" maxlength="80" />
        </el-form-item>

        <el-form-item label="商品主图" required>
          <el-upload :show-file-list="false" :http-request="handleUpload" accept="image/*">
            <div class="upload-box">
              <img v-if="form.cover" :src="form.cover" class="upload-img" />
              <div v-else class="upload-empty">
                <el-icon :size="22"><Plus /></el-icon>
                <span>上传主图</span>
              </div>
            </div>
          </el-upload>
          <span class="upload-tip">建议 1:1 比例，JPG / PNG</span>
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="售价" required>
            <el-input-number v-model="form.price" :min="0.01" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="划线价">
            <el-input-number v-model="form.originalPrice" :min="0" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="form.sort" :min="0" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
          </el-form-item>
        </div>

        <el-form-item label="规格库存">
          <div class="sku-editor">
            <div class="sku-head">
              <span>规格名称</span>
              <span>价格（元）</span>
              <span>库存</span>
              <span></span>
            </div>
            <div class="sku-row" v-for="(sku, idx) in form.skus" :key="idx">
              <el-input v-model="sku.name" placeholder="如：曜石黑" />
              <el-input-number v-model="sku.price" :min="0.01" :precision="2" controls-position="right" style="width: 100%" />
              <el-input-number v-model="sku.stock" :min="0" controls-position="right" style="width: 100%" />
              <el-button link type="danger" :disabled="form.skus.length <= 1" @click="form.skus.splice(idx, 1)">
                删除
              </el-button>
            </div>
            <el-button plain size="small" @click="addSku">+ 添加规格</el-button>
          </div>
        </el-form-item>

        <el-form-item label="商品详情">
          <el-input
            v-model="form.detail"
            type="textarea"
            :rows="5"
            placeholder="支持 HTML 片段，例如：<h3>卖点标题</h3><p>商品描述内容</p>"
          />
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
import { Plus, Search } from '@element-plus/icons-vue';
import {
  getProducts,
  getProduct,
  createProduct,
  updateProduct,
  updateProductStatus,
  deleteProduct,
  getCategories,
  getPendingAuditIds,
  uploadImage
} from '../api';

const loading = ref(false);
const saving = ref(false);
const dialog = ref(false);
const rows = ref([]);
const total = ref(0);
const categories = ref([]);
const pendingIds = ref([]);

const query = reactive({ page: 1, size: 10, keyword: '', categoryId: null, status: null });

function emptyForm() {
  return {
    id: null,
    categoryId: null,
    name: '',
    subtitle: '',
    cover: '',
    images: '',
    detail: '',
    price: null,
    originalPrice: null,
    status: 1,
    sort: 0,
    skus: [{ name: '默认', price: null, stock: 0 }]
  };
}

const form = reactive(emptyForm());

function money(v) {
  return Number(v || 0).toFixed(2);
}

function catName(id) {
  return categories.value.find((c) => c.id === id)?.name || '未分类';
}

async function load() {
  loading.value = true;
  try {
    const [data, pending] = await Promise.all([
      getProducts({
        page: query.page,
        size: query.size,
        keyword: query.keyword || undefined,
        categoryId: query.categoryId ?? undefined,
        status: query.status ?? undefined
      }),
      getPendingAuditIds().catch(() => [])
    ]);
    rows.value = data.records || [];
    total.value = data.total || 0;
    pendingIds.value = pending || [];
  } finally {
    loading.value = false;
  }
}

function isPending(id) {
  return pendingIds.value.includes(id);
}

function search() {
  query.page = 1;
  load();
}

function reset() {
  query.keyword = '';
  query.categoryId = null;
  query.status = null;
  query.page = 1;
  load();
}

async function loadCategories() {
  categories.value = await getCategories();
}

function openCreate() {
  Object.assign(form, emptyForm());
  dialog.value = true;
}

async function openEdit(row) {
  const data = await getProduct(row.id);
  const p = data.product;
  Object.assign(form, {
    id: p.id,
    categoryId: p.categoryId,
    name: p.name,
    subtitle: p.subtitle || '',
    cover: p.cover,
    images: p.images || '',
    detail: p.detail || '',
    price: Number(p.price),
    originalPrice: p.originalPrice ? Number(p.originalPrice) : null,
    status: p.status,
    sort: p.sort || 0,
    skus: (data.skus || []).map((s) => ({ id: s.id, name: s.name, price: Number(s.price), stock: s.stock }))
  });
  if (!form.skus.length) {
    form.skus = [{ name: '默认', price: Number(p.price), stock: 0 }];
  }
  dialog.value = true;
}

function addSku() {
  form.skus.push({ name: '', price: form.price || null, stock: 0 });
}

async function handleUpload({ file }) {
  const data = await uploadImage(file);
  form.cover = data.url;
  ElMessage.success('图片上传成功');
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请填写商品名称');
    return;
  }
  if (!form.categoryId) {
    ElMessage.warning('请选择商品分类');
    return;
  }
  if (!form.cover) {
    ElMessage.warning('请上传商品主图');
    return;
  }
  if (!form.price || form.price <= 0) {
    ElMessage.warning('请填写正确售价');
    return;
  }
  if (!form.skus.length || form.skus.some((s) => !s.name.trim() || !s.price || s.stock === null)) {
    ElMessage.warning('请完整填写规格信息');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      categoryId: form.categoryId,
      name: form.name.trim(),
      subtitle: form.subtitle,
      cover: form.cover,
      images: form.images || form.cover,
      detail: form.detail,
      price: form.price,
      originalPrice: form.originalPrice,
      status: form.status,
      sort: form.sort,
      skus: form.skus.map((s) => ({
        id: s.id,
        name: s.name.trim(),
        price: s.price,
        stock: s.stock
      }))
    };
    if (form.id) {
      await updateProduct(form.id, payload);
      ElMessage.success('已提交审核，请等待审核员处理');
    } else {
      await createProduct(payload);
      ElMessage.success('商品已创建');
    }
    dialog.value = false;
    load();
  } finally {
    saving.value = false;
  }
}

async function toggleStatus(row, value) {
  await updateProductStatus(row.id, value ? 1 : 0);
  ElMessage.success('已提交' + (value ? '上架' : '下架') + '审核，请等待审核员处理');
  load();
}

async function remove(row) {
  await ElMessageBox.confirm(
    `确定要提交删除「${row.name}」的审核申请吗？审核通过后商品才会被删除。`,
    '提交删除审核',
    {
      type: 'warning',
      confirmButtonText: '提交审核',
      confirmButtonClass: 'el-button--danger'
    }
  );
  await deleteProduct(row.id);
  ElMessage.success('删除申请已提交审核');
  load();
}

onMounted(async () => {
  await loadCategories();
  load();
});
</script>

<style scoped>
.products .count {
  font-size: 13px;
  color: #8b90a0;
}

.prod-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.prod-text {
  min-width: 0;
}

.prod-name {
  font-weight: 600;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 240px;
}

.prod-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #a4a9b8;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 240px;
}

.pending-tag {
  margin-left: 6px;
  vertical-align: 1px;
}

.price {
  color: #ff5a3c;
  font-weight: 600;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}

.upload-box {
  width: 104px;
  height: 104px;
  border-radius: 12px;
  border: 1px dashed #d5d8e3;
  background: #fafafd;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  transition: border-color 0.2s;
}

.upload-box:hover {
  border-color: #6d5cff;
}

.upload-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: #a4a9b8;
  font-size: 12px;
}

.upload-tip {
  margin-left: 14px;
  font-size: 12px;
  color: #b4b9c8;
  align-self: center;
}

.sku-editor {
  width: 100%;
}

.sku-head,
.sku-row {
  display: grid;
  grid-template-columns: 1.4fr 1fr 0.9fr 60px;
  gap: 12px;
  align-items: center;
}

.sku-head {
  font-size: 12px;
  color: #a4a9b8;
  padding-bottom: 8px;
}

.sku-row {
  margin-bottom: 10px;
}
</style>