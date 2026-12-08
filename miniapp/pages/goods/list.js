const api = require('../../utils/api');
const fmt = require('../../utils/format');

Page({
  data: {
    keyword: '',
    products: [],
    page: 1,
    size: 10,
    hasMore: true,
    loading: false,
    searched: false
  },

  onLoad(query) {
    this.setData({ keyword: query.keyword || '' });
    this.load(true);
  },

  onInput(e) {
    this.setData({ keyword: e.detail.value });
  },

  search() {
    this.setData({ page: 1, hasMore: true, products: [] });
    this.load(true);
  },

  load(reset) {
    if (this.data.loading || (!reset && !this.data.hasMore)) {
      return;
    }
    this.setData({ loading: true });
    const { keyword, page, size } = this.data;
    const kw = encodeURIComponent((keyword || '').trim());
    api.get('/api/app/products?page=' + page + '&size=' + size + '&keyword=' + kw)
      .then((data) => {
        const rows = (data.records || []).map((p) => ({
          ...p,
          img: api.img(p.cover),
          priceText: fmt.price(p.price),
          salesText: fmt.sales(p.sales)
        }));
        this.setData({
          products: reset ? rows : this.data.products.concat(rows),
          page: page + 1,
          hasMore: rows.length === size,
          loading: false,
          searched: true
        });
      })
      .catch(() => this.setData({ loading: false, searched: true }));
  },

  loadMore() {
    this.load(false);
  },

  clear() {
    this.setData({ keyword: '' });
    this.search();
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/goods/detail?id=' + e.currentTarget.dataset.id });
  }
});