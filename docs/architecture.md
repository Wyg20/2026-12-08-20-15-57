# 银行系统（汇丰风格）Demo — 系统架构设计与任务分解

> 架构师：高见远（Gao）· 架构师
> 依据：产品经理许清楚《银行系统（汇丰风格）Demo PRD》
> 项目代号：`hsbc_style_bank_demo`
> 定位：**可运行演示 Demo**（界面参照汇丰银行，HSBC 红 `#DB0011` + 深灰），P0 共 16 项必须全部覆盖，P1 酌情纳入不阻塞，P2 可忽略。
> 交付口径：Docker Compose 一键启动后端 + 前端 + MySQL + Redis，自动建库建表 + 种子数据，演示账号 `demo_customer / demo_manager / demo_admin`，密码统一 `123456`。

---

## 一、实现方案与框架选型

### 1.1 核心技术挑战

| 挑战 | 说明 | 应对策略 |
|---|---|---|
| **账务一致性（最高优先级）** | 存款/取款/同行转账必须"同增同减 + 记流水"，任一环节失败需整体回滚，不能出现单边账 | 余额变更与流水写入放在**同一个本地事务**；Service 层 `@Transactional(rollbackFor = Exception.class)`；余额用 `UPDATE ... SET balance = balance ± #{amount}` 原子更新；转账双账户更新 + 双流水在单事务内完成 |
| **金额精度** | 银行金额严禁浮点误差 | 全链路 `BigDecimal`，DB 用 `DECIMAL(18,2)`，Java 侧统一 `setScale(2, RoundingMode.HALF_UP)`；前端展示层格式化，计算不落前端 |
| **三角色 RBAC 鉴权** | 客户/经理/管理员权限隔离，接口与菜单双控 | JWT 携带 roleClaim；后端 Spring Security `@PreAuthorize("hasRole('XXX')")`；前端路由守卫 + 菜单按角色过滤；双重校验不互信 |
| **冻结卡不可交易** | 卡状态变更后需阻断交易 | 交易入口统一前置校验卡状态（`ACTIVE` 才放行），冻结/挂失即刻生效 |
| **一键启动与可复现种子数据** | 评审环境零手工干预 | MySQL 容器首次启动执行 `schema.sql`（建库建表）+ `data.sql`（种子数据）；用户密码由后端 `DataSeeder` 用 BCrypt 兜底覆盖，确保演示账号必定可登录 |
| **演示级复杂度的平衡** | 避免臃肿、便于一次性交付 | 后端采用**单 Maven 模块 + 严格分层 package**；Mapper 简单 CRUD 用注解、复杂动态查询用 XML；不引入微服务/消息队列 |

### 1.2 框架选型与版本（明确版本）

**后端**

| 技术 | 版本 | 选型理由 |
|---|---|---|
| Java | 17 (LTS) | Spring Boot 3.5 基线要求，生态成熟稳定 |
| Spring Boot | **3.5.x** | 快速构建、内置事务与安全体系，Demo 开发效率最高（PRD 指定） |
| Spring Web MVC | 随 Boot 3.5 | REST 接口标准方案 |
| Spring Security | 随 Boot 3.5 | 认证授权、`@PreAuthorize` 方法级 RBAC |
| MyBatis | **3.5.x**（`mybatis-spring-boot-starter 3.0.x`） | SQL 可控、贴合账务场景的精确更新语句（PRD 指定） |
| MySQL | **8.0** | `DECIMAL` 精确金额、事务可靠、Docker 镜像稳定 |
| Redis | **7.x**（`redis:7-alpine`） | JWT 退出黑名单 / 验证码与限流预留；Demo 轻量使用 |
| JJWT | **0.12.x** | JWT 签发与解析，Claim 携带 userId/role |
| Lombok | 随 Boot 管理 | 精简实体/DTO 样板代码 |
| Maven | 3.9+ | 单模块构建，Docker 多阶段编译 |

**前端**

| 技术 | 版本 | 选型理由 |
|---|---|---|
| Vue 3 | **3.5.x**（Composition API + `<script setup>`） | 响应式、生态成熟（PRD 指定） |
| TypeScript | **5.x** | 类型安全，接口契约清晰 |
| Vite | **6.x** | 构建快、配置简洁（PRD 指定） |
| Vue Router | **4.x** | 路由 + 守卫实现 JWT 鉴权 |
| Pinia | **2.x** | 轻量状态管理（用户/角色/权限） |
| Axios | **1.x** | 请求/响应拦截器统一处理 Token 与 Result 解包 |
| Element Plus | **2.x** | 中后台组件完备，主题色可覆盖为 HSBC 红 |
| ECharts | **5.x** | 收支趋势图（P2 增强，可后补） |

### 1.3 架构模式与模块划分

采用**分层架构（Controller → Service → Mapper → DB）+ 领域模块内聚**。后端单模块内按业务域分包，前端按视图/API/Store 分层：

```
后端领域模块：common(统一响应/异常/常量) | config | security(JWT/过滤链) |
              user(用户权限/KYC) | account(账户/存取/转账) | transaction(流水/对账单) |
              card(银行卡) | loan(贷款/还款计划) | wealth(理财) | support(电话银行)
前端模块：api(请求封装) | router(守卫) | store(Pinia) | layout | components | views | styles
```

**模块边界原则**：Controller 只做参数校验与编排；业务规则与事务边界全部收敛在 ServiceImpl；Mapper 只做数据存取，不写业务判断。跨模块调用（如理财购买扣账户余额、贷款放款入账）通过对应 Service 暴露接口完成，禁止跨模块直改 Mapper。

### 1.4 账务一致性设计（关键）

1. **统一事务模板**：所有涉及资金变动的方法标注 `@Transactional(rollbackFor = Exception.class)`。
2. **原子余额更新**：`UPDATE account SET balance = balance + #{delta} WHERE id = #{id} AND status='ACTIVE'`，受影响行数校验，为 0 抛异常触发回滚。
3. **取款/转账扣款前校验**：`SELECT balance FROM account WHERE id=#{id} FOR UPDATE`（行锁）后再判断余额充足，避免并发透支（Demo 级示意）。
4. **流水强制成对**：每笔资金变动写一条 `transaction_record`，含 `tx_no`（业务流水号）、`balance_after`（变动后余额）、`direction`（借贷方向）；转账写两条（转出/转入）共用同一 `tx_no` 便于对账追踪。
5. **状态前置校验**：交易前校验账户 `ACTIVE` 且关联银行卡 `ACTIVE`，冻结/挂失账户或卡直接拒绝。

### 1.5 Docker Compose 一键启动设计

| 服务 | 镜像 | 关键配置 |
|---|---|---|
| `mysql` | `mysql:8.0` | `MYSQL_DATABASE=hsbc_demo`、`MYSQL_ROOT_PASSWORD=root123456`；`./sql/schema.sql`、`./sql/data.sql` 挂载至 `/docker-entrypoint-initdb.d/`（**仅数据卷首次初始化时执行**）；端口 `3306` |
| `redis` | `redis:7-alpine` | 端口 `6379`，无持久化要求（Demo） |
| `backend` | 自建（多阶段：`maven:3.9-eclipse-temurin-17` 构建 → `eclipse-temurin:17-jre` 运行） | `depends_on: mysql/redis` + healthcheck；`SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/hsbc_demo`、`SPRING_REDIS_HOST=redis`；端口 `8081` |
| `frontend` | 自建（多阶段：`node:20` 构建 → `nginx:alpine` 托管） | `depends_on: backend`；Nginx 反代 `/api` → `http://backend:8081`；端口 `8080` |

**初始化时机**：MySQL 容器首次启动（数据卷为空）时，entrypoint 按文件名顺序执行 `schema.sql` → `data.sql`，完成建库建表 + 基础种子数据（角色、账户、卡、流水、贷款、理财产品）；后端启动后 `DataSeeder`（`CommandLineRunner`）用 `BCryptPasswordEncoder.encode("123456")` 兜底创建/重置三个演示账号密码，保证一定可登录。

---

## 二、文件列表（相对路径）

> 规模控制：后端单 Maven 模块，前端标准 Vite 结构；文件具体到类名/文件名。

### 2.1 后端（`backend/`）

```
backend/pom.xml
backend/Dockerfile
backend/.dockerignore
backend/src/main/java/com/hsbc/demo/BankDemoApplication.java            # 启动类 + @EnableMethodSecurity
backend/src/main/java/com/hsbc/demo/common/
    Result.java                       # 统一响应体 {code,message,data}
    ResultCode.java                   # 枚举异常码
    BusinessException.java            # 业务异常
    GlobalExceptionHandler.java       # 全局异常处理（含参数校验）
    PageResult.java                   # 分页返回
    MoneyUtil.java                    # BigDecimal 精度工具
backend/src/main/java/com/hsbc/demo/config/
    SecurityConfig.java               # 安全过滤链 + 角色授权规则
    RedisConfig.java                  # RedisTemplate / StringRedisTemplate
    MybatisConfig.java                # mapper 扫描 / 类型别名
    WebConfig.java                    # 跨域 CORS
    DataSeeder.java                   # CommandLineRunner 演示账号兜底
backend/src/main/java/com/hsbc/demo/security/
    JwtTokenProvider.java             # 签发/解析/校验 JWT
    JwtAuthenticationFilter.java      # 请求头解析 Token 注入上下文
    UserPrincipal.java                # 登录主体（userId/username/role）
    AuthEntryPoint.java               # 401 未授权响应
backend/src/main/java/com/hsbc/demo/module/user/
    controller/UserController.java        # 认证 + 用户/KYC + 管理接口
    entity/SysUser.java
    entity/SysRole.java
    dto/LoginRequest.java
    dto/RegisterRequest.java
    dto/KycRequest.java
    dto/ChangePasswordRequest.java
    vo/LoginVO.java
    vo/UserInfoVO.java
    mapper/SysUserMapper.java
    mapper/SysRoleMapper.java
    service/UserService.java
    service/impl/UserServiceImpl.java
backend/src/main/java/com/hsbc/demo/module/account/
    controller/AccountController.java
    entity/Account.java
    dto/OpenAccountRequest.java
    dto/DepositRequest.java
    dto/WithdrawRequest.java
    dto/TransferRequest.java
    vo/AccountVO.java
    mapper/AccountMapper.java
    service/AccountService.java
    service/impl/AccountServiceImpl.java
backend/src/main/java/com/hsbc/demo/module/transaction/
    controller/TransactionController.java
    entity/TransactionRecord.java
    dto/TransactionQueryRequest.java
    vo/TransactionVO.java
    mapper/TransactionMapper.java
    service/TransactionService.java
    service/impl/TransactionServiceImpl.java
backend/src/main/java/com/hsbc/demo/module/card/
    controller/CardController.java
    entity/BankCard.java
    dto/BindCardRequest.java
    vo/CardVO.java
    mapper/CardMapper.java
    service/CardService.java
    service/impl/CardServiceImpl.java
backend/src/main/java/com/hsbc/demo/module/loan/
    controller/LoanController.java
    entity/Loan.java
    entity/RepaymentSchedule.java
    dto/LoanApplyRequest.java
    dto/LoanApproveRequest.java
    vo/LoanVO.java
    mapper/LoanMapper.java
    mapper/RepaymentMapper.java
    service/LoanService.java
    service/impl/LoanServiceImpl.java
backend/src/main/java/com/hsbc/demo/module/wealth/
    controller/WealthController.java
    entity/WealthProduct.java
    entity/WealthHolding.java
    dto/PurchaseRequest.java
    vo/WealthVO.java
    mapper/WealthMapper.java
    service/WealthService.java
    service/impl/WealthServiceImpl.java
backend/src/main/java/com/hsbc/demo/module/support/
    controller/SupportController.java
    entity/CallbackTicket.java
    dto/CallbackRequest.java
    mapper/CallbackMapper.java
    service/SupportService.java
    service/impl/SupportServiceImpl.java
backend/src/main/resources/
    application.yml                       # 数据源/Redis/JWT/端口配置（环境变量覆盖）
    mapper/AccountMapper.xml               # 流水筛选、余额原子更新等动态 SQL
    mapper/TransactionMapper.xml
    mapper/LoanMapper.xml
```

### 2.2 前端（`frontend/`）

```
frontend/package.json
frontend/vite.config.ts                   # 代理 /api → localhost:8081（开发期）
frontend/tsconfig.json
frontend/tsconfig.node.json
frontend/index.html
frontend/.env.development
frontend/Dockerfile                       # node:20 构建 → nginx:alpine
frontend/nginx.conf                       # 静态托管 + /api 反代 backend:8081
frontend/src/main.ts                      # 挂载、Element Plus、Pinia、Router
frontend/src/App.vue                      # 根组件
frontend/src/router/index.ts              # 路由表 + 全局前置守卫（JWT + 角色）
frontend/src/store/index.ts               # Pinia 实例
frontend/src/store/user.ts                # 用户/角色/Token 状态
frontend/src/api/request.ts               # Axios 实例 + 拦截器（Bearer / 401 / Result 解包）
frontend/src/api/auth.ts
frontend/src/api/account.ts
frontend/src/api/transaction.ts
frontend/src/api/card.ts
frontend/src/api/loan.ts
frontend/src/api/wealth.ts
frontend/src/api/support.ts
frontend/src/api/admin.ts
frontend/src/types/index.ts               # 全局 TS 类型（与后端 VO/DTO 对齐）
frontend/src/utils/auth.ts                # Token 本地存储工具
frontend/src/utils/format.ts              # 金额/卡号脱敏/日期格式化
frontend/src/layout/MainLayout.vue        # 顶部深灰导航 + 左侧模块菜单 + 内容区
frontend/src/components/AccountCard.vue   # 账户总览卡片
frontend/src/components/QuickActions.vue  # 快捷操作
frontend/src/components/TransactionItem.vue
frontend/src/components/StatusTag.vue     # 状态标签（审批/卡/持仓）
frontend/src/components/PageHeader.vue
frontend/src/views/Login.vue              # 登录（含注册入口）
frontend/src/views/Register.vue           # 注册
frontend/src/views/Dashboard.vue          # 首页仪表盘
frontend/src/views/Accounts.vue           # 账户管理（开户/余额）
frontend/src/views/Transactions.vue       # 交易页（Tab 存款/取款/转账）
frontend/src/views/Statements.vue         # 流水/对账单
frontend/src/views/Cards.vue              # 银行卡管理（脱敏/冻结/挂失）
frontend/src/views/Loans.vue              # 贷款（客户申请+还款计划 / 经理审批）
frontend/src/views/Wealth.vue             # 理财产品与购买
frontend/src/views/Support.vue            # 电话银行（热线/预约回拨）
frontend/src/views/Admin.vue              # 管理后台（用户/角色）
frontend/src/styles/variables.css         # CSS 变量：HSBC 红 #DB0011 + 深灰
frontend/src/styles/index.css             # 全局样式 + Element Plus 主题覆盖
```

### 2.3 部署与脚本（根目录）

```
docker-compose.yml                        # 四服务编排
sql/schema.sql                            # 建库 + 12 张表 DDL
sql/data.sql                              # 种子数据（角色/账户/卡/流水/贷款/理财产品）
README.md                                 # 一键启动与演示账号说明
```

---

## 三、数据结构与接口

### 3.1 数据库表设计（DDL 要点）

> 库名 `hsbc_demo`，字符集 `utf8mb4`，引擎 `InnoDB`；金额统一 `DECIMAL(18,2)`；主键 `BIGINT AUTO_INCREMENT`；时间 `DATETIME DEFAULT CURRENT_TIMESTAMP`。

| 表名 | 关键字段 | 说明 |
|---|---|---|
| `sys_user` | `id`, `username`(UK), `password_hash`, `real_name`, `id_card`, `phone`, `role_code`(CUSTOMER/MANAGER/ADMIN), `kyc_status`(UNVERIFIED/VERIFIED), `status`(ACTIVE/DISABLED), `create_time` | 用户主表；演示账号固定 id 1/2/3 |
| `sys_role` | `role_code`(PK), `role_name`, `description` | 角色字典，支撑管理后台角色展示 |
| `account` | `id`, `account_no`(UK), `user_id`, `account_type`(DEBIT/LOAN), `balance` DECIMAL(18,2), `currency`='CNY', `status`(ACTIVE/FROZEN), `create_time` | 账户；开户余额 0；贷款放款生成 LOAN 账户 |
| `bank_card` | `id`, `card_no`(UK, 完整存储), `account_id`, `user_id`, `card_type`(DEBIT/CREDIT), `status`(ACTIVE/FROZEN/LOST/UNBOUND), `bind_time` | 卡号展示层脱敏 `6222********0001` |
| `transaction_record` | `id`, `tx_no`, `account_id`, `counterparty_account`, `type`(DEPOSIT/WITHDRAW/TRANSFER_IN/TRANSFER_OUT/LOAN_DISBURSE/LOAN_REPAY/WEALTH_PURCHASE/WEALTH_REDEEM), `amount`, `balance_after`, `direction`(CREDIT/DEBIT), `remark`, `create_time` | 交易流水；转账两笔共用 `tx_no` |
| `loan` | `id`, `loan_no`, `user_id`, `loan_account_id`, `amount`, `term_months`, `purpose`, `annual_rate`, `status`(PENDING/APPROVED/REJECTED/ACTIVE/REPAID), `approve_by`, `approve_time`, `create_time` | 贷款主表 |
| `repayment_schedule` | `id`, `loan_id`, `term_index`, `principal`, `interest`, `total_payment`, `remaining_principal`, `due_date`, `status`(PENDING/PAID) | 等额本息分期计划表 |
| `wealth_product` | `id`, `product_code`, `name`, `annual_rate`, `term_days`, `min_amount`, `risk_level`, `status`(ON_SALE/OFF_SALE), `create_time` | 理财产品（种子模拟数据） |
| `wealth_holding` | `id`, `user_id`, `product_id`, `amount`, `purchase_time`, `status`(HOLDING/REDEEMED) | 理财持仓 |
| `callback_ticket` | `id`, `phone`, `subject`, `status`(PENDING/PROCESSED), `assignee`, `create_time` | 电话银行回拨工单（P1） |

> 索引要点：`account(account_no)`、`bank_card(card_no)`、`transaction_record(account_id, create_time, type)`、`loan(user_id, status)`、`repayment_schedule(loan_id)` 建索引，保证筛选查询效率。

### 3.2 核心实体类（字段与职责）

- **SysUser**：用户身份与角色、KYC 状态，登录鉴权主体来源。
- **Account**：账户余额 `BigDecimal balance`，`account_type` 区分借记/贷款账户，`status` 控制可交易性。
- **BankCard**：卡号完整值入库、统一 `maskedCardNo()` 方法输出脱敏串，关联账户与状态。
- **TransactionRecord**：流水实体，`tx_no` 关联同一业务的多笔分录，`direction` 标记借贷，`balance_after` 支撑对账。
- **Loan / RepaymentSchedule**：贷款申请与审批结果 + 等额本息还款计划明细。
- **WealthProduct / WealthHolding**：产品目录与用户持仓。
- **Result / PageResult / BusinessException / ResultCode**：统一响应与异常契约（见第七节）。

### 3.3 Controller 接口清单

> 统一前缀 `/api`；统一响应体 `Result`；需鉴权接口默认要求 `Authorization: Bearer <JWT>`。

**用户与权限（UserController）**

| 方法 | 路径 | 入参 | 出参 | 权限/说明 |
|---|---|---|---|---|
| POST | `/api/auth/register` | RegisterRequest(username,password,phone) | Result<Long> | 匿名；注册后角色 CUSTOMER、KYC 未认证 |
| POST | `/api/auth/login` | LoginRequest(username,password) | Result\<LoginVO(token,userInfo,role)\> | 匿名；签发 JWT(2h) |
| POST | `/api/auth/logout` | — | Result\<Void\> | 登录；Token 写 Redis 黑名单 |
| GET | `/api/auth/me` | — | Result\<UserInfoVO\> | 登录；当前用户信息 |
| POST | `/api/user/kyc` | KycRequest(realName,idCard,phone) | Result\<Void\> | CUSTOMER；模拟实名认证，置 VERIFIED |
| PUT | `/api/user/password` | ChangePasswordRequest(old,new) | Result\<Void\> | 登录（P2） |
| GET | `/api/admin/users` | page,size | Result\<PageResult\<UserInfoVO\>\> | ADMIN；用户列表 |
| PUT | `/api/admin/users/{id}/status` | status | Result\<Void\> | ADMIN；启用/禁用 |
| GET | `/api/roles` | — | Result\<List\<SysRole\>\> | ADMIN；角色列表 |

**账户与交易（AccountController / TransactionController）**

| 方法 | 路径 | 入参 | 出参 | 权限/说明 |
|---|---|---|---|---|
| POST | `/api/accounts/open` | OpenAccountRequest | Result\<AccountVO\> | CUSTOMER；KYC 后开借记卡账户，余额 0 |
| GET | `/api/accounts` | — | Result\<List\<AccountVO\>\> | 登录；我的账户列表 |
| GET | `/api/accounts/{id}` | id | Result\<AccountVO\> | 登录；账户详情/余额 |
| POST | `/api/accounts/deposit` | DepositRequest(accountId,amount) | Result\<AccountVO\> | 登录；`@Transactional` 加余额+记流水 |
| POST | `/api/accounts/withdraw` | WithdrawRequest(cardNo/accountId,amount) | Result\<AccountVO\> | 登录；校验卡状态与余额 |
| POST | `/api/accounts/transfer` | TransferRequest(fromCardNo,toCardNo,amount) | Result\<Void\> | 登录；双账户更新+双流水，单事务 |
| POST | `/api/accounts/transfer-cross` | 同上 | Result\<Void\> | 登录（P1 跨行模拟） |
| GET | `/api/transactions` | accountId,startDate,endDate,type,page,size | Result\<PageResult\<TransactionVO\>\> | 登录；流水筛选 |
| GET | `/api/transactions/statement` | accountId,month | Result\<List\<TransactionVO\>\> | 登录（P1 月对账单） |
| GET | `/api/transactions/statement/export` | accountId,month | CSV 流 | 登录（P1 CSV 导出） |

**银行卡（CardController）**

| 方法 | 路径 | 入参 | 出参 | 权限/说明 |
|---|---|---|---|---|
| GET | `/api/cards` | — | Result\<List\<CardVO\>\> | 登录；卡号脱敏展示 |
| POST | `/api/cards/bind` | BindCardRequest(accountId,cardType) | Result\<CardVO\> | 登录；绑定借记卡 |
| PUT | `/api/cards/{id}/freeze` | — | Result\<Void\> | 登录；冻结，不可交易 |
| PUT | `/api/cards/{id}/lost` | — | Result\<Void\> | 登录；挂失，不可交易 |
| POST | `/api/cards/{id}/unbind` | — | Result\<Void\> | 登录（P2 解绑） |
| POST | `/api/cards/credit` | BindCardRequest | Result\<CardVO\> | 登录（P1） |
| GET | `/api/cards/{id}/bill` | id | Result\<List\<TransactionVO\>\> | 登录（P1 信用卡账单） |

**贷款（LoanController）**

| 方法 | 路径 | 入参 | 出参 | 权限/说明 |
|---|---|---|---|---|
| POST | `/api/loans/apply` | LoanApplyRequest(amount,termMonths,purpose) | Result\<LoanVO\> | CUSTOMER；状态 PENDING |
| GET | `/api/loans/my` | — | Result\<List\<LoanVO\>\> | CUSTOMER；我的贷款 |
| GET | `/api/loans/{id}/schedule` | id | Result\<List\<RepaymentSchedule\>\> | 登录；等额本息计划表 |
| GET | `/api/loans/pending` | — | Result\<List\<LoanVO\>\> | MANAGER；待审批列表 |
| POST | `/api/loans/{id}/approve` | LoanApproveRequest(approve,remark) | Result\<Void\> | MANAGER；通过→生成贷款账户并放款+还款计划 |
| POST | `/api/loans/{id}/reject` | LoanApproveRequest(remark) | Result\<Void\> | MANAGER；拒绝 |
| POST | `/api/loans/{id}/repay` | amount | Result\<Void\> | 登录（P1 主动还款） |

**理财（WealthController）**

| 方法 | 路径 | 入参 | 出参 | 权限/说明 |
|---|---|---|---|---|
| GET | `/api/wealth/products` | — | Result\<List\<WealthVO\>\> | 登录；产品列表 |
| POST | `/api/wealth/purchase` | PurchaseRequest(productId,amount) | Result\<Void\> | 登录；校验起购额→扣余额+记持仓+流水（事务） |
| GET | `/api/wealth/holdings` | — | Result\<List\<WealthHolding\>\> | 登录；我的持仓（P1 展示） |
| POST | `/api/wealth/{id}/redeem` | — | Result\<Void\> | 登录（P1 赎回） |

**电话银行（SupportController，P1）**

| 方法 | 路径 | 入参 | 出参 | 权限/说明 |
|---|---|---|---|---|
| GET | `/api/support/hotline` | — | Result\<Object\> | 登录；客服热线信息 |
| POST | `/api/support/callback` | CallbackRequest(phone,subject) | Result\<Void\> | 登录；生成工单 PENDING |
| GET | `/api/support/callbacks` | — | Result\<List\<CallbackTicket\>\> | MANAGER；工单列表 |

### 3.4 类图（Mermaid）

```mermaid
classDiagram
    class Result~T~ {
        +int code
        +String message
        +T data
        +static success(T data) Result
        +static error(int code, String msg) Result
    }
    class BusinessException {
        +int code
        +String message
    }
    class SysUser {
        +Long id
        +String username
        +String passwordHash
        +String realName
        +String roleCode
        +String kycStatus
        +String status
    }
    class SysRole {
        +String roleCode
        +String roleName
        +String description
    }
    class Account {
        +Long id
        +String accountNo
        +Long userId
        +String accountType
        +BigDecimal balance
        +String status
    }
    class BankCard {
        +Long id
        +String cardNo
        +Long accountId
        +Long userId
        +String cardType
        +String status
        +maskedCardNo() String
    }
    class TransactionRecord {
        +Long id
        +String txNo
        +Long accountId
        +String type
        +BigDecimal amount
        +BigDecimal balanceAfter
        +String direction
    }
    class Loan {
        +Long id
        +String loanNo
        +Long userId
        +Long loanAccountId
        +BigDecimal amount
        +int termMonths
        +String status
    }
    class RepaymentSchedule {
        +Long id
        +Long loanId
        +int termIndex
        +BigDecimal principal
        +BigDecimal interest
        +BigDecimal remainingPrincipal
    }
    class WealthProduct {
        +Long id
        +String name
        +BigDecimal annualRate
        +BigDecimal minAmount
    }
    class WealthHolding {
        +Long id
        +Long userId
        +Long productId
        +BigDecimal amount
    }
    class CallbackTicket {
        +Long id
        +String phone
        +String subject
        +String status
    }
    class JwtTokenProvider {
        +String createToken(UserPrincipal p) 
        +boolean validate(String token)
        +UserPrincipal parse(String token)
    }
    class UserService {
        +login(LoginRequest) LoginVO
        +register(RegisterRequest) Long
        +kyc(Long userId, KycRequest) void
    }
    class AccountService {
        +openAccount(Long userId) AccountVO
        +deposit(DepositRequest) AccountVO
        +withdraw(WithdrawRequest) AccountVO
        +transfer(TransferRequest) void
    }
    class TransactionService {
        +query(TransactionQueryRequest) PageResult
        +record(TransactionRecord) void
    }
    class LoanService {
        +apply(Long userId, LoanApplyRequest) LoanVO
        +approve(Long id, boolean ok) void
        +buildSchedule(Loan) List
    }
    class WealthService {
        +purchase(Long userId, PurchaseRequest) void
    }
    class UserController
    class AccountController
    class TransactionController
    class LoanController
    class WealthController

    SysUser "1" --> "1" SysRole : roleCode
    SysUser "1" --> "*" Account : owns
    SysUser "1" --> "*" BankCard : holds
    SysUser "1" --> "*" Loan : applies
    SysUser "1" --> "*" WealthHolding : holds
    Account "1" --> "1" BankCard : binds
    Account "1" --> "*" TransactionRecord : has
    Loan "1" --> "*" RepaymentSchedule : generates
    WealthProduct "1" --> "*" WealthHolding : purchasedAs
    JwtTokenProvider ..> UserPrincipal : produces
    UserController --> UserService
    AccountController --> AccountService
    TransactionController --> TransactionService
    LoanController --> LoanService
    WealthController --> WealthService
    UserService ..> SysUser
    AccountService ..> Account
    AccountService ..> TransactionService : records via
    LoanService ..> Loan
    LoanService ..> Account : disburses to
    WealthService ..> WealthHolding
    WealthService ..> Account : debits via
    UserService ..> BusinessException : throws
```

---

## 四、程序调用流程（时序图 Mermaid）

### 4.1 登录鉴权

```mermaid
sequenceDiagram
    participant U as 用户
    participant V as 前端 Login.vue
    participant R as 路由守卫
    participant A as Axios拦截器
    participant F as JwtAuthenticationFilter
    participant C as UserController
    participant S as UserService
    participant DB as MySQL
    participant RD as Redis

    U->>V: 输入 username/password
    V->>A: POST /api/auth/login
    A->>C: 转发（无 Token）
    C->>S: login(req)
    S->>DB: 按 username 查 SysUser
    DB-->>S: 用户记录
    S->>S: BCrypt.matches(password, hash)
    S->>S: JwtTokenProvider.createToken(userId, role, 2h)
    S-->>C: LoginVO(token, userInfo, role)
    C-->>A: Result.success(LoginVO)
    A-->>V: 解包 data
    V->>V: auth.ts 存 Token 与角色，跳转首页
    Note over R: 后续路由跳转时守卫校验 Token 存在与角色
    U->>V: 访问 /loans
    R->>R: 无 Token → 重定向 /login；角色不符 → 403 页
    V->>A: 带 Authorization: Bearer token 的请求
    A->>F: 请求进入后端过滤链
    F->>F: validate(token) 解析 Claim 注入 UserPrincipal
    RD-->>F: 校验黑名单（退出后置位）
    F->>C: 放行到 Controller（@PreAuthorize 二次校验角色）
```

### 4.2 存款 / 取款

```mermaid
sequenceDiagram
    participant U as 客户
    participant V as 前端 Transactions.vue
    participant C as AccountController
    participant S as AccountServiceImpl @Transactional
    participant AM as AccountMapper
    participant CM as CardMapper
    participant TM as TransactionMapper

    U->>V: 选择存款/取款，输入金额
    V->>C: POST /api/accounts/deposit 或 /withdraw
    C->>S: deposit(req)/withdraw(req)
    S->>S: MoneyUtil 校验金额>0且2位小数
    alt 取款
        S->>CM: 按卡号查 BankCard
        CM-->>S: 卡状态
        S->>S: 卡非 ACTIVE → 抛 BusinessException(卡不可交易)
        S->>AM: SELECT balance FOR UPDATE
        AM-->>S: 当前余额
        S->>S: 余额不足 → 抛 BusinessException(余额不足)
    end
    S->>AM: UPDATE account SET balance = balance ± amount
    AM-->>S: 受影响行数=1
    S->>TM: INSERT transaction_record(type, amount, balanceAfter, direction)
    TM-->>S: 写入成功
    S-->>C: AccountVO(最新余额)
    C-->>V: Result.success
    V-->>U: 提示成功并刷新余额/流水
    Note over S,TM: 任一异常 → 事务整体回滚，余额与流水同进同退
```

### 4.3 同行转账

```mermaid
sequenceDiagram
    participant U as 客户
    participant V as 前端 Transactions.vue
    participant C as AccountController
    participant S as AccountServiceImpl @Transactional
    participant AM as AccountMapper
    participant CM as CardMapper
    participant TM as TransactionMapper

    U->>V: 输入转出卡号/转入卡号/金额
    V->>C: POST /api/accounts/transfer
    C->>S: transfer(req)
    S->>S: 校验金额、转出≠转入卡号
    S->>CM: 查转出卡与转入卡状态
    CM-->>S: 均 ACTIVE
    S->>AM: SELECT 转出账户 balance FOR UPDATE
    AM-->>S: 余额
    S->>S: 余额不足 → 抛异常回滚
    S->>AM: UPDATE 转出账户 balance = balance - amount
    S->>AM: 查转入账户并 UPDATE balance = balance + amount
    S->>TM: INSERT 转出流水(TRANSFER_OUT, DEBIT, tx_no=T)
    S->>TM: INSERT 转入流水(TRANSFER_IN, CREDIT, tx_no=T)
    Note over S,TM: 两账户更新 + 两流水同处一个事务，tx_no 关联
    S-->>C: 成功
    C-->>V: Result.success
    V-->>U: 提示转账成功，双方余额更新
```

### 4.4 贷款审批与放款

```mermaid
sequenceDiagram
    participant CU as 客户
    participant MV as 经理端 Loans.vue
    participant C as LoanController
    participant S as LoanServiceImpl @Transactional
    participant AM as AccountMapper
    participant LM as LoanMapper
    participant RM as RepaymentMapper
    participant TM as TransactionMapper

    CU->>C: POST /api/loans/apply (amount,term,purpose)
    C->>S: apply(userId, req)
    S->>LM: INSERT loan(status=PENDING)
    S-->>CU: 状态待审批
    MV->>C: GET /api/loans/pending
    C-->>MV: 待审批列表
    MV->>C: POST /api/loans/{id}/approve (approve=true)
    C->>S: approve(id, true)
    S->>S: 校验当前用户角色 MANAGER
    S->>LM: UPDATE loan status=APPROVED
    S->>AM: INSERT 贷款账户(account_type=LOAN, balance=0)
    S->>AM: UPDATE 客户关联借记账户 balance += amount
    S->>TM: INSERT 放款流水(LOAN_DISBURSE, CREDIT)
    S->>S: 等额本息计算 buildSchedule()
    S->>RM: 批量 INSERT repayment_schedule
    S->>LM: UPDATE loan status=ACTIVE, loan_account_id
    S-->>MV: 成功
    MV-->>CU: 客户可见贷款与还款计划
    Note over S,RM: 审批+开户+放款+还款计划单事务，失败全回滚
```

### 4.5 理财购买

```mermaid
sequenceDiagram
    participant U as 客户
    participant V as 前端 Wealth.vue
    participant C as WealthController
    participant S as WealthServiceImpl @Transactional
    participant WM as WealthMapper
    participant AM as AccountMapper
    participant TM as TransactionMapper

    U->>V: 选择产品，输入购买金额
    V->>C: POST /api/wealth/purchase
    C->>S: purchase(userId, req)
    S->>WM: 查 WealthProduct 与在售状态
    WM-->>S: 产品信息
    S->>S: 校验 amount ≥ minAmount
    S->>AM: SELECT 余额 FOR UPDATE + 校验充足
    S->>AM: UPDATE 余额 -= amount
    S->>WM: INSERT wealth_holding(status=HOLDING)
    S->>TM: INSERT 流水(WEALTH_PURCHASE, DEBIT)
    S-->>C: 成功
    C-->>V: Result.success
    V-->>U: 购买成功，可查看持仓
```

---

## 五、任务列表（有序，含依赖关系）

> **交付约束**：不超过 5 个任务；每个任务 ≥3 个相关文件；T01 为项目基础设施；按依赖顺序实施。每个任务内部按"实施子项"批量落地，颗粒度清晰。

### T01 — 项目基础设施（P0，依赖：无）

**源文件**：
- `docker-compose.yml`
- `backend/pom.xml`、`backend/Dockerfile`、`backend/.dockerignore`
- `backend/src/main/java/com/hsbc/demo/BankDemoApplication.java`
- `backend/src/main/resources/application.yml`
- `frontend/package.json`、`frontend/vite.config.ts`、`frontend/tsconfig.json`、`frontend/tsconfig.node.json`、`frontend/index.html`、`frontend/.env.development`
- `frontend/Dockerfile`、`frontend/nginx.conf`
- `frontend/src/main.ts`、`frontend/src/App.vue`
- `sql/schema.sql`、`sql/data.sql`
- `README.md`

**实施子项**：① 后端 pom 全依赖锁定版本 + 启动类 + application.yml（数据源/Redis/JWT 环境变量化）；② 前端工程骨架 + Vite 代理 + Nginx 反代；③ Docker Compose 四服务编排 + 健康检查 + 卷挂载；④ `schema.sql` 建 12 张表、`data.sql` 基础种子数据；⑤ README 启动说明。

### T02 — 公共基础设施与数据访问层（P0，依赖：T01）

**源文件**：
- `common/`：`Result.java`、`ResultCode.java`、`BusinessException.java`、`GlobalExceptionHandler.java`、`PageResult.java`、`MoneyUtil.java`
- `config/`：`SecurityConfig.java`、`RedisConfig.java`、`MybatisConfig.java`、`WebConfig.java`、`DataSeeder.java`
- `security/`：`JwtTokenProvider.java`、`JwtAuthenticationFilter.java`、`UserPrincipal.java`、`AuthEntryPoint.java`
- 各模块 `entity/`（SysUser、SysRole、Account、BankCard、TransactionRecord、Loan、RepaymentSchedule、WealthProduct、WealthHolding、CallbackTicket）
- 各模块 `mapper/`（SysUserMapper、SysRoleMapper、AccountMapper、TransactionMapper、CardMapper、LoanMapper、RepaymentMapper、WealthMapper、CallbackMapper）
- `resources/mapper/`：`AccountMapper.xml`、`TransactionMapper.xml`、`LoanMapper.xml`

**实施子项**：① 统一响应体/异常码/全局异常处理；② JWT 工具 + 过滤链 + Spring Security 角色规则；③ Redis/CORS/MyBatis 配置；④ 全实体类与 DTO/VO 骨架；⑤ Mapper 接口 + 关键 XML（余额原子更新、流水动态筛选）；⑥ `DataSeeder` 演示账号 BCrypt 兜底。

### T03 — 后端业务服务与 Controller（P0，依赖：T02）

**源文件**：
- `module/user/controller/UserController.java`、`service/UserService.java`、`service/impl/UserServiceImpl.java`、`dto/*`、`vo/*`
- `module/account/controller/AccountController.java`、`service/AccountService.java`、`service/impl/AccountServiceImpl.java`、`dto/*`、`vo/*`
- `module/transaction/controller/TransactionController.java`、`service/TransactionService.java`、`service/impl/TransactionServiceImpl.java`、`dto/*`、`vo/*`
- `module/card/controller/CardController.java`、`service/CardService.java`、`service/impl/CardServiceImpl.java`、`dto/*`、`vo/*`
- `module/loan/controller/LoanController.java`、`service/LoanService.java`、`service/impl/LoanServiceImpl.java`、`dto/*`、`vo/*`
- `module/wealth/controller/WealthController.java`、`service/WealthService.java`、`service/impl/WealthServiceImpl.java`、`dto/*`、`vo/*`
- `module/support/controller/SupportController.java`、`service/SupportService.java`、`service/impl/SupportServiceImpl.java`、`dto/*`

**实施子项**：① 用户/认证/KYC/管理接口；② 账户开户 + 存取款 + 转账（`@Transactional` 账务一致性核心）；③ 流水查询/对账单/CSV；④ 绑卡/冻结/挂失（状态校验拦截交易）；⑤ 贷款申请/审批放款/等额本息还款计划；⑥ 理财购买/持仓；⑦ 电话银行 P1。

### T04 — 前端页面与交互（P0，依赖：T01；接口联调依赖 T03）

**源文件**：
- `router/index.ts`、`store/index.ts`、`store/user.ts`、`utils/auth.ts`、`utils/format.ts`、`types/index.ts`
- `api/`：`request.ts`、`auth.ts`、`account.ts`、`transaction.ts`、`card.ts`、`loan.ts`、`wealth.ts`、`support.ts`、`admin.ts`
- `layout/MainLayout.vue`、`components/`（AccountCard、QuickActions、TransactionItem、StatusTag、PageHeader）
- `views/`（Login、Register、Dashboard、Accounts、Transactions、Statements、Cards、Loans、Wealth、Support、Admin）
- `styles/`：`variables.css`、`index.css`

**实施子项**：① Axios 拦截器 + Pinia + JWT 路由守卫 + 角色菜单过滤；② 全局 HSBC 红 `#DB0011` + 深灰主题、MainLayout 框架；③ 登录/注册/仪表盘；④ 账户/交易/流水/银行卡页；⑤ 贷款（双视角）/理财/电话银行/管理后台页；⑥ 所有空态/加载态/错误反馈可见。

### T05 — 集成联调与部署验证（P0，依赖：T03、T04）

**源文件**：
- `docker-compose.yml`（联调微调）、`backend/src/main/resources/application.yml`（环境变量校准）
- `frontend/nginx.conf`（反代校验）、`sql/data.sql`（种子数据校准）
- `README.md`（验收步骤补充）

**实施子项**：① `docker compose up -d` 全栈启动验证；② 三演示账号登录 + 角色权限隔离验证；③ **账务一致性验证**：存款/取款/同行转账同增同减 + 流水成对 + 冻结卡拒交易；④ 贷款审批放款 + 还款计划 + 理财购买数据变化验证；⑤ 种子数据与 HSBC 视觉规范验收；⑥ 修复联调问题直至 P0 全通过。

---

## 六、依赖包列表

### 6.1 后端 `backend/pom.xml` 关键依赖

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>3.5.0</version>
</parent>
<properties><java.version>17</java.version></properties>
<dependencies>
  <!-- Spring Boot 3.5 -->
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-redis</artifactId></dependency>
  <!-- MyBatis 3.5.x (starter 3.0.x) -->
  <dependency><groupId>org.mybatis.spring.boot</groupId><artifactId>mybatis-spring-boot-starter</artifactId><version>3.0.4</version></dependency>
  <!-- MySQL 8 -->
  <dependency><groupId>com.mysql</groupId><artifactId>mysql-connector-j</artifactId><scope>runtime</scope></dependency>
  <!-- JJWT 0.12.x -->
  <dependency><groupId>io.jsonwebtoken</groupId><artifactId>jjwt-api</artifactId><version>0.12.6</version></dependency>
  <dependency><groupId>io.jsonwebtoken</groupId><artifactId>jjwt-impl</artifactId><version>0.12.6</version><scope>runtime</scope></dependency>
  <dependency><groupId>io.jsonwebtoken</groupId><artifactId>jjwt-jackson</artifactId><version>0.12.6</version><scope>runtime</scope></dependency>
  <!-- Lombok -->
  <dependency><groupId>org.projectlombok</groupId><artifactId>lombok</artifactId><optional>true</optional></dependency>
  <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-test</artifactId><scope>test</scope></dependency>
</dependencies>
```

### 6.2 前端 `frontend/package.json` 关键依赖

```json
{
  "dependencies": {
    "vue": "^3.5.13",
    "vue-router": "^4.5.0",
    "pinia": "^2.3.0",
    "axios": "^1.7.9",
    "element-plus": "^2.9.0",
    "@element-plus/icons-vue": "^2.3.1",
    "echarts": "^5.6.0"
  },
  "devDependencies": {
    "vite": "^6.0.5",
    "typescript": "^5.7.2",
    "vue-tsc": "^2.2.0",
    "@vitejs/plugin-vue": "^5.2.1"
  },
  "scripts": {
    "dev": "vite",
    "build": "vue-tsc && vite build",
    "preview": "vite preview"
  }
}
```

---

## 七、共享知识（跨文件约定，工程师必读）

1. **统一响应体**：所有接口返回 `Result{ code:int, message:String, data:T }`；成功 `code=0`，失败用 `ResultCode` 枚举码；前端 Axios 响应拦截器统一解包 `data`，`code!=0` 弹 `message` 错误提示。
2. **异常码约定**：`0` 成功；`1001` 参数错误；`1002` 未认证/Token 失效（401，前端跳登录）；`1003` 无权限（403）；`2001` 用户不存在/密码错误；`2002` 用户已禁用；`2003` KYC 未完成；`3001` 余额不足；`3002` 卡状态异常/已冻结挂失；`3003` 账户不存在；`4001` 贷款状态不允许操作；`4002` 理财产品不在售/低于起购额；`9999` 系统异常。
3. **JWT 约定**：有效期 **2 小时**（`7200000 ms`）；Claim 含 `sub=username`、`userId`(Long)、`role`(CUSTOMER/MANAGER/ADMIN)、`iat`、`exp`；请求头 `Authorization: Bearer <token>`；退出时把 token(jti 或完整串) 写 Redis 黑名单（TTL 与剩余有效期一致）；密钥从配置 `jwt.secret` 读取（≥32 字节）。
4. **金额精度**：全链路 `BigDecimal`，禁止 `double/float`；DB `DECIMAL(18,2)`；`MoneyUtil.scale(BigDecimal)=setScale(2, RoundingMode.HALF_UP)`；入参金额校验 `>0 && scale<=2`；前端仅展示格式化（千分位 + ¥ 前缀），不参与计算。
5. **脱敏规则**：卡号 `6222021234567890001` → `6222********0001`（前 4 后 4，中间 8 星）；身份证 `310101199001011234` → `310101********1234`；手机号 `13800138000` → `138****8000`。仅展示层脱敏，DB 存完整值。
6. **事务边界**：`@Transactional(rollbackFor = Exception.class)` 只标在涉及资金变动/多表写入的 Service 方法（存取款、转账、放款、理财购买/赎回）；查询方法不加事务；事务内禁止远程调用与吞异常（异常必须抛出才能回滚）。
7. **状态机**：账户 `ACTIVE/FROZEN`；卡 `ACTIVE/FROZEN/LOST/UNBOUND`；贷款 `PENDING→APPROVED/REJECTED→ACTIVE→REPAID`；KYC `UNVERIFIED→VERIFIED`；交易前统一校验账户与卡均为 `ACTIVE`。
8. **时间格式**：接口传输 `yyyy-MM-dd HH:mm:ss`（`LocalDateTime` + `@JsonFormat`）；DB `DATETIME`；前端展示 `YYYY-MM-DD HH:mm`。
9. **命名规范**：Java 类名 UpperCamelCase，方法/变量 lowerCamelCase，常量 UPPER_SNAKE_CASE；DB 表名与字段 lower_snake_case；前端组件 UpperCamelCase（`.vue`），TS 变量 lowerCamelCase；API 路径复数名词 + 小写连字符；Git 提交按 T01~T05 分阶段。
10. **角色权限矩阵**：CUSTOMER=账户/交易/卡/贷款申请/理财；MANAGER=贷款审批/回拨工单/客户查看；ADMIN=用户与角色管理 + 全部；后端 `@PreAuthorize("hasRole('ADMIN')")` 等与前端菜单过滤保持一致。
11. **账务流水规则**：每笔资金变动必写 `transaction_record`；转账两笔共用同一 `tx_no`；`balance_after` 记录变动后余额；流水只追加不修改（Demo 级无冲正）。
12. **演示账号兜底**：`DataSeeder` 启动时确保 id=1/2/3 的三个账号存在且密码为 BCrypt(`123456`)，角色分别为 CUSTOMER/MANAGER/ADMIN，`kyc_status=VERIFIED`；`data.sql` 中的账户/卡/流水 `user_id` 引用固定 id 1。

---

## 八、待明确事项（不阻塞，采用默认假设）

1. **品牌标识**：自拟"汇丰银行 Demo"文字标识，不使用汇丰真实 Logo，规避版权；仅借用红色 `#DB0011` + 深灰配色风格。
2. **跨行转账**：统一模拟值处理，不接真实银联/跨行清算，接口与同行转账共用逻辑、`type` 标记为跨行（P1）。
3. **贷款审批**：单级审批（客户经理一人通过即放款），无风控模型与多级流程；利率取种子固定值，等额本息公式按标准实现。
4. **理财产品**：全部使用 `data.sql` 种子模拟数据，收益率/期限/起购额固定，无外部行情。
5. **对账单**：CSV 导出为 UTF-8 with BOM（避免 Excel 中文乱码），按月筛选（P1）。
6. **并发与锁**：Demo 级用 `SELECT ... FOR UPDATE` 行锁示意，不引入分布式锁/消息队列；生产环境需升级为乐观锁版本号 + 幂等控制。
7. **密码哈希**：种子 SQL 中密码字段为占位，最终以 `DataSeeder` 用 `BCryptPasswordEncoder.encode("123456")` 覆盖为准；如需纯 SQL 初始化，可用 `new BCryptPasswordEncoder().encode("123456")` 生成后手工替换。
8. **P1 取舍**：对账单 CSV、信用卡、跨行转账、还款、赎回、回拨工单、收支趋势图均列为 P1/P2，若时间紧张可仅保留界面入口与提示，不阻塞 P0 闭环验收。

---

## 九、任务依赖图（Mermaid）

```mermaid
graph TD
    T01[T01 项目基础设施<br/>工程骨架/DDL/Compose] --> T02[T02 公共基础设施与数据访问层<br/>Result/JWT/实体/Mapper]
    T02 --> T03[T03 后端业务服务与 Controller<br/>账务一致性核心]
    T01 --> T04[T04 前端页面与交互<br/>路由守卫/HSBC风格/10页]
    T03 --> T05[T05 集成联调与部署验证<br/>一键启动/P0验收]
    T04 --> T05
    style T01 fill:#DB0011,color:#fff
    style T05 fill:#333333,color:#fff
```

> **关键路径**：T01 → T02 → T03 → T05（后端账务主线）；T04 与 T02/T03 可并行开发，T05 汇合验收。
