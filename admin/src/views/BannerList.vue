<template>
  <div class="banners">
    <div class="page-head">
      <div>
        <h2>轮播管理</h2>
        <p>维护小程序首页轮播运营位，可跳转商品或分类</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增轮播</el-button>
    </div>

    <div class="card-panel">
      <div class="toolbar">
        <span class="hint">排序值越小越靠前，最多建议展示 5 张</span>
        <div class="spacer"></div>
        <span class="count">共 {{ rows.length }} 张轮播</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="轮播图" width="170">
          <template #default="{ row }">
            <img class="banner-thumb" :src="row.image" />
          </template>
        </el-table-column>
        <el-table-column label="文案" min-width="220">
          <template #default="{ row }">
            <div class="banner-title">{{ row.title || '—' }}</div>
            <div class="banner-sub">{{ row.subtitle || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="跳转" width="180">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.linkType === 0 ? 'info' : 'primary'">
              {{ linkLabel(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" @change="(v) => toggleStatus(row, v)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑轮播' : '新增轮播'" width="600px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="轮播图片" required>
          <el-upload :show-file-list="false" :http-request="handleUpload" accept="image/*">
            <div class="upload-box">
              <img v-if="form.image" :src="form.image" class="upload-img" />
              <div v-else class="upload-empty">
                <el-icon :size="22"><Plus /></el-icon>
                <span>上传图片</span>
              </div>
            </div>
          </el-upload>
          <span class="upload-tip">建议 2.2:1，尺寸 1120 × 512</span>
        </el-form-item>
        <el-form-item label="主标题">
          <el-input v-model="form.title" placeholder="例如：新品首发" maxlength="30" />
        </el-form-item>
        <el-form-item label="副标题">
          <el-input v-model="form.subtitle" placeholder="例如：极光降噪耳机 · 沉浸聆听新境界" maxlength="60" />
        </el-form-item>
        <el-form-item label="跳转类型">
          <el-radio-group v-model="form.linkType" @change="form.linkValue = ''">
            <el-radio :value="0">不跳转</el-radio>
            <el-radio :value="1">商品</el-radio>
            <el-radio :value="2">分类</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.linkType === 1" label="选择商品" required>
          <el-select v-model="form.linkValue" filterable placeholder="请选择商品" style="width: 100%">
            <el-option v-for="p in products" :key="p.id" :label="p.name" :value="String(p.id)" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.linkType === 2" label="选择分类" required>
          <el-select v-model="form.linkValue" placeholder="请选择分类" style="width: 100%">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="String(c.id)" />
          </el-select>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="排序">
            <el-input-number v-model="form.sort" :min="0" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="展示" inactive-text="隐藏" />
          </el-form-item>
        </div>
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
import {
  getBanners,
  createBanner,
  updateBanner,
  deleteBanner,
  uploadImage,
  getProducts,
  getCategories
} from '../api';

const rows = ref([]);
const products = ref([]);
const categories = ref([]);
const loading = ref(false);
const saving = ref(false);
const dialog = ref(false);
const form = reactive(emptyForm());

function emptyForm() {
  return { id: null, title: '', subtitle: '', image: '', linkType: 0, linkValue: '', sort: 0, status: 1 };
}

function linkLabel(row) {
  if (row.linkType === 1) {
    const p = products.value.find((item) => String(item.id) === String(row.linkValue));
    return p ? '商品：' + p.name : '商品';
  }
  if (row.linkType === 2) {
    const c = categories.value.find((item) => String(item.id) === String(row.linkValue));
    return c ? '分类：' + c.name : '分类';
  }
  return '不跳转';
}

async function load() {
  loading.value = true;
  try {
    rows.value = await getBanners();
  } finally {
    loading.value = false;
  }
}

async function loadOptions() {
  const [productPage, categoryList] = await Promise.all([
    getProducts({ page: 1, size: 100 }),
    getCategories()
  ]);
  products.value = productPage.records || [];
  categories.value = categoryList || [];
}

function openCreate() {
  Object.assign(form, emptyForm());
  form.sort = rows.value.length + 1;
  dialog.value = true;
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    title: row.title || '',
    subtitle: row.subtitle || '',
    image: row.image,
    linkType: row.linkType || 0,
    linkValue: row.linkValue || '',
    sort: row.sort || 0,
    status: row.status
  });
  dialog.value = true;
}

async function handleUpload({ file }) {
  const data = await uploadImage(file);
  form.image = data.url;
  ElMessage.success('图片上传成功');
}

async function save() {
  if (!form.image) {
    ElMessage.warning('请上传轮播图片');
    return;
  }
  if (form.linkType !== 0 && !form.linkValue) {
    ElMessage.warning('请选择跳转目标');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      title: form.title.trim(),
      subtitle: form.subtitle.trim(),
      image: form.image,
      linkType: form.linkType,
      linkValue: form.linkValue || '',
      sort: form.sort,
      status: form.status
    };
    if (form.id) {
      await updateBanner(form.id, payload);
      ElMessage.success('轮播已更新');
    } else {
      await createBanner(payload);
      ElMessage.success('轮播已创建');
    }
    dialog.value = false;
    load();
  } finally {
    saving.value = false;
  }
}

async function toggleStatus(row, value) {
  await updateBanner(row.id, {
    title: row.title,
    subtitle: row.subtitle,
    image: row.image,
    linkType: row.linkType,
    linkValue: row.linkValue || '',
    sort: row.sort,
    status: value ? 1 : 0
  });
  row.status = value ? 1 : 0;
  ElMessage.success(value ? '已展示' : '已隐藏');
}

async function remove(row) {
  await ElMessageBox.confirm('确定要删除这张轮播图吗？', '删除轮播', {
    type: 'warning',
    confirmButtonText: '删除',
    confirmButtonClass: 'el-button--danger'
  });
  await deleteBanner(row.id);
  ElMessage.success('删除成功');
  load();
}

onMounted(async () => {
  await loadOptions();
  load();
});
</script>

<style scoped>
.hint,
.count {
  font-size: 13px;
  color: #8b90a0;
}

.banner-thumb {
  width: 130px;
  height: 59px;
  border-radius: 8px;
  object-fit: cover;
  background: #f1f2f6;
  display: block;
}

.banner-title {
  font-weight: 600;
  font-size: 13px;
}

.banner-sub {
  margin-top: 3px;
  font-size: 12px;
  color: #a4a9b8;
}

.upload-box {
  width: 180px;
  height: 82px;
  border-radius: 10px;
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
  gap: 4px;
  color: #a4a9b8;
  font-size: 12px;
}

.upload-tip {
  margin-left: 14px;
  font-size: 12px;
  color: #b4b9c8;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}
</style>