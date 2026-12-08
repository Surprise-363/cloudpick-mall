const api = require('../../utils/api');
const fmt = require('../../utils/format');

const STATUS = {
  0: { text: '待付款', cls: 's0' },
  1: { text: '待发货', cls: 's1' },
  2: { text: '待收货', cls: 's2' },
  3: { text: '已完成', cls: 's3' },
  4: { text: '已取消', cls: 's4' }
};

Page({
  data: {
    tabs: [
      { label: '全部', value: '' },
      { label: '待付款', value: 0 },
      { label: '待发货', value: 1 },
      { label: '待收货', value: 2 },
      { label: '已完成', value: 3 }
    ],
    active: 0,
    list: [],
    loading: true
  },

  onLoad(query) {
    let active = 0;
    if (query.status !== undefined && query.status !== '') {
      this.data.tabs.forEach((t, i) => {
        if (String(t.value) === String(query.status)) {
          active = i;
        }
      });
    }
    this.setData({ active });
  },

  onShow() {
    this.load();
  },

  decorate(row) {
    const o = row.order;
    const st = STATUS[o.status] || STATUS[0];
    const count = row.items.reduce((sum, it) => sum + it.quantity, 0);
    return {
      ...o,
      statusText: st.text,
      statusCls: st.cls,
      items: row.items.map((it) => ({
        ...it,
        img: api.img(it.cover),
        priceText: fmt.price(it.price)
      })),
      count,
      payText: fmt.price(o.payAmount),
      createdText: (o.createdAt || '').slice(0, 16),
      canPay: o.status === 0,
      canCancel: o.status === 0,
      canConfirm: o.status === 2
    };
  },

  load() {
    this.setData({ loading: true });
    api.ensureLogin()
      .then(() => {
        const value = this.data.tabs[this.data.active].value;
        return api.get('/api/app/orders' + (value === '' ? '' : '?status=' + value));
      })
      .then((rows) => {
        this.setData({
          list: rows.map((row) => this.decorate(row)),
          loading: false
        });
      })
      .catch(() => this.setData({ loading: false }));
  },

  switchTab(e) {
    this.setData({ active: Number(e.currentTarget.dataset.index) });
    this.load();
  },

  goDetail(e) {
    wx.navigateTo({ url: '/pages/order/detail?id=' + e.currentTarget.dataset.id });
  },

  pay(e) {
    const { id, amount } = e.currentTarget.dataset;
    wx.showModal({
      title: '模拟支付',
      content: '确认支付 ¥' + amount + ' 吗？',
      confirmText: '确认支付',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.post('/api/app/orders/' + id + '/pay', {}).then(() => {
            wx.showToast({ title: '支付成功', icon: 'success' });
            this.load();
          });
        }
      }
    });
  },

  cancel(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '取消订单',
      content: '确定要取消这个订单吗？',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.post('/api/app/orders/' + id + '/cancel', {}).then(() => {
            wx.showToast({ title: '已取消', icon: 'none' });
            this.load();
          });
        }
      }
    });
  },

  confirm(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '确认收货',
      content: '请确认已收到商品',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.post('/api/app/orders/' + id + '/confirm', {}).then(() => {
            wx.showToast({ title: '交易完成', icon: 'success' });
            this.load();
          });
        }
      }
    });
  }
});