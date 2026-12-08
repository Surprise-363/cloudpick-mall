<template>
  <div class="admin-shell">
    <aside class="sidebar">
      <div class="logo-row">
        <div class="logo">云</div>
        <div>
          <div class="logo-name">云选商城</div>
          <div class="logo-sub">MALL ADMIN</div>
        </div>
      </div>

      <nav class="nav">
        <router-link v-for="item in menus" :key="item.path" :to="item.path" class="nav-item" active-class="on">
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="side-foot">© 2026 Cloud Pick</div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="page-title">{{ route.meta.title }}</div>
        <div class="top-right">
          <div class="today">{{ today }}</div>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user">
              <div class="avatar">{{ initial }}</div>
              <span class="user-name">{{ admin.nickname || admin.username || '管理员' }}</span>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Odometer, Goods, Menu, Picture, Stamp, Tickets, User, Document, Setting, ArrowDown } from '@element-plus/icons-vue';
import dayjs from 'dayjs';

const route = useRoute();
const router = useRouter();
const today = dayjs().format('YYYY年M月D日 dddd');

const menus = [
  { path: '/dashboard', label: '运营总览', icon: Odometer },
  { path: '/products', label: '商品管理', icon: Goods },
  { path: '/categories', label: '分类管理', icon: Menu },
  { path: '/banners', label: '轮播管理', icon: Picture },
  { path: '/audits', label: '商品审核', icon: Stamp },
  { path: '/orders', label: '订单管理', icon: Tickets },
  { path: '/users', label: '用户管理', icon: User },
  { path: '/logs', label: '操作日志', icon: Document },
  { path: '/settings', label: '系统设置', icon: Setting }
];

const admin = computed(() => {
  try {
    return JSON.parse(localStorage.getItem('mall_admin_info') || '{}');
  } catch (e) {
    return {};
  }
});

const initial = computed(() => (admin.value.nickname || admin.value.username || '管').slice(0, 1));

function onCommand(command) {
  if (command === 'logout') {
    localStorage.removeItem('mall_admin_token');
    localStorage.removeItem('mall_admin_info');
    router.replace('/login');
  }
}
</script>

<style scoped>
.admin-shell {
  display: flex;
  height: 100%;
}

.sidebar {
  width: 236px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  padding: 26px 18px;
  color: #ffffff;
  background: linear-gradient(180deg, #1d1935 0%, #272048 70%, #2c2452 100%);
}

.logo-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 8px 30px;
}

.logo {
  width: 44px;
  height: 44px;
  border-radius: 13px;
  background: linear-gradient(135deg, #ff9a5c, #ff4d3a);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
  box-shadow: 0 10px 22px rgba(255, 90, 60, 0.32);
}

.logo-name {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 1px;
}

.logo-sub {
  margin-top: 3px;
  font-size: 9px;
  letter-spacing: 3px;
  color: rgba(255, 255, 255, 0.42);
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 10px;
  color: rgba(255, 255, 255, 0.62);
  text-decoration: none;
  font-size: 14px;
  transition: all 0.18s;
}

.nav-item:hover {
  color: #ffffff;
  background: rgba(255, 255, 255, 0.07);
}

.nav-item.on {
  color: #ffffff;
  background: linear-gradient(90deg, rgba(109, 92, 255, 0.42), rgba(109, 92, 255, 0.16));
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.08);
  font-weight: 600;
}

.side-foot {
  margin-top: auto;
  padding: 0 8px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.3);
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  height: 68px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #eceef5;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 22px;
  color: #8b90a0;
  font-size: 13px;
}

.user {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 6px 8px;
  border-radius: 10px;
  transition: background 0.15s;
}

.user:hover {
  background: #f3f4f9;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, #8f7bff, #6d5cff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
}

.user-name {
  color: #232838;
  font-weight: 500;
}

.caret {
  color: #a4a9b8;
}

.content {
  flex: 1;
  overflow-y: auto;
  padding: 26px 28px 40px;
}

@media (max-width: 1200px) {
  .today {
    display: none;
  }
}
</style>