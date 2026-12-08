const api = require('../../utils/api');

Page({
  data: {
    id: null,
    receiver: '',
    phone: '',
    region: ['上海市', '上海市', '浦东新区'],
    detail: '',
    isDefault: false,
    saving: false
  },

  onLoad(query) {
    if (query.id) {
      const id = Number(query.id);
      this.setData({ id });
      this.load(id);
    }
  },

  load(id) {
    api.get('/api/app/addresses').then((list) => {
      const addr = (list || []).find((a) => a.id === id);
      if (!addr) {
        return;
      }
      this.setData({
        receiver: addr.receiver,
        phone: addr.phone,
        region: [addr.province, addr.city, addr.district],
        detail: addr.detail,
        isDefault: addr.isDefault === 1
      });
    }).catch(() => {});
  },

  onInput(e) {
    this.setData({ [e.currentTarget.dataset.field]: e.detail.value });
  },

  onRegion(e) {
    this.setData({ region: e.detail.value });
  },

  onDefault(e) {
    this.setData({ isDefault: e.detail.value });
  },

  save() {
    if (this.data.saving) {
      return;
    }
    const receiver = this.data.receiver.trim();
    const phone = this.data.phone.trim();
    if (!receiver) {
      wx.showToast({ title: '请填写收货人', icon: 'none' });
      return;
    }
    if (!/^1\d{10}$/.test(phone)) {
      wx.showToast({ title: '手机号格式不正确', icon: 'none' });
      return;
    }
    if (!this.data.detail.trim()) {
      wx.showToast({ title: '请填写详细地址', icon: 'none' });
      return;
    }
    this.setData({ saving: true });
    const payload = {
      receiver,
      phone,
      province: this.data.region[0],
      city: this.data.region[1],
      district: this.data.region[2],
      detail: this.data.detail.trim(),
      isDefault: this.data.isDefault ? 1 : 0
    };
    const request = this.data.id
      ? api.put('/api/app/addresses/' + this.data.id, payload)
      : api.post('/api/app/addresses', payload);
    request
      .then(() => {
        wx.showToast({ title: '保存成功', icon: 'success' });
        setTimeout(() => wx.navigateBack(), 600);
      })
      .catch(() => this.setData({ saving: false }));
  },

  remove() {
    wx.showModal({
      title: '删除地址',
      content: '确定要删除这个收货地址吗？',
      confirmColor: '#ff5a3c',
      success: (res) => {
        if (res.confirm) {
          api.del('/api/app/addresses/' + this.data.id).then(() => {
            wx.showToast({ title: '已删除', icon: 'none' });
            setTimeout(() => wx.navigateBack(), 500);
          });
        }
      }
    });
  }
});