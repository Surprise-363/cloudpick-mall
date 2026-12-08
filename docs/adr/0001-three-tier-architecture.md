# ADR 0001：小程序 + 管理后台 + 后端的三端分离结构

- 状态：已接受
- 日期：2026-12-08
- 决策者：项目维护者
- 相关文档：`AGENTS.md`、`docs/spec/P0.md`

## 背景

项目需要同时服务两类客户端：面向消费者的微信小程序，以及面向运营人员的管理后台。两端共享商品、库存、订单、用户、配置与审核数据，但交互方式、鉴权角色和发布节奏不同。仓库为单仓库（monorepo），便于演示与一次性交付。

## 决策

采用三个可独立运行/部署的端，共享一个后端与一个 MySQL 库：

```text
微信小程序 (miniapp/) ──┐
                        ├── HTTP /api/app/**  ──┐
管理后台 (admin/, SPA) ─┘                       ├── Spring Boot (server/) ── MySQL 8 (db/init.sql)
                        └── HTTP /api/admin/** ─┘
                                     │
                                     └── /images/**（本地 storage 目录）
```

1. **接口按客户端分区**：小程序走 `/api/app/**`，管理后台走 `/api/admin/**`；登录接口分别为 `/api/app/auth/login` 与 `/api/admin/auth/login`。
2. **统一后端**：两端共用 `Result<T>`、异常处理、MyBatis-Plus 数据访问与业务 service；不为后台复制一套商品/订单逻辑。
3. **前端分离**：管理后台是 Vue 3 SPA（Vite 构建，开发 5173，生产静态托管）；小程序是原生微信工程，无构建步骤，通过 `BASE_URL` 指向后端。
4. **鉴权按角色隔离**：JWT 的 `role` 声明为 `USER` 或 `ADMIN`，由 Spring Security 分别保护 `/api/app/**` 与 `/api/admin/**`；公开商品接口与图片允许匿名 GET。
5. **静态资源同源**：种子商品图由后端 `/images/**` 托管；后台新上传图片写入同一 `storage` 目录。开发环境由 Vite 代理 `/api`、`/images` 到 8080。
6. **单仓库交付**：三端代码、建库脚本、启动脚本与验证脚本同仓维护，降低演示环境搭建成本。

## 后果

### 正面

- 业务规则（库存、状态机、审核、配置）只有一份实现，避免两端行为漂移。
- 小程序与管理后台可以独立发布；后端接口版本可统一演进。
- 开发期通过 Vite 代理规避跨域；生产可用 Nginx 同源部署。

### 负面 / 风险

- 管理后台与小程序共用后端，任一端的接口变更都可能影响另一端，需要回归两端。
- 当前后端 CORS 允许任意来源且携带凭证，生产必须收敛。
- 图片存在本地磁盘，多实例/容器部署需要共享存储或对象存储。
- 小程序无法像 Web 一样直接复用管理后台组件，样式与交互需分别维护。
- 单仓库无工作区工具，三端依赖与构建命令各自独立。

## 备选方案

| 方案 | 未采用原因 |
| --- | --- |
| 管理后台服务端渲染（Thymeleaf/JSP） | 与小程序共用接口的目标不符，前后端耦合，交互体验差 |
| 为小程序与后台各建一个后端 | 重复实现库存、订单与审核规则，演示成本高，易产生数据不一致 |
| 统一 `/api/**` 仅靠角色区分 | 路径语义弱，安全规则与公开白名单更难审计；当前按客户端分区更直观 |
| 管理后台嵌入后端静态资源 | 构建与发布耦合，无法独立托管到 Nginx |

## 证据

- `server/src/main/java/com/mall/config/SecurityConfig.java`：路径与角色规则。
- `server/src/main/java/com/mall/controller/app/`、`controller/admin/`：两套控制器。
- `admin/vite.config.js`：5173 与 `/api`、`/images` 代理。
- `miniapp/app.json`、`miniapp/utils/config.js`：页面清单与后端地址。
- `server/src/main/java/com/mall/config/WebConfig.java`：`/images/**` 映射。