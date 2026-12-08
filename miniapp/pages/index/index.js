const api = require('../../utils/api');
const fmt = require('../../utils/format');

Page({
  data: {
    statusBar: 20,
    brandName: '云选商城',
    banners: [],
    categories: [],
    recommend: [],
    loading: true
  },

  onLoad() {
    const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
    this.setData({ statusBar: info.statusBarHeight || 20 });
    this.load();
    this.loadBrand();
  },

  loadBrand() {
    const app = getApp();
    if (app.globalData.config && app.globalData.config.mallName) {
      this.setData({ brandName: app.globalData.config.mallName });
      return;
    }
    api.get('/api/app/config', null, true).then((config) => {
      app.globalData.config = config;
      this.setData({ brandName: config.mallName || '云选商城' });
    }).catch(() => {});
  },

  onShow() {
    this.syncTab();
  },

  syncTab() {
    const tabBar = typeof this.getTabBar === 'function' && this.getTabBar();
    if (tabBar) {
      tabBar.setData({ selected: 0, cartCount: getApp().globalData.cartCount });
    }
  },

  load() {
    api.get('/api/app/home')
      .then((data) => {
        this.setData({
          banners: data.banners.map((b) => ({ ...b, img: api.img(b.image) })),
          categories: data.categories.map((c) => ({ ...c, short: c.name.slice(0, 2) })),
          recommend: data.recommend.map((p) => ({
            ...p,
            img: api.img(p.cover),
            priceText: fmt.price(p.price),
            salesText: fmt.sales(p.sales)
          })),
          loading: false
        });
        wx.stopPullDownRefresh();
      })
      .catch(() => {
        this.setData({ loading: false });
        wx.stopPullDownRefresh();
      });
  },

  onBanner(e) {
    const item = e.currentTarget.dataset.item;
    if (item.linkType === 1) {
      wx.navigateTo({ url: '/pages/goods/detail?id=' + item.linkValue });
    } else if (item.linkType === 2) {
      wx.setStorageSync('category_select', Number(item.linkValue));
      wx.switchTab({ url: '/pages/category/category' });
    }
  },

  goCategory(e) {
    wx.setStorageSync('category_select', e.currentTarget.dataset.id);
    wx.switchTab({ url: '/pages/category/category' });
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/goods/detail?id=' + e.currentTarget.dataset.id });
  },

  goSearch() {
    wx.navigateTo({ url: '/pages/goods/list?keyword=' });
  },

  onPullDownRefresh() {
    this.load();
  }
});