<template>
  <div class="login-page">
    <div class="visual">
      <div class="visual-deco d1"></div>
      <div class="visual-deco d2"></div>
      <div class="visual-deco d3"></div>
      <div class="brand-row">
        <div class="logo">云</div>
        <div>
          <div class="brand-name">云选商城</div>
          <div class="brand-sub">CLOUD PICK · MALL ADMIN</div>
        </div>
      </div>
      <div class="hero">
        <h1>精选好物<br />高效运营</h1>
        <p>商品、订单、用户一站式管理，让每一次交易都从容有序。</p>
      </div>
      <div class="metrics">
        <div class="metric">
          <div class="metric-num">9,999+</div>
          <div class="metric-label">在架好物</div>
        </div>
        <div class="metric-divider"></div>
        <div class="metric">
          <div class="metric-num">99.98%</div>
          <div class="metric-label">服务可用性</div>
        </div>
        <div class="metric-divider"></div>
        <div class="metric">
          <div class="metric-num">24h</div>
          <div class="metric-label">极速发货</div>
        </div>
      </div>
      <div class="visual-foot">© 2026 Cloud Pick Mall · 演示环境</div>
    </div>

    <div class="form-side">
      <div class="login-card">
        <h2>欢迎回来</h2>
        <p class="sub">登录以继续管理你的商城</p>
        <el-form :model="form" @submit.prevent="submit">
          <el-form-item>
            <el-input v-model="form.username" size="large" placeholder="请输入用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button class="login-btn" type="primary" size="large" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>
        <div class="hint">演示账号 <b>admin</b> / <b>admin123</b></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { User, Lock } from '@element-plus/icons-vue';
import { adminLogin } from '../api';

const router = useRouter();
const loading = ref(false);
const form = reactive({ username: 'admin', password: 'admin123' });

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码');
    return;
  }
  loading.value = true;
  try {
    const data = await adminLogin({ username: form.username, password: form.password });
    localStorage.setItem('mall_admin_token', data.token);
    localStorage.setItem('mall_admin_info', JSON.stringify(data.admin));
    ElMessage.success('登录成功');
    router.replace('/dashboard');
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.login-page {
  height: 100%;
  display: flex;
  background: #f6f7fb;
}

.visual {
  position: relative;
  width: 46%;
  min-width: 520px;
  padding: 48px 56px;
  color: #fff;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: linear-gradient(150deg, #1d1935 0%, #332a68 48%, #4b3b8f 100%);
}

.visual-deco {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.d1 {
  width: 520px;
  height: 520px;
  right: -180px;
  top: -160px;
  background: rgba(255, 255, 255, 0.04);
}

.d2 {
  width: 360px;
  height: 360px;
  right: 60px;
  bottom: -140px;
  background: rgba(109, 92, 255, 0.18);
  border-color: transparent;
}

.d3 {
  width: 120px;
  height: 120px;
  left: 44%;
  top: 30%;
  border-color: rgba(255, 255, 255, 0.14);
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 14px;
  position: relative;
}

.logo {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: linear-gradient(135deg, #ff9a5c, #ff4d3a);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 700;
  box-shadow: 0 10px 24px rgba(255, 90, 60, 0.35);
}

.brand-name {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 2px;
}

.brand-sub {
  margin-top: 4px;
  font-size: 10px;
  letter-spacing: 2px;
  color: rgba(255, 255, 255, 0.55);
}

.hero {
  margin-top: 110px;
  position: relative;
}

.hero h1 {
  margin: 0;
  font-size: 44px;
  line-height: 1.25;
  letter-spacing: 2px;
  font-weight: 700;
}

.hero p {
  margin-top: 20px;
  max-width: 360px;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.62);
}

.metrics {
  margin-top: auto;
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 24px 0 8px;
  position: relative;
}

.metric-num {
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 1px;
}

.metric-label {
  margin-top: 6px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}

.metric-divider {
  width: 1px;
  height: 36px;
  background: rgba(255, 255, 255, 0.14);
}

.visual-foot {
  margin-top: 26px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.35);
}

.form-side {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  background: radial-gradient(circle at 80% 20%, #efeaff 0%, #f6f7fb 42%);
}

.login-card {
  width: 380px;
}

.login-card h2 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 1px;
}

.login-card .sub {
  margin: 10px 0 34px;
  color: #8b90a0;
  font-size: 14px;
}

.login-btn {
  width: 100%;
  height: 46px;
  border-radius: 12px;
  font-size: 15px;
  letter-spacing: 6px;
  margin-top: 6px;
}

.hint {
  margin-top: 26px;
  text-align: center;
  font-size: 13px;
  color: #a4a9b8;
}

.hint b {
  color: #6d5cff;
  font-weight: 600;
}
</style>