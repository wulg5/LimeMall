# 青柠商城 LimeMall

**商城前台 + 运营后台** 的前后端分离电商系统。覆盖商品（SPU/SKU）、订单与售后、会员成长与积分、优惠券与秒杀、在线客服、RBAC 权限、数据看板与支付宝网页支付。项目源于软件工程课程设计，按可部署上线的标准完整实现。

[![CI](https://github.com/wulg5/LimeMall/actions/workflows/ci.yml/badge.svg)](https://github.com/wulg5/LimeMall/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

## 功能特性

### 商城前台（主站 `/` → `/shop`）

- 首页：分类导航、轮播海报与公告、限时秒杀楼层（倒计时）、热销榜、新品、**搜索联想**
- 商品：搜索与分类浏览、SPU/SKU 选择、评分与评价列表、富文本详情（服务端消毒）
- 交易：购物车（localStorage 持久化）、结算（优惠券抵扣、满 99 包邮、金卡/钻石免运费）、**支付宝网页支付**、待付款倒计时与超时自动取消
- 会员：注册登录、成长值/积分双账户、等级徽章与升级进度、**积分商城**（100 积分 = 1 元兑换优惠券）、积分明细、资料编辑与改密
- 售后：退款申请（待发货/已发货/确认收货后 7 天内）、确认收货后评价（一单一品一次）
- 客服：右下角悬浮窗实时会话（WebSocket 推送，断线重连 + 轮询兜底）

### 管理后台（独立入口 `/admin/login`）

- 数据看板：今日订单与成交额、30 天销售趋势、订单状态分布、分类销售占比、热销 TOP10、待办提醒
- 商品管理：商品 SPU/SKU 两级维护、分类树、品牌、上下架、库存调整、图片上传、评价管理
- 订单与售后：多条件查询、发货、关闭订单、**退款审核**（渠道确认后原路退款，同事务回补库存/销量/优惠券并撤回赠分）
- 会员管理：查询、启用/禁用（令牌即时失效）、等级与积分
- 营销管理：优惠券（领取/积分兑换/上下线）、内容管理（轮播与公告）、SKU 级秒杀（服务端强制生效、每人限购）
- 客服工作台：会话制一对一分派（CAS 抢占防重复接待），**仅接待客服可回复**，超管/运营只读监管
- 系统管理：管理员、角色与菜单/按钮级权限（RBAC）、个人中心、操作日志（AOP 自动留痕、密码/私钥脱敏）、支付配置

## 技术栈

| 层 | 技术 |
|----|------|
| 后端 | JDK 21 · Spring Boot 3.3 · MyBatis-Plus 3.5 · Spring Security + JWT · MySQL 5.7+ |
| 前端 | Vue 3 · Vite 5 · Element Plus · Pinia · Vue Router · ECharts |
| 接口文档 | SpringDoc OpenAPI（Swagger UI） |
| 构建与集成 | Maven · npm · GitHub Actions CI |

## 目录结构

```
LimeMall/
├── backend/                 # Spring Boot 后端
│   └── src/main/java/com/limemall/
│       ├── common/          # 统一响应、异常处理、分页
│       ├── config/          # 安全、跨域、MyBatis-Plus、OpenAPI
│       ├── security/        # JWT、密码传输加密、登录限流
│       ├── entity/          # 23 张表实体
│       ├── mapper/          # 数据访问层
│       ├── dto/ vo/         # 请求 / 响应模型
│       ├── service/         # 业务层（订单、支付、积分、客服等）
│       ├── controller/      # 管理端与商城前台接口
│       ├── websocket/       # 客服实时通道
│       └── init/            # 密码初始化与演示订单生成
├── frontend/                # Vue 3 前端
│   └── src/
│       ├── api/             # 按域拆分的接口封装
│       ├── layout/          # 后台布局与商城布局
│       ├── stores/          # 用户 / 购物车状态
│       ├── views/           # 后台页面与 shop 前台页面
│       └── router/          # 路由与权限守卫
├── sql/
│   ├── init.sql             # 建库建表 + 演示数据（可重复执行）
│   └── migrations/          # 已有数据库的增量升级脚本
├── docs/                    # 数据库设计、CentOS 部署指南
├── tools/                   # 调试脚本（密码加密等）
├── start-backend.bat        # Windows 一键启动后端
└── start-frontend.bat       # Windows 一键启动前端
```

## 快速开始

### 环境要求

- JDK 21、Maven 3.9+
- Node.js 18+（推荐 20）
- MySQL 5.7+

### 1. 初始化数据库

```bash
mysql -uroot -p < sql/init.sql
```

脚本创建 `lime_mall` 库、23 张表与演示数据，可重复执行（先删后建）。管理员/会员密码写入占位符 `INIT`，由后端首次启动时 BCrypt 初始化。

默认连接 `127.0.0.1:3306`，账号 `root/123456`，可通过环境变量覆盖（见下方配置表）。

### 2. 启动后端（默认 18080）

Windows 可双击 `start-backend.bat`；或手动执行：

```bash
cd backend
mvn -s maven-settings.xml -DskipTests package
java -jar target/limemall-backend.jar
```

> 需要 `JAVA_HOME` 指向 JDK 21。Windows 下可在项目根目录创建 `setenv.local.bat`（已被 `.gitignore` 忽略）写入本机 JDK 路径，避免污染仓库。

首次启动自动完成：密码 BCrypt 初始化、生成近 30 天演示订单（看板立即有数据）。

### 3. 启动前端（默认 5173）

```bash
cd frontend
npm install
npm run dev
```

### 4. 访问

| 入口 | 地址 |
|------|------|
| 商城前台 | http://localhost:5173/ （自动进入 `/shop`） |
| 管理后台 | http://localhost:5173/admin/login |
| 接口文档 | http://localhost:18080/swagger-ui.html |
| 健康检查 | http://localhost:18080/health |

后端端口默认 **18080**（避开 8080），可用 `SERVER_PORT` 覆盖；Vite 同时监听 `localhost` 与 `127.0.0.1`。

## 配置

### 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `SERVER_PORT` | `18080` | 后端端口 |
| `MYSQL_HOST` / `MYSQL_PORT` | `127.0.0.1` / `3306` | 数据库地址 |
| `MYSQL_DB` | `lime_mall` | 数据库名 |
| `MYSQL_USER` / `MYSQL_PASSWORD` | `root` / `123456` | 数据库账号（生产必须覆盖） |
| `JWT_SECRET` | 内置开发默认值 | JWT 签名密钥（≥32 字节，生产必须替换） |
| `LIME_UPLOAD_DIR` | `uploads` | 上传文件保存目录（生产建议绝对路径） |
| `ORDER_PAY_TIMEOUT_MINUTES` | `30` | 未支付订单自动关闭时限 |
| `CORS_ALLOWED_ORIGINS` | 空 | 跨域额外白名单（前后端同域反代时无需配置） |
| `ALIPAY_APP_ID` 等 `ALIPAY_*` | 空 | 支付宝配置的环境变量兜底（后台配置优先） |

### 支付宝支付

系统内置手工 RSA2 签名的电脑网站支付（`alipay.trade.page.pay`），不依赖第三方 SDK。配置入口：**管理端 → 系统管理 → 支付配置**（存于 `sys_config`，保存立即生效，接口与审计日志中的密钥均脱敏）。

1. 登录[支付宝开放平台](https://open.alipay.com/) → 控制台 → 沙箱应用，获取 **APPID**；
2. 「开发信息 → 接口加签方式」选择 **自定义密钥（RSA2）**，生成密钥对并上传应用公钥，保存**应用私钥**与**支付宝公钥**；
3. 后台填写 APPID、应用私钥、支付宝公钥、异步通知地址（公网可访问）与同步跳转地址，开启「启用支付」并保存；
4. 前台「去支付」跳转收银台，异步通知经验签、金额校验与幂等入账后，订单自动进入待发货。

配置优先级：**后台配置 > 环境变量**。未配置任何支付渠道时，前台发起支付会明确提示「支付功能尚未配置」，不提供模拟入账。

本地开发可用 Cloudflare 免费隧道暴露异步通知地址：

```bash
cloudflared tunnel --url http://127.0.0.1:18080
# 输出形如 https://xxxx-yyyy.trycloudflare.com
# 后台「异步通知地址」填 https://xxxx-yyyy.trycloudflare.com/portal/pay/alipay/notify
# 「同步跳转地址」填 http://localhost:5173/shop/orders
```

> trycloudflare 临时域名随隧道重启变化，需同步更新后台配置；有自有域名时可使用 Named Tunnel 固定域名。

### 已有数据库升级

使用旧版数据库时，启动新后端前按顺序执行尚未应用的迁移脚本：

1. [结算与积分](sql/migrations/2026-11-27-checkout-payment-points.sql)
2. [支付渠道](sql/migrations/2026-11-27-order-payment-channel.sql)
3. [评价与客服](sql/migrations/2026-11-27-comment-visibility-and-chat.sql)
4. [积分兑换与超管角色](sql/migrations/2026-11-28-exchange-retry-and-super-role.sql)

迁移为增量 DDL，保留现有订单、优惠券与积分数据。全新部署直接使用 `sql/init.sql`。

## 演示账号

| 端 | 账号 | 密码 | 角色 |
|----|------|------|------|
| 后台 | admin | admin123 | 超级管理员（全部权限） |
| 后台 | yunying | admin123 | 运营专员（商品/订单/会员/营销） |
| 后台 | kefu / kefu2 | admin123 | 客服专员（订单/退款审核、客服接待） |
| 前台 | m001 ~ m020 | 123456 | 商城会员 |

> ⚠️ 以上为初始化演示账号，**公网部署前请全部修改**（同时须替换 `JWT_SECRET`，见下方部署清单）。前端登录页不预置任何账号密码。

## 部署

生产部署（CentOS + Nginx + systemd）步骤见 [docs/deploy-centos.md](docs/deploy-centos.md)，其中包含反向代理、WebSocket 升级头、上传目录与上线前安全清单。

**上线前至少完成：**

- [ ] 修改全部演示账号口令；
- [ ] 将 `JWT_SECRET` 替换为随机 32+ 位字符串（内置默认值仅供本地开发，泄露后任何人都能伪造令牌）；
- [ ] 修改数据库默认账号口令；
- [ ] 启用 HTTPS；生产建议关闭 Swagger。

- Nginx 同源反代需剥离 `Origin` 头，跨域白名单在公网部署下零维护；
- `/ws/chat` 需转发 `Upgrade`/`Connection` 头；
- `/health` 可用于负载均衡与监控探活。

## 安全设计

- **密码**：数据库一律 BCrypt 哈希；登录密码双通道 RSA 加密传输（安全上下文 WebCrypto OAEP-SHA256，非安全上下文回退纯 JS RSA），**任何环境不发送明文**；服务端强制 `encrypted=true`，登录、注册、改密、新建管理员全链路一致。
- **令牌**：JWT（HS256）签名密钥通过 `JWT_SECRET` 注入，内置默认值仅限本地开发，生产必须替换为随机 32+ 位字符串。
- **注入**：全部 SQL 走 MyBatis 参数化（`#{}`），无用户输入字符串拼接。
- **越权**：RBAC 按钮级权限 + 数据归属校验（订单/优惠券/评价/聊天按会员隔离）；前端路由级权限守卫 + 服务端 `@PreAuthorize` 双保险。
- **登录防护**：连续失败 2 次强制图形验证码，5 次锁定 10 分钟；JWT 每次请求校验账号状态（禁用即失效）。
- **审计**：后台写操作 AOP 留痕，密码/私钥自动脱敏；SQL 控制台日志默认关闭。
- **上传**：扩展名白名单 + UUID 重命名，富文本入库前消毒。
- **支付**：异步通知 RSA2 验签 + app_id/金额校验 + 幂等入账。
- **实时客服**：WebSocket 握手阶段完成 JWT 与账号状态校验，非法令牌直接 403 拒绝升级。
- **会员编号**：对外使用不可遍历的随机业务编号（`user_no`）。

## 设计要点

- **防超卖**：下单扣库存使用条件更新（`stock >= ?` 才扣减），不依赖分布式锁。
- **订单状态机**：状态流转一律 CAS 条件更新；关单与库存、销量、优惠券回补在同一事务内完成；已关闭订单收到迟到付款时自动登记原路退款。
- **超时关单**：定时任务扫描超时未支付订单并自动关闭回补库存。
- **会员双账户**：成长值只增不减、决定等级；积分按等级倍率获取，在积分商城按 100 积分 = 1 元兑换优惠券，12 个月滚动过期（批次账本 FIFO）。
- **积分商城**：复用优惠券体系，积分扣减与券库存均为条件更新；兑换请求号唯一键防重复提交。
- **商品评价**：资格绑定「订单已完成 + 订单归属 + 一单一品一次（唯一键）」。
- **金额计算**：统一 `DECIMAL(10,2)`，实付 = 商品总额 − 优惠 + 运费。
- **双端认证隔离**：JWT 载荷区分 `ADMIN/MEMBER`，后台与前台令牌互不通用。

## 文档

- [数据库设计说明](docs/database-design.md)
- [CentOS 部署指南](docs/deploy-centos.md)

## 贡献

欢迎通过 Issue 反馈问题或提交 Pull Request。建议先创建 Issue 说明问题或需求；PR 保持单一目的，并附上复现步骤或验证方式。

## 许可证

本项目基于 [MIT License](LICENSE) 开源。
