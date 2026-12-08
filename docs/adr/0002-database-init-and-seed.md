# ADR 0002：数据库初始化与种子数据策略

- 状态：已接受
- 日期：2026-12-08
- 决策者：项目维护者
- 相关文档：`AGENTS.md`、`db/init.sql`、`server/src/main/java/com/mall/config/DataInitializer.java`

## 背景

项目需要在一台新机器上快速获得可演示的商城数据：分类、商品、SKU、轮播、配置、用户、地址与多状态历史订单；同时需要管理后台可立即登录的账号。仓库没有引入 Flyway/Liquibase 等迁移工具。

## 决策

采用「一个破坏性建库脚本 + 启动时补齐默认管理员」的组合：

1. **`db/init.sql` 是唯一的 schema 与种子数据来源**
   - 创建数据库 `mall`（`utf8mb4`），按外键无关顺序 `DROP TABLE` 后重建 13 张表。
   - 表：`admin`、`app_user`、`category`、`product`、`product_sku`、`product_audit`、`op_log`、`banner`、`mall_config`、`cart_item`、`address`、`mall_order`、`order_item`。
   - 种子数据静态计数：4 个分类、9 件商品、15 个 SKU、3 张轮播、8 条配置、5 个用户（含 1 个禁用）、3 个地址、20 笔历史订单及对应明细。
   - 历史订单覆盖状态 0/1/2/3/4，用于看板、订单筛选与状态流转演示。
   - `init.sql` **不插入** `admin` 记录，避免在 SQL 中固化口令哈希。
2. **默认管理员由后端启动时创建**
   - `DataInitializer` 实现 `CommandLineRunner`，对 `admin` 与 `reviewer` 两个用户名分别检查，不存在才插入。
   - 密码使用 Spring Security `BCryptPasswordEncoder` 编码后写入；角色均为 `ADMIN`；昵称分别为「超级管理员」「审核员」。
   - 用户名/口令可由 `mall.admin-default.*` 配置覆盖，默认值只用于演示。
3. **连接信息外置**
   - 本地复制 `db-config.sample.cmd` 为 `db-config.cmd`，由启动脚本注入 `DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD/SERVER_PORT`；该文件被 `.gitignore` 排除。
   - `application.yml` 仅保留开发默认值与环境变量占位符，不在文档或仓库记录真实口令。
4. **种子图片随仓库提供**
   - 种子商品图/横幅位于 `server/storage/images/` 与 `miniapp/assets/`；后台新上传图片写入 `server/storage/images/upload/`（gitignore）。

## 后果

### 正面

- 新环境一条命令即可得到完整演示数据，UI 与看板无需手工造数。
- 管理员口令不进入 SQL，改密与更换账号由应用层控制。
- 种子数据可重复生成，便于截图、冒烟和回归。

### 负面 / 风险

- `init.sql` 含 `DROP TABLE`，在已有库执行会清空业务数据与操作日志，只可用于开发/演示库。
- 没有版本化迁移：改表需要手工修改 `init.sql`，已部署库不会自动升级，容易出现 schema 漂移。
- 种子数据使用固定 ID（商品 1–9、SKU 1–15、订单 1–20），冒烟脚本与截图脚本依赖这些 ID；改种子需同步脚本。
- `DataInitializer` 只按用户名「不存在则创建」，不会重置已有账号密码；忘记口令需手工处理。
- 演示用户与订单为虚构数据，不应进入生产。

## 备选方案

| 方案 | 未采用原因 |
| --- | --- |
| Flyway/Liquibase 版本化迁移 | 演示项目希望零额外依赖、一条 SQL 完成建库；当前无多环境演进需求 |
| JPA `ddl-auto=update` 自动建表 | 项目使用 MyBatis-Plus，无实体建表能力；自动建表也无法提供种子数据 |
| 在 `init.sql` 写入管理员 BCrypt 哈希 | 口令哈希入库难以轮换，且容易把演示口令扩散到生产 |
| 单独 seed 脚本按环境执行 | 增加启动步骤；当前单脚本已满足演示与冒烟 |

## 生产要求

1. 禁止对生产库执行 `db/init.sql`；生产需备份后使用独立、可回滚的迁移脚本。
2. 首次启动后立即更换 `admin`/`reviewer` 口令，并删除或禁用不需要的演示账号。
3. 数据库口令只经环境变量/密钥系统注入，不写入仓库、日志、截图或文档。
4. 种子用户、地址、订单与商品图片仅用于演示，生产需清理或替换。

## 证据

- `db/init.sql`：建库、13 张表、种子数据与 `DROP TABLE`。
- `server/src/main/java/com/mall/config/DataInitializer.java`：默认管理员幂等创建与 BCrypt。
- `server/src/main/resources/application.yml`：数据源与 `mall.admin-default.*` 占位符。
- `db-config.sample.cmd`、`.gitignore`：连接配置模板与本地配置排除。