const api = require('../../utils/api');
const fmt = require('../../utils/format');

Page({
  data: {
    product: null,
    skus: [],
    images: [],
    current: 0,
    selectedSku: null,
    qty: 1,
    showSku: false,
    cartCount: 0,
    loading: true
  },

  onLoad(query) {
    this.productId = Number(query.id);
    this.load();
  },

  onShow() {
    this.setData({ cartCount: getApp().globalData.cartCount });
  },

  load() {
    api.get('/api/app/products/' + this.productId)
      .then((data) => {
        const p = data.product;
        let images = (p.images || p.cover || '').split(',').filter(Boolean).map(api.img);
        if (!images.length) {
          images = [api.img(p.cover)];
        }
        const skus = data.skus.map((s) => ({
          ...s,
          priceText: fmt.price(s.price),
          soldOut: s.stock <= 0
        }));
        this.setData({
          product: {
            ...p,
            img: api.img(p.cover),
            priceText: fmt.price(p.price),
            salesText: fmt.sales(p.sales)
          },
          skus,
          images,
          selectedSku: skus[0] || null,
          loading: false
        });
        wx.setNavigationBarTitle({ title: p.name });
      })
      .catch(() => this.setData({ loading: false }));
  },

  swiperChange(e) {
    this.setData({ current: e.detail.current });
  },

  openSku() {
    this.setData({ showSku: true });
  },

  closeSku() {
    this.setData({ showSku: false });
  },

  chooseSku(e) {
    const sku = this.data.skus[e.currentTarget.dataset.index];
    if (!sku || sku.soldOut) {
      wx.showToast({ title: '该规格暂时缺货', icon: 'none' });
      return;
    }
    this.setData({ selectedSku: sku });
  },

  incQty() {
    const stock = this.data.selectedSku ? this.data.selectedSku.stock : 0;
    if (this.data.qty >= stock) {
      wx.showToast({ title: '最多可购买 ' + stock + ' 件', icon: 'none' });
      return;
    }
    this.setData({ qty: this.data.qty + 1 });
  },

  decQty() {
    if (this.data.qty > 1) {
      this.setData({ qty: this.data.qty - 1 });
    }
  },

  refreshCount() {
    api.get('/api/app/cart/count', null, true)
      .then((count) => {
        getApp().globalData.cartCount = count || 0;
        this.setData({ cartCount: count || 0 });
      })
      .catch(() => {});
  },

  addCart() {
    const sku = this.data.selectedSku;
    if (!sku) {
      wx.showToast({ title: '请选择规格', icon: 'none' });
      return;
    }
    api.post('/api/app/cart', {
      productId: this.data.product.id,
      skuId: sku.id,
      quantity: this.data.qty
    }).then(() => {
      wx.showToast({ title: '已加入购物车', icon: 'success' });
      this.setData({ showSku: false });
      this.refreshCount();
    });
  },

  buyNow() {
    const sku = this.data.selectedSku;
    if (!sku) {
      this.setData({ showSku: true });
      wx.showToast({ title: '请选择规格', icon: 'none' });
      return;
    }
    wx.setStorageSync('buy_now', {
      productId: this.data.product.id,
      skuId: sku.id,
      quantity: this.data.qty
    });
    wx.navigateTo({ url: '/pages/order/confirm?mode=buy' });
  },

  goCart() {
    wx.switchTab({ url: '/pages/cart/cart' });
  },

  service() {
    wx.showToast({ title: '客服热线 400-800-8888', icon: 'none' });
  },

  onShareAppMessage() {
    return {
      title: this.data.product ? this.data.product.name : '云选商城',
      path: '/pages/goods/detail?id=' + this.productId
    };
  }
});