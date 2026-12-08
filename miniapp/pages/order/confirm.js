const api = require('../../utils/api');
const fmt = require('../../utils/format');

Page({
  data: {
    mode: 'cart',
    address: null,
    items: [],
    count: 0,
    goodsTotalText: '0',
    freightFree: true,
    freightText: '0',
    totalText: '0',
    remark: '',
    submitting: false
  },

  onLoad(query) {
    this.mode = query.mode === 'buy' ? 'buy' : 'cart';
    this.setData({ mode: this.mode });
  },

  onShow() {
    const picked = wx.getStorageSync('selected_address');
    if (picked) {
      wx.removeStorageSync('selected_address');
      this.setData({ address: picked });
    } else if (!this.data.address) {
      this.loadAddress();
    }
    this.loadItems();
  },

  loadAddress() {
    api.get('/api/app/addresses')
      .then((list) => {
        if (!list || !list.length) {
          return;
        }
        const address = list.find((a) => a.isDefault === 1) || list[0];
        this.setData({ address });
      })
      .catch(() => {});
  },

  loadItems() {
    if (this.mode === 'cart') {
      const ids = wx.getStorageSync('checkout_cart_ids') || [];
      if (!ids.length) {
        return;
      }
      api.get('/api/app/cart').then((list) => {
        const items = list
          .filter((it) => ids.indexOf(it.id) !== -1)
          .map((it) => ({
            productId: it.productId,
            skuId: it.skuId,
            name: it.name,
            skuName: it.skuName,
            img: api.img(it.cover),
            price: it.price,
            priceText: fmt.price(it.price),
            quantity: it.quantity
          }));
        this.applyItems(items);
      }).catch(() => {});
    } else {
      const buy = wx.getStorageSync('buy_now');
      if (!buy) {
        return;
      }
      api.get('/api/app/products/' + buy.productId).then((data) => {
        const sku = (data.skus || []).find((s) => s.id === buy.skuId);
        const items = [{
          productId: data.product.id,
          skuId: buy.skuId,
          name: data.product.name,
          skuName: sku ? sku.name : '',
          img: api.img(data.product.cover),
          price: sku ? sku.price : data.product.price,
          priceText: fmt.price(sku ? sku.price : data.product.price),
          quantity: buy.quantity
        }];
        this.applyItems(items);
      }).catch(() => {});
    }
  },

  applyItems(items) {
    let goodsTotal = 0;
    let count = 0;
    items.forEach((it) => {
      goodsTotal += Number(it.price) * it.quantity;
      count += it.quantity;
    });
    this.goodsTotal = goodsTotal;
    this.setData({
      items,
      count,
      goodsTotalText: fmt.price(goodsTotal)
    });
    this.loadConfig().then(() => this.applyFreight());
  },

  loadConfig() {
    const app = getApp();
    return api.get('/api/app/config', null, true)
      .then((config) => {
        app.globalData.config = config;
        this.config = config;
        return config;
      })
      .catch(() => app.globalData.config || {});
  },

  applyFreight() {
    const config = this.config || {};
    const goodsTotal = this.goodsTotal || 0;
    const threshold = Number(config.freeFreightThreshold || 0);
    const baseFreight = Number(config.freightAmount || 0);
    const free = threshold > 0 && goodsTotal >= threshold;
    const freight = free ? 0 : baseFreight;
    this.setData({
      freightFree: freight === 0,
      freightText: fmt.price(freight),
      totalText: fmt.price(goodsTotal + freight)
    });
  },

  onRemark(e) {
    this.setData({ remark: e.detail.value });
  },

  chooseAddress() {
    wx.navigateTo({ url: '/pages/address/list?select=1' });
  },

  submit() {
    if (this.data.submitting) {
      return;
    }
    if (!this.data.address) {
      wx.showToast({ title: '请先选择收货地址', icon: 'none' });
      return;
    }
    if (!this.data.items.length) {
      wx.showToast({ title: '没有待结算的商品', icon: 'none' });
      return;
    }
    this.setData({ submitting: true });
    const payload = {
      addressId: this.data.address.id,
      remark: this.data.remark
    };
    if (this.mode === 'cart') {
      payload.cartItemIds = wx.getStorageSync('checkout_cart_ids') || [];
    } else {
      const buy = wx.getStorageSync('buy_now') || {};
      payload.productId = buy.productId;
      payload.skuId = buy.skuId;
      payload.quantity = buy.quantity;
    }
    api.post('/api/app/orders', payload)
      .then((data) => {
        wx.removeStorageSync('checkout_cart_ids');
        wx.removeStorageSync('buy_now');
        api.get('/api/app/cart/count', null, true).then((count) => {
          getApp().globalData.cartCount = count || 0;
        }).catch(() => {});
        this.setData({ submitting: false });
        wx.showModal({
          title: '订单提交成功',
          content: '是否立即支付 ¥' + fmt.price(data.payAmount) + '？',
          confirmText: '立即支付',
          cancelText: '稍后支付',
          confirmColor: '#ff5a3c',
          success: (res) => {
            if (res.confirm) {
              api.post('/api/app/orders/' + data.orderId + '/pay', {})
                .then(() => {
                  wx.showToast({ title: '支付成功', icon: 'success' });
                  setTimeout(() => {
                    wx.redirectTo({ url: '/pages/order/list?status=1' });
                  }, 900);
                })
                .catch(() => {
                  wx.redirectTo({ url: '/pages/order/detail?id=' + data.orderId });
                });
            } else {
              wx.redirectTo({ url: '/pages/order/detail?id=' + data.orderId });
            }
          }
        });
      })
      .catch(() => this.setData({ submitting: false }));
  }
});