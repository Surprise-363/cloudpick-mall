# AGENTS.md — 云选商城开发契约

本文件是 AI 代理与人类开发者进入本仓库的第一入口。任何改动前先读本文件，再按「必读顺序」阅读规格、决策与任务板。

## 1. 项目定位

云选商城（Cloud Pick Mall）是一个可运行的三端商城示例：原生微信小程序 + Spring Boot 服务端 + Vue 3 管理后台，覆盖「商品浏览 → 规格选择 → 购物车 → 下单 → 模拟支付 → 发货 → 确认收货」的购物闭环，以及商品变更审核、操作日志、系统配置与定时关单。

- 远端仓库：`Surprise-363/cloudpick-mall`（单仓库 monorepo）
- 定位：演示与教学环境，不是开箱即用的生产系统；未实现项见 §9。
- 原则：行为以代码为准，文档只记录已核实事实；无法确认的内容写「待确认」，不编造数字。
- 约束：本文档类任务只新增/修改文档，不改应用代码、`db-config.cmd`、日志与构建产物。

## 2. 必读顺序

1. `AGENTS.md`（本文件）
2. `README.md` — 功能清单、账号、接口与限制
3. `docs/spec/P0.md` — 本期范围、场景与验收标准
4. `docs/AI_NATIVE.md` — AI 开发闭环、工具链、人工介入点与边界
5. `docs/adr/` — 已定架构决策（不要静默推翻）
6. `docs/tasks/P0.md` — 任务、状态与验证方式
7. `docs/verification.md` — 最近一次实测命令、结果与未验证项

## 3. 技术栈与目录

| 端 | 技术 | 运行形态 |
| --- | --- | --- |
| 服务端 | Spring Boot 3.5.3 / Java 21 / MyBatis-Plus 3.5.12 / MySQL 8 / Spring Security / JJWT 0.12.6 / BCrypt / Lombok | `:8080`，`/api/app` 与 `/api/admin` |
| 管理后台 | Vue 3.5 / Vite 6 / Element Plus 2.9 / ECharts 5 / Vue Router 4 / Axios | 开发 `:5173`，构建产物 `admin/dist` |
| 小程序 | 原生微信小程序（WXML / WXSS / JS），自定义 TabBar，无构建步骤 | 微信开发者工具导入 `miniapp` |
| 验证 | Node 脚本（API 冒烟、页面/资源结构校验）、Vite 构建 | `scripts/*.mjs` |

```text
mall/
├─ server/                     Spring Boot 服务端
│  ├─ pom.xml                  Java 21 / Spring Boot 3.5.3
│  ├─ src/main/java/com/mall/
│  │  ├─ controller/admin/     管理端接口（登录、看板、商品、审核、订单、用户、配置、日志、任务、上传）
│  │  ├─ controller/app/       小程序接口（登录、首页、分类、商品、购物车、地址、订单、配置、用户）
│  │  ├─ service/              业务与配置（OrderService、ProductService、AuditService 等）
│  │  ├─ mapper/               MyBatis-Plus BaseMapper 与自定义 SQL
│  │  ├─ entity/ dto/ vo/      数据实体、请求 DTO、展示 VO
│  │  ├─ config/               SecurityConfig、JwtAuthFilter、DataInitializer、WebConfig
│  │  └─ scheduler/            OrderScheduler（每分钟）
│  ├─ src/main/resources/application.yml
│  └─ storage/images/          种子图片与运行时上传目录（上传子目录已 gitignore）
├─ admin/                      Vue 3 管理后台（10 个视图：登录 + 9 个业务页）
├─ miniapp/                    微信小程序（app.json 声明 11 个页面 + 自定义 TabBar）
├─ db/init.sql                 MySQL 建库、建表、演示数据（含 DROP TABLE）
├─ scripts/
│  ├─ api-smoke.mjs            40 项 API 冒烟（需后端 + 可写开发库）
│  ├─ check-miniapp.mjs        页面文件、静态资源、WXSS 括号校验
│  ├─ capture-*.mjs            Puppeteer 截图辅助（需本机 Chrome，非门禁）
│  └─ gen_images.py / gen_icons.py  Pillow 资源生成
├─ assets_gen/                 资源生成中间产物（gitignore）
├─ db-config.sample.cmd        数据库/端口配置模板
├─ db-config.cmd               本地连接配置（gitignore，禁止提交）
├─ build-backend.cmd           构建 `server/target/mall-server.jar`
├─ start-backend.cmd           启动后端（读取 db-config.cmd）
├─ start-admin.cmd             启动管理后台
└─ start-all.cmd               一键启动后端 + 管理后台
```

## 4. 构建 / 启动 / 验证

### 4.1 环境要求

- JDK 21（`pom.xml` 目标版本；本机 PATH 可能指向更高版本，启动脚本优先 `JAVA_HOME` 与 `~/.jdks/openjdk-21.0.2`）
- Maven 3.8+（本机 `D:\apache-maven-3.8.4\bin\mvn.cmd` 可被 `build-backend.cmd` 自动识别；PATH 中未必有 `mvn`）
- Node.js 18+（本机实测 Node 24.x）
- MySQL 8（库名默认 `mall`，连接参数由 `db-config.cmd` 或环境变量注入）
- 微信开发者工具（运行小程序 UI 时）

### 4.2 初始化数据库

```bash
mysql -h <host> -P <port> -u <user> -p < db/init.sql
```

首次使用复制 `db-config.sample.cmd` 为 `db-config.cmd` 并填写连接信息；该文件已被 `.gitignore` 排除。`db/init.sql` 会删除并重建表，只可对开发库执行。

### 4.3 启动

```bat
:: 首次或后端代码变更后
build-backend.cmd

:: 后端（:8080）
start-backend.cmd

:: 管理后台（:5173，首次自动 npm install）
start-admin.cmd

:: 后端 + 后台
start-all.cmd
```

等价的手工命令：

```bash
cd server && mvn -DskipTests package
cd admin && npm install && npm run dev
```

小程序：用微信开发者工具导入 `miniapp`，AppID 选「测试号」，勾选「不校验合法域名、web-view、TLS 版本以及 HTTPS 证书」；`miniapp/utils/config.js` 的 `BASE_URL` 默认 `http://localhost:8080`，真机预览需改为电脑内网 IP。

### 4.4 端口与健康检查

| 项 | 地址/命令 | 预期 |
| --- | --- | --- |
| 后端 | `http://localhost:8080/api/app/home` | `code=0`，含轮播/分类/推荐 |
| 管理后台 | `http://localhost:5173` | 登录页标题「云选商城 · 管理后台」 |
| MySQL | `db-config.cmd` 中的 host:port | 可连接，库 `mall` 已初始化 |
| 图片 | `http://localhost:8080/images/products/p1.jpg` | 200（种子图存在时） |

端口可用 `SERVER_PORT` 覆盖；管理后台开发端口固定 5173（`admin/vite.config.js`），代理 `/api`、`/images` 到 `localhost:8080`。

### 4.5 验证命令

```bash
# API 冒烟：40 项，需后端已在 8080 且开发库可写（会创建/删除演示数据）
node scripts/api-smoke.mjs

# 小程序结构校验：页面文件、资源引用、WXSS 括号
node scripts/check-miniapp.mjs

# 管理后台生产构建
cd admin && npm run build
```

本仓库当前没有后端单元测试或前端单元测试代码；`scripts/api-smoke.mjs` 与 `check-miniapp.mjs` 是主要自动化门禁。测试结果与未验证项以 `docs/verification.md` 为准。

## 5. 核心模块

### 5.1 后端

- 统一响应 `Result<T>`：`{code,message,data}`，`code=0` 成功；业务异常 `BusinessException` 由 `GlobalExceptionHandler` 转为对应 code/HTTP 状态。
- 认证与授权：`JwtAuthFilter` 解析 `Authorization: Bearer`，把 `role` 注入 `ROLE_<role>`；`SecurityConfig` 要求 `/api/admin/**` 具备 `ROLE_ADMIN`、`/api/app/**` 具备 `ROLE_USER`。
- 公开接口：两个登录接口；`GET /api/app/home`、`/api/app/config`、`/api/app/categories/**`、`/api/app/products/**`；`/images/**`。
- 数据访问：MyBatis-Plus `BaseMapper` + 少量 `@Update` 原子 SQL（SKU 扣减/回补/销量）。
- 事务边界在 service；下单、支付、取消、发货、关单、审核均为 `@Transactional`。
- 图片：`/images/**` 映射到 `mall.storage-root`（默认 `./storage`）下的 `images/`；上传接口仅允许 jpg/jpeg/png/webp/gif，单文件 10MB、请求 30MB，落盘 `images/upload/yyyy-MM/uuid.ext`。

### 5.2 管理后台

视图 10 个：登录、运营总览、商品管理、分类管理、轮播管理、商品审核、订单管理、用户管理、操作日志、系统设置。路由守卫检查 `localStorage.mall_admin_token`；所有请求经 `admin/src/api/http.js`，自动附带 Bearer、解包 `code=0`、401 清理 token 并跳转登录。

### 5.3 小程序

`app.json` 声明 11 个页面：首页、分类、购物车、我的、商品列表、商品详情、订单确认、订单列表、订单详情、地址列表、地址编辑；自定义 TabBar（`custom-tab-bar/`）含购物车角标。请求统一经 `utils/api.js`：自动登录（演示模式用本机稳定 `deviceId` 作为 code）、存储 `mall_token`、401 清理并提示。

### 5.4 订单状态模型

| 值 | 状态 | 可执行动作 |
| --- | --- | --- |
| 0 | 待付款 | 支付、取消、后台关闭、超时自动关闭 |
| 1 | 待发货（已支付） | 后台发货、后台关闭 |
| 2 | 待收货（已发货） | 用户确认收货、超期自动确认 |
| 3 | 已完成 | 终态 |
| 4 | 已取消/已关闭 | 终态 |

- 下单即扣减 SKU 库存（`stock >= qty` 条件更新）并同步扣减商品总库存；取消/关闭/超时关单回补库存。
- 销量在「支付」时累加，不在下单时累加。
- 运费与收货地址在下单时快照到订单；运费按后台配置计算（满包邮门槛免运费，未达门槛收固定运费）。
- 定时任务：`OrderScheduler` 每 60 秒执行，单次最多处理 100 笔；设置页可手动触发同一逻辑。

### 5.5 商品变更审核

- 新增商品即时生效；修改、上下架、删除生成 `product_audit` 待审核记录（`status=0`）。
- 同一商品同时只允许一条待审核记录；存在待审核时编辑/上下架/删除入口禁用。
- 提交人不能审核自己的申请；驳回必须填写原因；通过后变更才真正生效。
- 创建、提交修改/上下架/删除、变更生效、审核通过/驳回均写入 `op_log`（操作人、动作、对象、变更 JSON、IP、时间）。

### 5.6 系统配置

`mall_config` 维护 8 个键：`mallName`、`servicePhone`、`serviceHours`、`aboutText`、`freightAmount`、`freeFreightThreshold`、`orderTimeoutMinutes`（1–1440）、`autoConfirmDays`（1–30）。仅这些键可写，金额必须非负；小程序只读取商城名、客服电话/时间、关于文案与运费参数。

## 6. 代码约定

- 后端：构造器注入（`@RequiredArgsConstructor`）；DTO 用 record；统一 `Result` 返回；业务错误抛 `BusinessException`；不在 controller 写业务；事务在 service；查询用 MyBatis-Plus lambda wrapper。
- 管理端：Vue 3 `<script setup>`；样式放 `src/styles/global.css` 与组件内；不绕过 `src/api/index.js` 直接拼 URL。
- 小程序：页面 JS 用 CommonJS；请求只经 `utils/api.js`；资源放 `miniapp/assets` 并使用本地路径；新增页面必须同时登记 `app.json` 与四件套文件。
- 数据库：schema 与种子数据只维护在 `db/init.sql`，仓库没有迁移工具；改表必须同步更新 `docs/spec/P0.md` 数据基线，并在生产使用独立迁移方案。
- 命名：后端 `*Controller / *Service / *Mapper / *Req / *VO`；前端视图 `*List.vue / Dashboard.vue / Settings.vue`。
- 文档：行为变化先改文档（spec/ADR/task），再改代码；不可逆决策新增 ADR。
- 禁止：提交 `db-config.cmd`、数据库口令、`WECHAT_SECRET`、真实 `JWT_SECRET`；提交日志、`target/`、`admin/dist/`、运行时上传图片。

## 7. 安全与数据不变量

1. 管理端与小程序端 token 不可混用：JWT `role=ADMIN` 只能访问 `/api/admin/**`，`role=USER` 只能访问业务 `/api/app/**`。
2. 小程序用户只能读写自己的地址、购物车、订单；订单查询按 `userId` 过滤，越权返回「订单不存在」。
3. 后台账号分 `admin` 与 `reviewer` 两个默认账号，但数据库中角色同为 `ADMIN`；审核隔离靠「提交人不能审核自己」实现，不是独立 RBAC 角色。
4. 商品修改/上下架/删除必须经过审核记录，禁止直接改库绕过（演示脚本除外）。
5. 下单扣库存必须使用条件更新，禁止先查后减；取消/关闭必须回补且只回补一次（状态校验）。
6. 后台敏感操作必须写 `op_log`；日志 detail 不记录密码、token、AppSecret。
7. 价格、运费、地址在订单中快照，后续商品/配置变更不影响历史订单。
8. 定时任务与手动触发共用 service 逻辑，不复制业务规则。

## 8. 生产注意

1. **密钥与口令只走环境变量**：`DB_*`、`SERVER_PORT`、`JWT_SECRET`、`WECHAT_APPID`、`WECHAT_SECRET`、`STORAGE_ROOT`。`application.yml` 中的默认值与 `db-config.sample.cmd` 仅用于开发。
2. **替换默认账号与 JWT 密钥**：默认管理员/审核员由 `DataInitializer` 创建，首次启动后必须改密；默认 JWT 密钥不得用于生产。
3. **`db/init.sql` 是破坏性脚本**：包含 `DROP TABLE`，生产库禁止直接执行；生产需备份 + 独立迁移脚本。
4. **单机调度**：`@Scheduled` 每节点都会运行，多实例部署需分布式锁或只在一个节点启用任务。
5. **CORS**：当前允许任意来源模式且携带凭证，生产应收敛为管理后台实际域名。
6. **IP 记录**：`OpLogService` 直接取 `X-Forwarded-For` 第一个值，未校验可信代理；部署在反向代理后必须由边缘覆盖该头，否则 IP 可伪造。
7. **模拟支付**：支付接口无签名、无回调、无对账，不能直接接入真实交易。
8. **静态资源**：`admin/dist` 交由 Nginx 托管时需配置 history 路由回退到 `index.html`，并反代 `/api`、`/images` 到后端 8080。
9. **文件与备份**：商品图片存本地磁盘，需与数据库一起备份；容器/多实例部署应改为对象存储。
10. **日志与审计**：生产至少监控后端错误日志、定时任务执行结果、登录失败与审核操作；不要在日志中输出 token 或连接串。

## 9. 已知边界（待确认项见括号）

- 未实现：优惠券、评价、售后/退款、真实物流查询、会员积分、消息推送、多门店、搜索引擎、CDN。
- 支付为模拟；微信登录在未配置 `WECHAT_APPID/SECRET` 时使用 `dev_` 前缀 openid，真实登录链路未验证。
- 无自动化测试代码；依赖 API 冒烟与小程结构校验（`docs/verification.md`）。
- 管理后台与小程序 UI 仅做构建/结构级验证，浏览器全路径与真机回归「待确认」。
- 图片上传接口未纳入冒烟脚本，行为来自代码审阅「待确认」。
- 定时任务仅验证手动触发，自动触发按 README 描述「待确认」。
- 本机 8080/5173 可能被其他项目占用，验证时需换端口（冒烟脚本硬编码 8080）。
- 无 CI 配置；构建与验证需手动执行。

## 10. 文档索引

| 文档 | 内容 |
| --- | --- |
| `AGENTS.md` | 入口契约、命令、约定、生产注意 |
| `README.md` | 功能说明、快速启动、接口清单、演示账号 |
| `docs/AI_NATIVE.md` | AI 开发闭环、工具链、人工介入点、产物边界 |
| `docs/spec/P0.md` | P0 范围、角色、场景、验收标准、数据基线 |
| `docs/adr/0001-three-tier-architecture.md` | 小程序 + 管理后台 + 后端三端结构 |
| `docs/adr/0002-database-init-and-seed.md` | 数据库初始化与种子数据策略 |
| `docs/adr/0003-auth-and-order-state.md` | JWT 认证、权限隔离与订单状态机 |
| `docs/tasks/P0.md` | 任务表（模块、状态、验证方式） |
| `docs/verification.md` | 最近验证命令、结果、已知边界 |