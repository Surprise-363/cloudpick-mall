const api = require('./utils/api');

App({
  globalData: {
    user: null,
    cartCount: 0,
    config: null
  },
  onLaunch() {
    api.ensureLogin()
      .then(() => api.get('/api/app/cart/count'))
      .then((count) => {
        this.globalData.cartCount = count || 0;
      })
      .catch(() => {});
    api.get('/api/app/config', null, true)
      .then((config) => {
        this.globalData.config = config;
      })
      .catch(() => {});
  }
});