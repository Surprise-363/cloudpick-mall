const api = require('../../utils/api');
const fmt = require('../../utils/format');

Page({
  data: {
    items: [],
    allSelected: false,
    totalText: '0',
    selectedCount: 0,
    loading: true
  },

  onShow() {
    this.refresh();
  },

  syncTab(count) {
    const tabBar = typeof this.getTabBar === 'function' && this.getTabBar();
    if (tabBar) {
      tabBar.setData({ selected: 2, cartCount: count });
    }
  },

  refresh() {
    api.ensureLogin()
      .then(() => api.get('/api/app/cart'))
      .then((list) => {
        const items = list.map((it) => ({
          ...it,
          img: api.img(it.cover),
          priceText: fmt.price(it.price)
        }));
        const count = items.reduce((sum, it) => sum + it.quantity, 0);
        getApp().globalData.cartCount = count;
        this.syncTab(count);
        this.compute(items);
        this.setData({ loading: false });
      })
      .catch(() => this.setData({ loading: false }));
  },

  compute(items) {
    let total = 0;
    let count = 0;
    const available = items.filter((it) => it.available);
    items.forEach((it) => {
      if (it.selected && it.available) {
        total += Number(it.price) * it.quantity;
        count += it.quantity;
      }
    });
    this.setData({
      items,
      allSelected: available.length > 0 && available.every((it) => it.selected),
      totalText: fmt.price(total),
      selectedCount: count
    });
  },

  toggle(e) {
    const { id, sel } = e.currentTarget.dataset;
    api.put('/api/app/cart/' + id, { selected: sel ? 0 : 1 }).then(() => this.refresh());
  },

  inc(e) {
    const { id, qty, stock } = e.currentTarget.dataset;
    if (qty >= stock) {
      wx.showToast({ title: '库存不足', icon: 'none' });
      return;
    }
    api.put('/api/app/cart/' + id, { quantity: qty + 1 }).then(() => this.refresh());
  },

  dec(e) {
    const { id, qty } = e.currentTarget.dataset;
    if (qty <= 1) {
      this.remove(e);
      return;
    }
    api.put('/api/app/cart/' + id, { quantity: qty - 1 }).then(() => this.refresh());
  },

  remove(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '移出购物车',
      content: '确定要删除这件好物吗？',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.del('/api/app/cart/' + id).then(() => this.refresh());
        }
      }
    });
  },

  toggleAll() {
    api.put('/api/app/cart/select-all', { selected: this.data.allSelected ? 0 : 1 })
      .then(() => this.refresh());
  },

  checkout() {
    if (!this.data.selectedCount) {
      wx.showToast({ title: '请先勾选商品', icon: 'none' });
      return;
    }
    const ids = this.data.items
      .filter((it) => it.selected && it.available)
      .map((it) => it.id);
    if (!ids.length) {
      wx.showToast({ title: '请选择有效商品', icon: 'none' });
      return;
    }
    wx.setStorageSync('checkout_cart_ids', ids);
    wx.navigateTo({ url: '/pages/order/confirm?mode=cart' });
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/goods/detail?id=' + e.currentTarget.dataset.id });
  },

  goHome() {
    wx.switchTab({ url: '/pages/index/index' });
  },

  noop() {
  }
});