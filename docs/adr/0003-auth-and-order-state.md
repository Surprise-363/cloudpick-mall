# ADR 0003：JWT 认证、权限隔离与订单状态模型

- 状态：已接受
- 日期：2026-12-08
- 决策者：项目维护者
- 相关文档：`AGENTS.md`、`docs/spec/P0.md`

## 背景

系统有两类客户端（小程序、管理后台）和两类身份（消费者、运营人员）。需要无状态鉴权以简化部署，同时保证：
- 小程序用户只能操作自己的购物车、地址与订单；
- 管理端接口只允许运营账号访问；
- 商品变更必须由他人审核；
- 订单在支付、发货、收货、取消、超时之间只能按既定方向流转，库存随之扣减/回补。

## 决策

### 1. JWT 无状态认证

- 登录成功后签发 HS256 JWT：`subject=账号 ID`，自定义声明 `role=USER|ADMIN`，有效期默认 7 天（`mall.jwt.expire-days`）。
- 客户端以 `Authorization: Bearer <token>` 访问；`JwtAuthFilter` 解析成功后构造 `LoginUser(id, role)` 与 `ROLE_<role>` 权限，解析失败保持匿名，由安全规则决定 401/403。
- `SecurityConfig` 关闭 CSRF、使用 `STATELESS` 会话、JSON 返回 401「请先登录」/403「无权访问」。
- 公开白名单：两个登录接口、`/error`；匿名 GET 仅限首页、配置、分类、商品与 `/images/**`。
- 路径隔离：`/api/admin/**` 需要 `ROLE_ADMIN`；`/api/app/**` 需要 `ROLE_USER`。
- 密码使用 BCrypt；后台登录校验账号状态；小程序登录在未配置微信凭据时以 `dev_` + 清洗后的 code 生成 openid，配置 `WECHAT_APPID/WECHAT_SECRET` 后调用微信 `jscode2session`。

### 2. 管理端审核隔离

`admin` 与 `reviewer` 在数据库中角色同为 `ADMIN`，不是独立权限体系。审核隔离通过业务规则实现：`AuditService.approve` 比较 `audit.submitterId` 与当前登录管理员 ID，相同则拒绝（「不能审核自己提交的变更」）。驳回要求填写原因。该规则只约束审核动作，不限制两个账号访问其他管理端接口。

### 3. 订单状态机

订单状态以 `mall_order.status` 小整数表示：

| 值 | 状态 | 允许的转换 |
| --- | --- | --- |
| 0 | 待付款 | → 1 支付；→ 4 用户取消/后台关闭/超时关闭 |
| 1 | 待发货 | → 2 后台发货；→ 4 后台关闭 |
| 2 | 待收货 | → 3 用户确认/超期自动确认 |
| 3 | 已完成 | 终态 |
| 4 | 已取消/已关闭 | 终态 |

- 每次转换都在 service 内先校验当前状态，非法转换抛 `BusinessException`。
- 下单（0）时按 SKU 条件扣减库存（`stock >= qty`），并同步扣减商品总库存；地址、运费、商品名/规格/价格快照到订单与明细。
- 支付（0→1）时累加 SKU 与商品销量；取消/关闭/超时（→4）回补 SKU 与商品库存。
- 定时任务每 60 秒扫描：待付款且创建时间超过配置分钟数 → 关闭；待收货且发货时间超过配置天数 → 完成；单次最多 100 笔，手动触发复用同一 service。

## 后果

### 正面

- 后端无会话状态，便于水平扩展与开发调试；两端共用一套 token 解析。
- 路径 + 角色双重隔离，小程序 token 无法直接调用管理端接口。
- 状态机集中在一个 service，用户端、后台、定时任务共享同一套规则。
- 审核「自审禁止」用最小机制满足演示期的职责分离。

### 负面 / 风险

- JWT 无服务端吊销：改密、禁用账号后已签发 token 在有效期内仍可用（后台登录时才会校验状态）。当前有效期为 7 天，生产应缩短并引入黑名单/版本号。
- 默认 JWT 密钥在 `application.yml` 中有开发默认值，生产必须用 `JWT_SECRET` 覆盖；CORS 当前允许任意来源。
- `reviewer` 与 `admin` 权限相同，只有自审限制；不是真正的 RBAC，无法限制审核员访问商品编辑、配置等页面。
- 状态转换依赖「读状态 → 校验 → 更新」，未使用行锁或版本号；高并发下支付/取消、关闭/发货可能竞争。演示流量可接受，生产需加乐观锁或条件更新并补充销量回滚规则。
- SKU 是库存扣减权威；商品总库存的扣减带 `stock >= qty` 条件但未校验影响行数，展示值可能与 SKU 合计短暂不一致。
- 小程序演示 openid 依赖本机稳定标识，清除缓存会生成新用户；真实微信链路未验证。

## 备选方案

| 方案 | 未采用原因 |
| --- | --- |
| Session + Cookie | 小程序与管理端跨端、跨域场景复杂，需共享会话存储 |
| OAuth2 / Spring Authorization Server | 对单仓库演示过重，增加部署与配置成本 |
| 独立 RBAC（角色-权限表） | 当前只有两种身份，自审限制已满足演示；引入 RBAC 会增加表与前端权限点 |
| 状态枚举表/数据库触发器 | 状态少且规则集中在 Java service，放数据库不利于测试与审计 |
| 支付回调驱动状态 | 未接入真实支付，模拟支付直接置为已支付 |

## 生产建议

1. 用环境变量注入高强度 `JWT_SECRET`，缩短有效期，增加刷新/吊销机制。
2. 将 `reviewer` 拆为独立角色与权限点，限制其只能访问审核相关接口。
3. 为订单状态转换增加行锁/版本号与幂等键，明确关闭已支付订单时销量与退款的处理。
4. 收敛 CORS 到管理后台域名；管理端增加登录失败限流与审计。
5. 接入真实微信登录与支付后，补充 code 一次性校验、支付签名验签与回调幂等。

## 证据

- `server/src/main/java/com/mall/common/JwtUtil.java`、`config/JwtAuthFilter.java`、`config/SecurityConfig.java`
- `server/src/main/java/com/mall/service/AuthService.java`、`config/DataInitializer.java`
- `server/src/main/java/com/mall/service/AuditService.java`（自审限制）
- `server/src/main/java/com/mall/service/OrderService.java`、`mapper/ProductSkuMapper.java`、`scheduler/OrderScheduler.java`
- `admin/src/views/OrderList.vue`（状态文案与可执行动作）