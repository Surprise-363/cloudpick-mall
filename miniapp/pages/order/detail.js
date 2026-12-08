const api = require('../../utils/api');
const fmt = require('../../utils/format');

const STATUS = {
  0: { text: '待付款', desc: '请尽快完成支付，好物即刻出发', cls: 's0' },
  1: { text: '待发货', desc: '商家正在加急为你备货', cls: 's1' },
  2: { text: '待收货', desc: '好物正在飞奔向你', cls: 's2' },
  3: { text: '已完成', desc: '感谢你的信任，期待再次相遇', cls: 's3' },
  4: { text: '已取消', desc: '订单已关闭，欢迎再来逛逛', cls: 's4' }
};

Page({
  data: {
    order: null,
    items: [],
    statusText: '',
    statusDesc: '',
    statusCls: '',
    payText: '0',
    goodsTotalText: '0',
    freightText: '0',
    freightFree: true,
    canPay: false,
    canCancel: false,
    canConfirm: false,
    loading: true
  },

  onLoad(query) {
    this.orderId = query.id;
  },

  onShow() {
    this.load();
  },

  load() {
    api.ensureLogin()
      .then(() => api.get('/api/app/orders/' + this.orderId))
      .then((row) => {
        const o = row.order;
        const st = STATUS[o.status] || STATUS[0];
        const freight = Number(o.freight || 0);
        const goodsTotal = Math.max(0, Number(o.payAmount || 0) - freight);
        this.setData({
          order: {
            ...o,
            createdText: (o.createdAt || '').slice(0, 19),
            payTimeText: (o.payTime || '').slice(0, 19),
            shipTimeText: (o.shipTime || '').slice(0, 19),
            finishTimeText: (o.finishTime || '').slice(0, 19)
          },
          items: row.items.map((it) => ({
            ...it,
            img: api.img(it.cover),
            priceText: fmt.price(it.price)
          })),
          statusText: st.text,
          statusDesc: st.desc,
          statusCls: st.cls,
          payText: fmt.price(o.payAmount),
          goodsTotalText: fmt.price(goodsTotal),
          freightText: fmt.price(freight),
          freightFree: freight === 0,
          canPay: o.status === 0,
          canCancel: o.status === 0,
          canConfirm: o.status === 2,
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  copyOrderNo() {
    wx.setClipboardData({ data: this.data.order.orderNo });
  },

  pay() {
    wx.showModal({
      title: '模拟支付',
      content: '确认支付 ¥' + this.data.payText + ' 吗？',
      confirmText: '确认支付',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.post('/api/app/orders/' + this.orderId + '/pay', {}).then(() => {
            wx.showToast({ title: '支付成功', icon: 'success' });
            this.load();
          });
        }
      }
    });
  },

  cancel() {
    wx.showModal({
      title: '取消订单',
      content: '确定要取消这个订单吗？',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.post('/api/app/orders/' + this.orderId + '/cancel', {}).then(() => {
            wx.showToast({ title: '已取消', icon: 'none' });
            this.load();
          });
        }
      }
    });
  },

  confirm() {
    wx.showModal({
      title: '确认收货',
      content: '请确认已收到商品',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.post('/api/app/orders/' + this.orderId + '/confirm', {}).then(() => {
            wx.showToast({ title: '交易完成', icon: 'success' });
            this.load();
          });
        }
      }
    });
  }
});