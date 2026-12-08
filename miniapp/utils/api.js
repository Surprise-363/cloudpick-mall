const { BASE_URL } = require('./config');

const TOKEN_KEY = 'mall_token';
const USER_KEY = 'mall_user';
const DEVICE_KEY = 'mall_device_id';
let loginPromise = null;

function getToken() {
  return wx.getStorageSync(TOKEN_KEY);
}

function getUser() {
  return wx.getStorageSync(USER_KEY);
}

function deviceId() {
  let id = wx.getStorageSync(DEVICE_KEY);
  if (!id) {
    id = 'dev-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10);
    wx.setStorageSync(DEVICE_KEY, id);
  }
  return id;
}

function request(method, path, data, silent) {
  return new Promise((resolve, reject) => {
    const header = { 'content-type': 'application/json' };
    const token = getToken();
    if (token) {
      header.Authorization = 'Bearer ' + token;
    }
    wx.request({
      url: BASE_URL + path,
      method,
      data,
      header,
      success(res) {
        const body = res.data || {};
        if (res.statusCode === 401) {
          wx.removeStorageSync(TOKEN_KEY);
          reject({ code: 401, message: '请先登录' });
          return;
        }
        if (body.code === 0) {
          resolve(body.data);
        } else {
          if (!silent && body.message) {
            wx.showToast({ title: body.message, icon: 'none' });
          }
          reject(body);
        }
      },
      fail(err) {
        if (!silent) {
          wx.showToast({ title: '网络异常，请检查后端服务', icon: 'none' });
        }
        reject(err);
      }
    });
  });
}

function ensureLogin() {
  if (getToken()) {
    return Promise.resolve(getUser());
  }
  if (loginPromise) {
    return loginPromise;
  }
  loginPromise = new Promise((resolve, reject) => {
    // 演示环境使用稳定的本机标识作为 code；
    // 接入真实微信登录时改为传 wx.login 返回的 code，并配置后端 WECHAT_APPID/SECRET。
    request('POST', '/api/app/auth/login', { code: deviceId() })
      .then((data) => {
        wx.setStorageSync(TOKEN_KEY, data.token);
        wx.setStorageSync(USER_KEY, data.user);
        const app = getApp();
        if (app) {
          app.globalData.user = data.user;
        }
        resolve(data.user);
      })
      .catch(reject);
  }).finally(() => {
    loginPromise = null;
  });
  return loginPromise;
}

function img(url) {
  if (!url) {
    return '';
  }
  if (url.indexOf('http') === 0) {
    return url;
  }
  if (url.indexOf('/images/products/') === 0 || url.indexOf('/images/banners/') === 0) {
    return '/assets' + url;
  }
  if (url.indexOf('/') === 0) {
    return BASE_URL + url;
  }
  return url;
}

module.exports = {
  ensureLogin,
  getUser,
  get: (path, data, silent) => request('GET', path, data, silent),
  post: (path, data, silent) => request('POST', path, data, silent),
  put: (path, data, silent) => request('PUT', path, data, silent),
  del: (path, data, silent) => request('DELETE', path, data, silent),
  img,
  logout() {
    wx.removeStorageSync(TOKEN_KEY);
    wx.removeStorageSync(USER_KEY);
  }
};