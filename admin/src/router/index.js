import { createRouter, createWebHistory } from 'vue-router';

const routes = [
  {
    path: '/login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/',
    component: () => import('../layout/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '运营总览' } },
      { path: 'products', component: () => import('../views/ProductList.vue'), meta: { title: '商品管理' } },
      { path: 'categories', component: () => import('../views/CategoryList.vue'), meta: { title: '分类管理' } },
      { path: 'banners', component: () => import('../views/BannerList.vue'), meta: { title: '轮播管理' } },
      { path: 'audits', component: () => import('../views/AuditList.vue'), meta: { title: '商品审核' } },
      { path: 'orders', component: () => import('../views/OrderList.vue'), meta: { title: '订单管理' } },
      { path: 'users', component: () => import('../views/UserList.vue'), meta: { title: '用户管理' } },
      { path: 'logs', component: () => import('../views/OpLogList.vue'), meta: { title: '操作日志' } },
      { path: 'settings', component: () => import('../views/Settings.vue'), meta: { title: '系统设置' } }
    ]
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach((to) => {
  const token = localStorage.getItem('mall_admin_token');
  if (to.path !== '/login' && !token) {
    return '/login';
  }
  if (to.path === '/login' && token) {
    return '/dashboard';
  }
  return true;
});

export default router;