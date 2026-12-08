import axios from 'axios';
import { ElMessage } from 'element-plus';

const http = axios.create({
  baseURL: '',
  timeout: 20000
});

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('mall_admin_token');
  if (token) {
    config.headers.Authorization = 'Bearer ' + token;
  }
  return config;
});

http.interceptors.response.use(
  (response) => {
    const body = response.data;
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) {
        return body.data;
      }
      ElMessage.error(body.message || '操作失败');
      return Promise.reject(body);
    }
    return body;
  },
  (error) => {
    const status = error.response?.status;
    if (status === 401) {
      localStorage.removeItem('mall_admin_token');
      localStorage.removeItem('mall_admin_info');
      if (!location.pathname.startsWith('/login')) {
        location.href = '/login';
      }
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请稍后再试');
    }
    return Promise.reject(error);
  }
);

export default http;