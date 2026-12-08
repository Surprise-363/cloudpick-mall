# 云选商城 · Cloud Pick Mall

一个完整可运行的「商城小程序 + 后台管理」演示项目：原生微信小程序端、Spring Boot 服务端、Vue 3 管理后台，覆盖商品浏览 → 规格选择 → 购物车 → 下单支付 → 发货 → 确认收货的核心购物闭环。

## 功能清单

**微信小程序（原生 WXML / WXSS）**
- 首页：渐变头图、搜索入口、轮播运营位、分类金刚区、精选好物瀑布流
- 分类页：左侧分类 + 右侧商品列表（分页加载）
- 商品：关键字搜索、商品详情、多规格切换、库存校验、商品详情富文本
- 购物车：勾选 / 全选、数量步进、删除、合计与结算
- 下单：地址选择、备注、模拟支付、订单状态流转（取消 / 确认收货 / 物流信息），运费与包邮门槛按后台配置实时计算
- 我的：订单状态统计、收货地址管理（新增 / 编辑 / 删除 / 默认）、客服电话与关于文案来自系统配置
- 自定义 TabBar（含购物车角标）、统一哑光珊瑚色视觉体系

**管理后台（Vue 3 + Element Plus + ECharts）**
- 登录与 JWT 鉴权
- 数据看板：今日销售额 / 订单 / 在售商品 / 用户数、7-14 天销售趋势、分类销售占比、热销 TOP5、最新订单
- 商品管理：搜索筛选、新增 / 编辑（多规格 SKU、价格库存）、上下架、删除、图片上传；修改类操作提交审核
- 商品审核：修改 / 上下架 / 删除申请审核，详情对比当前值与审核后值，支持通过、驳回与审核意见；禁止审核自己提交的变更
- 操作日志：记录商品与审核操作的操作人、动作、对象、变更摘要、IP 与时间，支持模块筛选与详情查看
- 分类管理：增删改查、排序、启用 / 停用
- 轮播管理：轮播图增删改查、图片上传、跳转商品 / 分类、排序与显隐
- 订单管理：状态筛选、订单详情抽屉（状态进度、商品清单、物流）、发货、关闭订单
- 用户管理：搜索、订单数统计、禁用 / 启用
- 系统设置：商城名称、客服电话、运费与包邮门槛、超时关单时长、自动确认收货天数
- 定时任务：超时未支付自动关单（含库存回滚）、发货后自动确认收货，每 1 分钟执行，支持在设置页手动触发

## 技术栈

| 端 | 技术 |
| --- | --- |
| 服务端 | Spring Boot 3.5.3 / Java 21 / MyBatis-Plus 3.5.12 / MySQL 8.4 / JWT / BCrypt |
| 管理后台 | Vue 3.5 / Vite 6 / Element Plus 2.9 / ECharts 5 / Vue Router / Axios |
| 小程序 | 原生微信小程序（WXML / WXSS / JS），自定义 TabBar |
| 测试 | Node 冒烟脚本（40 项 API 用例）+ 小程序结构校验脚本 |

## 目录结构

```
mall/
├─ server/                 Spring Boot 服务端（端口 8080）
├─ admin/                  Vue 3 管理后台（开发端口 5173）
├─ miniapp/                微信小程序工程
├─ db/init.sql             MySQL 建库建表 + 演示数据
├─ scripts/
│  ├─ api-smoke.mjs        API 冒烟测试
│  ├─ check-miniapp.mjs    小程序页面/资源完整性校验
│  ├─ gen_images.py        商品图 / 横幅生成（Pillow）
│  └─ gen_icons.py         TabBar 与功能图标生成（Pillow）
├─ db-config.cmd           数据库连接配置（本地文件，已 gitignore）
├─ db-config.sample.cmd    配置模板
├─ build-backend.cmd       构建后端 jar
├─ start-backend.cmd       启动后端
├─ start-admin.cmd         启动管理后台
└─ start-all.cmd           一键启动后端 + 后台
```

## 快速启动

### 0. 环境要求
- JDK 21、Maven 3.8+
- Node.js 18+
- MySQL 8（本地或远程均可）

### 1. 初始化数据库

```bash
mysql -h <数据库地址> -u root -p < db/init.sql
```

或把 `db/init.sql` 导入到容器内的 MySQL。完成后复制 `db-config.sample.cmd` 为 `db-config.cmd`，填写数据库地址与账号密码（该文件已被 `.gitignore` 排除，不会提交）。

### 2. 启动后端（8080）

```bat
build-backend.cmd     :: 首次或代码变更后构建
start-backend.cmd
```

健康检查：`http://localhost:8080/api/app/home`

> 构建脚本优先尝试本地缓存离线构建（`-o -llr`），失败后自动联网重试。

### 3. 启动管理后台（5173）

```bat
start-admin.cmd
```

- 地址：`http://localhost:5173`
- 账号：`admin` / `admin123`（首次启动自动创建）
- 开发环境已配置 `/api`、`/images` 代理到 `localhost:8080`

### 4. 运行小程序

1. 用**微信开发者工具**导入 `miniapp` 目录；
2. AppID 选择「测试号」或游客模式即可；
3. 详情 → 本地设置 → 勾选 **不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书**；
4. `miniapp/utils/config.js` 中 `BASE_URL` 默认 `http://localhost:8080`，真机预览时改为电脑内网 IP。

> 提示：`project.config.json` 中 appid 保持 `touristappid`；在开发者工具导入时点击「测试号」即可，不要把测试号回写到 `project.config.json`，否则会报「AppID 不合法」。

## 商品审核与操作日志

- **生效规则**：新增商品即时生效；修改、上下架、删除会生成一条待审核申请，审核通过后才真正执行
- **并行限制**：同一商品同时只允许一条待审核申请，存在待审核记录时商品会被标记「待审核」，编辑 / 上下架 / 删除入口禁用
- **审核规则**：提交人不能审核自己的申请；审核员可在「商品审核」页对比当前值与审核后值，通过或填写原因驳回
- **留痕范围**：创建、提交修改、提交上下架、提交删除、变更生效、审核通过、审核驳回均写入 `op_log`，记录操作人、对象、变更摘要、IP 与时间；「操作日志」页支持按模块筛选和查看 JSON 详情

## 配置与定时任务

后台「系统设置」可维护以下配置（存储于 `mall_config` 表）：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| mallName | 云选商城 | 商城名称（小程序首页展示） |
| servicePhone | 400-800-8888 | 客服电话（我的-联系客服） |
| serviceHours | 每日 9:00 - 21:00 | 客服服务时间 |
| aboutText | 云选商城 · 精选好物，品质生活。 | 关于文案 |
| freightAmount | 8.00 | 运费金额（元） |
| freeFreightThreshold | 99.00 | 包邮门槛，商品金额达到则免运费，0 表示不包邮 |
| orderTimeoutMinutes | 30 | 待付款超时关单时长（分钟） |
| autoConfirmDays | 7 | 发货后自动确认收货天数 |

定时任务由 Spring `@Scheduled` 每分钟执行一次，也可在设置页点击「立即执行」：

- **超时未支付自动关单**：关闭创建超过设定分钟数的待付款订单，并回滚 SKU / 商品库存
- **发货后自动确认收货**：将发货超过设定天数仍未确认的订单置为已完成

## 演示数据

- 4 个分类、9 件商品（15 个 SKU）、3 张轮播、5 位用户、20 笔历史订单（覆盖待付款 / 待发货 / 待收货 / 已完成 / 已取消）
- 商品图与横幅为项目内置生成的统一风格插画（`miniapp/assets`、`server/storage`），可随时替换为实拍图
- 小程序首次登录会自动创建一个新的演示用户（基于本机稳定标识）

## 账号与鉴权

| 角色 | 账号 | 说明 |
| --- | --- | --- |
| 超级管理员 | admin / admin123 | 首次启动自动初始化，BCrypt 存储 |
| 审核员 | reviewer / reviewer123 | 首次启动自动初始化；只能审核他人提交的变更 |
| 小程序用户 | 无感登录 | 调用登录接口自动注册，JWT 有效期 7 天 |

## 校验结果

```bat
node scripts/api-smoke.mjs      :: 40/40 通过（登录、看板、商品、购物车、下单、支付、发货、确认收货、分类/轮播 CRUD、配置读写、运费计算、任务手动执行、商品审核流、操作日志）
node scripts/check-miniapp.mjs  :: 11 个页面、86 个文件、静态资源全部解析通过
```

审核流实测：管理员提交修改后商品保持原值并显示「待审核」；管理员审核自己的申请被拒绝；审核员通过后新值生效；删除申请通过后商品移除；全过程写入操作日志。

定时任务实测：构造超时未支付订单后约 48 秒被自动关闭且库存回滚；构造超期未收货订单后约 12 秒自动完成。

## 主要接口

| 模块 | 接口 |
| --- | --- |
| 小程序登录 | `POST /api/app/auth/login` |
| 首页 / 分类 / 商品 | `GET /api/app/home`、`/api/app/categories`、`/api/app/products`、`/api/app/products/{id}` |
| 购物车 | `GET/POST /api/app/cart`、`PUT /api/app/cart/{id}`、`PUT /api/app/cart/select-all`、`DELETE /api/app/cart/{id}` |
| 地址 | `GET/POST /api/app/addresses`、`PUT /api/app/addresses/{id}`、`PUT /api/app/addresses/{id}/default` |
| 订单 | `POST /api/app/orders`、`GET /api/app/orders`、`POST /api/app/orders/{id}/pay|cancel|confirm` |
| 后台登录 | `POST /api/admin/auth/login` |
| 看板 | `GET /api/admin/dashboard/all?days=7` |
| 商品管理 | `GET/POST /api/admin/products`、`PUT/DELETE /api/admin/products/{id}`、`PUT /api/admin/products/{id}/status` |
| 分类管理 | `GET/POST /api/admin/categories`、`PUT/DELETE /api/admin/categories/{id}` |
| 订单管理 | `GET /api/admin/orders`、`GET /api/admin/orders/{id}`、`POST /api/admin/orders/{id}/ship|close` |
| 用户管理 | `GET /api/admin/users`、`PUT /api/admin/users/{id}/status` |
| 轮播管理 | `GET/POST /api/admin/banners`、`PUT/DELETE /api/admin/banners/{id}` |
| 商品审核 | `GET /api/admin/audits`、`GET /api/admin/audits/pending-ids`、`POST /api/admin/audits/{id}/approve|reject` |
| 操作日志 | `GET /api/admin/logs?page=&size=&module=` |
| 系统配置 | `GET/PUT /api/admin/config`、`GET /api/app/config`（公开） |
| 定时任务 | `POST /api/admin/jobs/run`（手动触发） |
| 图片上传 | `POST /api/admin/upload`（multipart，存 `server/storage/images/upload`） |

## 说明与限制

- **模拟支付**：下单后点击「支付」直接将订单置为已支付，未接入微信支付商户号。
- **运费规则**：下单时按后台配置计算运费并快照到订单；修改配置只影响新订单。
- **商品变更**：新增即时生效；修改、上下架、删除走审核流，需审核员账号（reviewer）处理。
- **定时任务**：基于 Spring `@Scheduled` 单机调度，无需额外中间件；多实例部署时需自行加分布式锁。
- **微信登录**：默认演示模式（未配置 `WECHAT_APPID/SECRET` 时使用客户端稳定标识生成 openid）。接入真实小程序时，配置后端环境变量，并把 `miniapp/utils/api.js` 中的 `code` 换成 `wx.login` 返回的 code。
- **库存**：购物车与下单均校验库存，下单时原子扣减，取消 / 关闭订单自动回滚。
- **图片**：种子商品图由后端 `GET /images/**` 托管，小程序内映射为本地 `/assets` 资源；后台新上传图片走后端静态目录。
- **范围**：本版本为核心购物闭环，未包含优惠券、评价、售后 / 退款、真实物流查询。
- **后台部署**：生产环境可将 `admin/dist` 交给 Nginx 托管，需配置 history 路由回退到 `index.html`，并将 `/api`、`/images` 反向代理到后端 8080。