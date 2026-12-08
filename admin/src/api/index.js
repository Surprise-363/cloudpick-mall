import http from './http';

export const adminLogin = (data) => http.post('/api/admin/auth/login', data);
export const getProfile = () => http.get('/api/admin/auth/profile');

export const getDashboard = (days = 7) => http.get('/api/admin/dashboard/all', { params: { days } });

export const getProducts = (params) => http.get('/api/admin/products', { params });
export const getProduct = (id) => http.get('/api/admin/products/' + id);
export const createProduct = (data) => http.post('/api/admin/products', data);
export const updateProduct = (id, data) => http.put('/api/admin/products/' + id, data);
export const updateProductStatus = (id, status) => http.put('/api/admin/products/' + id + '/status', { status });
export const deleteProduct = (id) => http.delete('/api/admin/products/' + id);

export const getCategories = () => http.get('/api/admin/categories');
export const createCategory = (data) => http.post('/api/admin/categories', data);
export const updateCategory = (id, data) => http.put('/api/admin/categories/' + id, data);
export const deleteCategory = (id) => http.delete('/api/admin/categories/' + id);

export const getOrders = (params) => http.get('/api/admin/orders', { params });
export const getOrder = (id) => http.get('/api/admin/orders/' + id);
export const shipOrder = (id, data) => http.post('/api/admin/orders/' + id + '/ship', data);
export const closeOrder = (id) => http.post('/api/admin/orders/' + id + '/close');

export const getUsers = (params) => http.get('/api/admin/users', { params });
export const updateUserStatus = (id, status) => http.put('/api/admin/users/' + id + '/status', { status });

export const getBanners = () => http.get('/api/admin/banners');
export const createBanner = (data) => http.post('/api/admin/banners', data);
export const updateBanner = (id, data) => http.put('/api/admin/banners/' + id, data);
export const deleteBanner = (id) => http.delete('/api/admin/banners/' + id);

export const getConfig = () => http.get('/api/admin/config');
export const saveConfig = (data) => http.put('/api/admin/config', data);
export const runJobs = () => http.post('/api/admin/jobs/run');

export const getAudits = (params) => http.get('/api/admin/audits', { params });
export const getAudit = (id) => http.get('/api/admin/audits/' + id);
export const getPendingAuditIds = () => http.get('/api/admin/audits/pending-ids');
export const getPendingAuditCount = () => http.get('/api/admin/audits/pending-count');
export const approveAudit = (id, comment) => http.post('/api/admin/audits/' + id + '/approve', { comment });
export const rejectAudit = (id, comment) => http.post('/api/admin/audits/' + id + '/reject', { comment });

export const getLogs = (params) => http.get('/api/admin/logs', { params });

export const uploadImage = (file) => {
  const formData = new FormData();
  formData.append('file', file);
  return http.post('/api/admin/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
};