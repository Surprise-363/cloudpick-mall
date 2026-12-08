const BASE = 'http://localhost:8080';
const results = [];

async function call(method, path, body, token) {
  const res = await fetch(BASE + path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: 'Bearer ' + token } : {})
    },
    body: body ? JSON.stringify(body) : undefined
  });
  const json = await res.json();
  return { status: res.status, ...json };
}

function check(name, cond, extra = '') {
  results.push({ name, ok: !!cond });
  console.log(`${cond ? 'PASS' : 'FAIL'}  ${name}${extra ? '  -> ' + extra : ''}`);
}

const admin = await call('POST', '/api/admin/auth/login', { username: 'admin', password: 'admin123' });
check('管理员登录', admin.code === 0 && admin.data?.token);
const at = admin.data?.token;

const dash = await call('GET', '/api/admin/dashboard/all?days=7', null, at);
check('仪表盘数据', dash.code === 0 && dash.data?.trend?.dates?.length === 7,
  JSON.stringify(dash.data?.summary));

const home = await call('GET', '/api/app/home');
check('首页数据(轮播/分类/推荐)', home.code === 0 && home.data?.banners?.length === 3 && home.data?.recommend?.length >= 8);

const list = await call('GET', '/api/app/products?page=1&size=6&categoryId=1');
check('商品列表', list.code === 0 && list.data?.records?.length > 0);

const detail = await call('GET', '/api/app/products/1');
check('商品详情含规格', detail.code === 0 && detail.data?.skus?.length === 2);

const login = await call('POST', '/api/app/auth/login', { code: 'smoke_user_001' });
check('小程序用户登录', login.code === 0 && login.data?.token);
const ut = login.data?.token;

const add1 = await call('POST', '/api/app/cart', { productId: 1, skuId: 1, quantity: 1 }, ut);
const add2 = await call('POST', '/api/app/cart', { productId: 5, skuId: 8, quantity: 2 }, ut);
check('加入购物车', add1.code === 0 && add2.code === 0);

const cart = await call('GET', '/api/app/cart', null, ut);
check('购物车列表', cart.code === 0 && cart.data?.length === 2);

const addr = await call('POST', '/api/app/addresses', {
  receiver: '冒烟测试', phone: '13800001111',
  province: '上海市', city: '上海市', district: '徐汇区',
  detail: '漕溪北路 88 号', isDefault: 1
}, ut);
check('新增收货地址', addr.code === 0 && addr.data?.id);
const addressId = addr.data?.id;

const cartIds = cart.data.map(c => c.id);
const order = await call('POST', '/api/app/orders', { addressId, remark: '冒烟测试订单', cartItemIds: cartIds }, ut);
check('创建订单', order.code === 0 && order.data?.orderId, order.data?.orderNo);
const orderId = order.data?.orderId;

const pay = await call('POST', `/api/app/orders/${orderId}/pay`, {}, ut);
check('模拟支付', pay.code === 0);

const myOrders = await call('GET', '/api/app/orders?status=1', null, ut);
check('订单列表(待发货)', myOrders.code === 0 && myOrders.data?.length === 1);

const aOrders = await call('GET', '/api/admin/orders?page=1&size=5&status=1', null, at);
check('后台订单列表', aOrders.code === 0 && aOrders.data?.records?.length > 0);

const ship = await call('POST', `/api/admin/orders/${orderId}/ship`, { company: '顺丰速运', trackingNo: 'SF9999999999' }, at);
check('后台发货', ship.code === 0);

const confirm = await call('POST', `/api/app/orders/${orderId}/confirm`, {}, ut);
check('确认收货', confirm.code === 0);

const users = await call('GET', '/api/admin/users?page=1&size=5', null, at);
check('后台用户列表', users.code === 0 && users.data?.records?.length > 0);

const cat = await call('POST', '/api/admin/categories', { name: '冒烟分类', sort: 99, status: 1 }, at);
const cats = await call('GET', '/api/admin/categories', null, at);
const newCat = cats.data?.find(c => c.name === '冒烟分类');
check('后台新增分类', cat.code === 0 && !!newCat);
if (newCat) {
  const del = await call('DELETE', `/api/admin/categories/${newCat.id}`, null, at);
  check('后台删除分类', del.code === 0);
}

const np = await call('POST', '/api/admin/products', {
  categoryId: 1, name: '冒烟商品', subtitle: '测试用', cover: '/images/products/p1.jpg',
  price: 9.9, originalPrice: 19.9, status: 1, sort: 0,
  skus: [{ name: '默认', price: 9.9, stock: 10 }]
}, at);
check('后台新增商品', np.code === 0 && np.data);
if (np.data) {
  const pid = np.data;
  const upd = await call('PUT', '/api/admin/products/' + pid, {
    categoryId: 1, name: '冒烟商品-改', subtitle: '审核流测试', cover: '/images/products/p1.jpg',
    price: 8.8, originalPrice: 19.9, status: 0, sort: 0,
    skus: [{ name: '默认', price: 8.8, stock: 5 }]
  }, at);
  check('提交商品修改审核', upd.code === 0);

  const pending = await call('GET', '/api/admin/audits?status=0&page=1&size=20', null, at);
  const audit = pending.data?.records?.find(a => a.productId === pid && a.action === 'UPDATE');
  check('生成待审核记录', !!audit);

  if (audit) {
    const selfApprove = await call('POST', '/api/admin/audits/' + audit.id + '/approve', {}, at);
    check('禁止审核自己提交的变更', selfApprove.code !== 0);

    const reviewerLogin = await call('POST', '/api/admin/auth/login', { username: 'reviewer', password: 'reviewer123' });
    check('审核员登录', reviewerLogin.code === 0 && reviewerLogin.data?.token);
    const rt = reviewerLogin.data?.token;

    const approve = await call('POST', '/api/admin/audits/' + audit.id + '/approve', { comment: '冒烟通过' }, rt);
    check('审核员通过变更', approve.code === 0);

    const changed = await call('GET', '/api/admin/products/' + pid, null, at);
    check('商品修改已生效', changed.data?.product?.name === '冒烟商品-改' && Number(changed.data?.product?.price) === 8.8);

    const delReq = await call('DELETE', '/api/admin/products/' + pid, null, at);
    check('提交商品删除审核', delReq.code === 0);
    const pending2 = await call('GET', '/api/admin/audits?status=0&page=1&size=20', null, at);
    const delAudit = pending2.data?.records?.find(a => a.productId === pid && a.action === 'DELETE');
    check('生成删除审核记录', !!delAudit);
    if (delAudit) {
      const approveDel = await call('POST', '/api/admin/audits/' + delAudit.id + '/approve', { comment: '同意删除' }, rt);
      check('审核员通过删除', approveDel.code === 0);
      const gone = await call('GET', '/api/admin/products/' + pid, null, at);
      check('商品已删除', gone.code !== 0);
    }
  }
}


const appConfig = await call('GET', '/api/app/config');
check('小程序配置接口', appConfig.code === 0 && !!appConfig.data?.mallName, JSON.stringify(appConfig.data));

const adminConfig = await call('GET', '/api/admin/config', null, at);
check('后台配置读取', adminConfig.code === 0 && !!adminConfig.data?.freightAmount);

const saveCfg = await call('PUT', '/api/admin/config', {
  freightAmount: '8.00', freeFreightThreshold: '99.00',
  orderTimeoutMinutes: '30', autoConfirmDays: '7'
}, at);
check('后台配置保存', saveCfg.code === 0);

const banner = await call('POST', '/api/admin/banners', {
  title: '冒烟轮播', subtitle: '测试用', image: '/images/banners/b1.jpg',
  linkType: 0, linkValue: '', sort: 99, status: 0
}, at);
const banners = await call('GET', '/api/admin/banners', null, at);
const newBanner = banners.data?.find(b => b.title === '冒烟轮播');
check('后台新增轮播', banner.code === 0 && !!newBanner);
if (newBanner) {
  const ub = await call('PUT', '/api/admin/banners/' + newBanner.id, {
    title: '冒烟轮播-改', subtitle: '测试用', image: '/images/banners/b1.jpg',
    linkType: 0, linkValue: '', sort: 99, status: 0
  }, at);
  check('后台更新轮播', ub.code === 0);
  const db2 = await call('DELETE', '/api/admin/banners/' + newBanner.id, null, at);
  check('后台删除轮播', db2.code === 0);
}

const freightOrder = await call('POST', '/api/app/orders', {
  addressId, remark: '运费测试', productId: 9, skuId: 14, quantity: 1
}, ut);
check('低于包邮门槛下单', freightOrder.code === 0, JSON.stringify(freightOrder.data));
if (freightOrder.data?.orderId) {
  const fd = await call('GET', '/api/app/orders/' + freightOrder.data.orderId, null, ut);
  check('运费按配置计算', Number(fd.data?.order?.freight) === 8 && Number(fd.data?.order?.payAmount) === 97);
  const cancelFreight = await call('POST', '/api/app/orders/' + freightOrder.data.orderId + '/cancel', {}, ut);
  check('取消运费测试订单', cancelFreight.code === 0);
}

const jobs = await call('POST', '/api/admin/jobs/run', {}, at);
check('定时任务手动执行', jobs.code === 0 && jobs.data?.closed !== undefined, JSON.stringify(jobs.data));

const logs = await call('GET', '/api/admin/logs?page=1&size=10', null, at);
check('操作日志可查询', logs.code === 0 && logs.data?.total > 0, 'total=' + logs.data?.total);

const failed = results.filter(r => !r.ok);
console.log(`\n${results.length - failed.length}/${results.length} passed`);
process.exit(failed.length ? 1 : 0);