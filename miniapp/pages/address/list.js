const api = require('../../utils/api');

Page({
  data: {
    list: [],
    selectMode: false,
    loading: true
  },

  onLoad(query) {
    this.setData({ selectMode: query.select === '1' });
  },

  onShow() {
    this.load();
  },

  load() {
    api.ensureLogin()
      .then(() => api.get('/api/app/addresses'))
      .then((list) => this.setData({ list: list || [], loading: false }))
      .catch(() => this.setData({ loading: false }));
  },

  pick(e) {
    if (!this.data.selectMode) {
      return;
    }
    const item = this.data.list[e.currentTarget.dataset.index];
    wx.setStorageSync('selected_address', item);
    wx.navigateBack();
  },

  edit(e) {
    wx.navigateTo({ url: '/pages/address/edit?id=' + e.currentTarget.dataset.id });
  },

  add() {
    wx.navigateTo({ url: '/pages/address/edit' });
  },

  setDefault(e) {
    const id = e.currentTarget.dataset.id;
    api.put('/api/app/addresses/' + id + '/default', {}).then(() => {
      wx.showToast({ title: '已设为默认', icon: 'none' });
      this.load();
    });
  },

  remove(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '删除地址',
      content: '确定要删除这个收货地址吗？',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.del('/api/app/addresses/' + id).then(() => this.load());
        }
      }
    });
  },

  noop() {
  }
});