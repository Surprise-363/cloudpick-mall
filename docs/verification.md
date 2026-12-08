# 验证记录 — 云选商城

- 日期：2026-12-08（本地时间约 21:20–21:25）
- 基线：`main` @ `12fb4b9`（三端初始实现）
- 目的：核实构建、启动、接口、管理后台与小程序检查命令及结果
- 原则：以下结果均来自本次实际运行；未执行的检查在 §5 标注「待确认」。

## 1. 环境

| 项 | 实测值 |
| --- | --- |
| OS | Windows 10.0.26300（x64），Git Bash |
| JDK（PATH） | OpenJDK 25.0.2 |
| JDK（运行 jar） | `~/.jdks/openjdk-21.0.2`（项目目标 Java 21） |
| Maven | PATH 中无 `mvn`；存在 `D:\apache-maven-3.8.4\bin\mvn.cmd`（本次未执行打包） |
| Node / npm | Node v24.15.0 / npm 11.12.1 |
| MySQL | `db-config.cmd` 配置的 3306 端口 TCP 可达（未记录地址与口令） |
| 后端 | 现有 `server/target/mall-server.jar`（mtime 2026-12-08 10:13），未重新打包 |
| 端口 | 本机 8080 与 5173 已被其他进程占用，本次后端用 18080、管理后台用 5174 |

## 2. 结果汇总

| # | 检查 | 命令 | 结果 |
| --- | --- | --- | --- |
| 1 | 工作区基线 | `git status --short` | 无输出（干净） |
| 2 | 小程序结构 | `node scripts/check-miniapp.mjs` | `OK: 11 pages, 86 files, assets resolved`，退出码 0 |
| 3 | 后端启动 | `java -jar server/target/mall-server.jar`（JDK 21，`SERVER_PORT=18080`，加载 `db-config.cmd`） | `Tomcat started on port 18080`；`Started MallApplication in 4.845 seconds`；Hikari 连接成功 |
| 4 | 公开首页 | `curl http://localhost:18080/api/app/home` | HTTP 200，`code=0` |
| 5 | 种子图片 | `curl http://localhost:18080/images/products/p1.jpg` | HTTP 200 |
| 6 | 角色隔离 | 见 §3.2 | 401/403/200 均符合预期 |
| 7 | 配置校验 | `PUT /api/admin/config` 传 `freightAmount=-1` | HTTP 200，响应体 `code=400`，`message=金额需为非负数字` |
| 8 | API 冒烟 | `node scripts/api-smoke.mjs`（指向 18080） | `40/40 passed` |
| 9 | 管理后台构建 | `npx vite build --outDir <TEMP>/mall-admin-build --emptyOutDir` | `built in 9.31s`；有 >500kB chunk 警告；构建输出在临时目录，未改 `admin/dist` |
| 10 | 管理后台开发服务器 | `npm run dev -- --port 5174 --strictPort` | `ready in 406 ms`；`GET /` 200，标题「云选商城 · 管理后台」 |

## 3. 关键输出

### 3.1 API 冒烟（40/40）

覆盖：管理员登录、看板、首页、商品列表/详情、小程序登录、购物车、地址、下单、支付、订单列表、后台订单/发货、确认收货、用户列表、分类增删、商品新增/修改审核/自审拒绝/审核通过/删除审核、配置读写、轮播增改删、运费计算、取消订单、定时任务手动执行、操作日志。

关键业务输出示例：

```text
PASS  仪表盘数据  -> {"todaySales":0,"yesterdaySales":1663,"todayOrders":2,"pendingShip":4,"totalProducts":9,"totalUsers":6}
PASS  创建订单  -> M2026120821224075130
PASS  禁止审核自己提交的变更
PASS  运费按配置计算
PASS  定时任务手动执行  -> {"closed":0,"confirmed":0}
PASS  操作日志可查询  -> total=7

40/40 passed
```

> 冒烟脚本硬编码 `http://localhost:8080`。因本机 8080 被占用，本次未修改脚本，使用一次性命令替换基址后运行：
> `node --input-type=module -e "$(sed 's|http://localhost:8080|http://localhost:18080|' scripts/api-smoke.mjs)"`
> 常规环境后端在 8080 时直接执行 `node scripts/api-smoke.mjs` 即可。

### 3.2 认证与权限探针

| 请求 | 结果 |
| --- | --- |
| `GET /api/admin/dashboard/all`（无 token） | HTTP 401，`请先登录` |
| 用户 token → `GET /api/admin/dashboard/all` | HTTP 403，`无权访问` |
| 管理员 token → `GET /api/app/cart` | HTTP 403，`无权访问` |
| 管理员 token → 公开 `GET /api/app/home` | HTTP 200，`code=0` |
| 管理员登录 / 小程序登录 | HTTP 200，`code=0`，返回 token |

说明：安全层拒绝使用 HTTP 401/403；业务异常由 `GlobalExceptionHandler` 返回 HTTP 200 + 响应体 `code=400/500`。客户端需同时判断 HTTP 状态与 `body.code`。

### 3.3 管理后台构建

```text
✓ built in 9.31s
(!) Some chunks are larger than 500 kB after minification.
```

- 构建成功，主要体积来自 Element Plus/ECharts 相关 chunk。
- 为遵守「不修改构建产物」，输出目录指向系统临时目录，`admin/dist` 未被本次构建覆盖。

## 4. 复现步骤（常规环境）

```bash
# 1. 初始化开发库（会 DROP 重建表，确认目标库）
mysql -h <host> -P <port> -u <user> -p < db/init.sql

# 2. 构建并启动后端（默认 8080）
build-backend.cmd
start-backend.cmd

# 3. 验证公开接口
curl http://localhost:8080/api/app/home

# 4. API 冒烟（会写入开发库）
node scripts/api-smoke.mjs

# 5. 小程序结构校验
node scripts/check-miniapp.mjs

# 6. 管理后台
cd admin && npm install && npm run dev    # http://localhost:5173
npm run build                             # 产物 admin/dist
```

小程序 UI：微信开发者工具导入 `miniapp`，AppID 选测试号，关闭合法域名校验；`BASE_URL` 默认 `http://localhost:8080`，真机改为电脑内网 IP。

## 5. 未验证与已知边界

| 项 | 状态 | 说明 |
| --- | --- | --- |
| Maven 重新打包 | 待确认 | PATH 无 `mvn`；本次复用已有 jar，未执行 `mvn package` |
| 后端单元/集成测试 | 不存在 | `server/src/test` 为空；无测试可跑 |
| 前端单元测试 | 不存在 | `admin/package.json` 无 test 脚本 |
| 图片上传 | 待确认 | 仅代码审阅；未调用 `POST /api/admin/upload`，避免写入运行时目录 |
| 定时任务自动触发 | 待确认 | 仅验证 `POST /api/admin/jobs/run`；60 秒调度未等待实测 |
| 后台关闭订单 | 待确认 | 接口存在，冒烟未覆盖 |
| 用户禁用/启用效果 | 待确认 | 仅验证用户列表；禁用后登录拒绝为代码审阅 |
| 管理后台全路径 UI | 待确认 | 仅验证构建与入口 200；登录后各页面未逐页回归 |
| 小程序 UI/真机 | 待确认 | 仅结构校验；开发者工具与真机未运行 |
| 真实微信登录 | 待确认 | 未配置真实 AppID/Secret；演示 openid 链路已验证 |
| 真实支付 | 不适用 | 当前为模拟支付，无商户号、签名、回调与对账 |
| 生产部署 | 待确认 | 未验证 Nginx history 回退、HTTPS、备份与多实例调度 |
| CI | 不存在 | 仓库无 CI 配置，构建/验证需手动执行 |

### 5.1 冒烟数据副作用

API 冒烟在开发库中创建/复用了测试数据：1 个小程序用户、1 个地址、2 笔订单（其中 1 笔完成支付/发货/收货，1 笔取消）、若干操作日志；创建的测试分类/商品/轮播在脚本内删除。属脚本预期行为，不要把该库当作干净基线。

### 5.2 端口与进程

- 本机 8080 被其他 Java 进程占用、5173 被其他 Node 进程占用，故本次使用 18080 与 5174。
- 验证结束后已停止本次启动的后端与 Vite 进程；临时构建目录与日志已清理，均不在仓库内。
- 管理后台 `vite.config.js` 的代理目标固定为 `localhost:8080`；后端换端口时，管理后台页面能打开但 API 代理不会自动跟随（需改配置或使用同端口环境）。

### 5.3 其他边界

- 业务错误使用 HTTP 200 + `code`，与安全错误使用 HTTP 401/403 不一致，前端需兼容两种判断。
- `db/init.sql` 含 `DROP TABLE`，禁止对生产库执行。
- 默认管理员口令、开发 JWT 密钥、演示 openid 仅用于本地；生产必须替换（见 `AGENTS.md` §8）。
- 管理后台与小程序共用后端，任何接口变更需两端回归。

## 6. 结论

当前代码在既有 jar + 开发数据库上可启动，公开接口、认证隔离、配置校验与 40 项 API 冒烟全部通过；管理后台可构建、开发服务器可访问；小程序 11 个页面与资源结构完整。生产化所需的重打包、真实微信/支付、UI 全路径回归、图片上传与定时自动触发仍未验证，使用时按 §5 的「待确认」处理。