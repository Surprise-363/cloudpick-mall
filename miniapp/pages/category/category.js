const api = require('../../utils/api');
const fmt = require('../../utils/format');

function decorate(p) {
  return {
    ...p,
    img: api.img(p.cover),
    priceText: fmt.price(p.price),
    salesText: fmt.sales(p.sales)
  };
}

Page({
  data: {
    categories: [],
    selectedId: 0,
    products: [],
    page: 1,
    size: 10,
    hasMore: true,
    loading: false
  },

  onLoad() {
    this.loadCategories();
  },

  onShow() {
    const tabBar = typeof this.getTabBar === 'function' && this.getTabBar();
    if (tabBar) {
      tabBar.setData({ selected: 1, cartCount: getApp().globalData.cartCount });
    }
    const pick = wx.getStorageSync('category_select');
    if (pick) {
      wx.removeStorageSync('category_select');
      this.pickId(Number(pick));
    } else if (!this.data.products.length) {
      this.loadProducts(true);
    }
  },

  loadCategories() {
    api.get('/api/app/categories').then((list) => {
      this.setData({ categories: list || [] });
    });
  },

  pick(e) {
    this.pickId(Number(e.currentTarget.dataset.id));
  },

  pickId(id) {
    this.setData({ selectedId: id, products: [], page: 1, hasMore: true }, () => {
      this.loadProducts(true);
    });
  },

  loadProducts(reset) {
    if (this.data.loading || (!reset && !this.data.hasMore)) {
      return;
    }
    this.setData({ loading: true });
    const { selectedId, page, size } = this.data;
    const query = selectedId ? '&categoryId=' + selectedId : '';
    api.get('/api/app/products?page=' + page + '&size=' + size + query)
      .then((data) => {
        const rows = (data.records || []).map(decorate);
        this.setData({
          products: reset ? rows : this.data.products.concat(rows),
          page: page + 1,
          hasMore: rows.length === size,
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  loadMore() {
    this.loadProducts(false);
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/goods/detail?id=' + e.currentTarget.dataset.id });
  }
});