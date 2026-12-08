const api = require('../../utils/api');

Page({
  data: {
    user: null,
    initial: '云',
    stats: {
      pendingPay: 0,
      pendingShip: 0,
      pendingReceive: 0,
      finished: 0
    },
    loading: true
  },

  onShow() {
    const tabBar = typeof this.getTabBar === 'function' && this.getTabBar();
    if (tabBar) {
      tabBar.setData({ selected: 3, cartCount: getApp().globalData.cartCount });
    }
    this.loadConfig();
    this.load();
  },

  loadConfig() {
    const app = getApp();
    if (app.globalData.config) {
      return;
    }
    api.get('/api/app/config', null, true)
      .then((config) => {
        app.globalData.config = config;
      })
      .catch(() => {});
  },

  getConfig() {
    return getApp().globalData.config || {};
  },

  load() {
    api.ensureLogin()
      .then(() => api.get('/api/app/user/profile'))
      .then((data) => {
        const nickname = data.user.nickname || '云选用户';
        this.setData({
          user: data.user,
          initial: nickname.slice(0, 1),
          stats: data.stats,
          loading: false
        });
        getApp().globalData.user = data.user;
      })
      .catch(() => this.setData({ loading: false }));
  },

  orders(e) {
    const status = e.currentTarget.dataset.status;
    wx.navigateTo({ url: '/pages/order/list?status=' + status });
  },

  allOrders() {
    wx.navigateTo({ url: '/pages/order/list' });
  },

  goAddress() {
    wx.navigateTo({ url: '/pages/address/list' });
  },

  service() {
    const config = this.getConfig();
    const phone = config.servicePhone || '400-800-8888';
    const hours = config.serviceHours || '每日 9:00 - 21:00';
    wx.showModal({
      title: '联系客服',
      content: '客服热线 ' + phone + '（' + hours + '）',
      confirmText: '拨打电话',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          const number = phone.replace(/\D/g, '') || '4008008888';
          wx.makePhoneCall({ phoneNumber: number }).catch(() => {});
        }
      }
    });
  },

  about() {
    const config = this.getConfig();
    wx.showModal({
      title: '关于云选',
      content: (config.aboutText || '云选商城 · 精选好物，品质生活。') + '\n版本 v1.0.0',
      showCancel: false,
      confirmColor: '#ff5a3c'
    });
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '退出后将清除本地登录状态',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.logout();
          getApp().globalData.user = null;
          wx.showToast({ title: '已退出登录', icon: 'none' });
          setTimeout(() => {
            wx.switchTab({ url: '/pages/index/index' });
          }, 600);
        }
      }
    });
  }
});