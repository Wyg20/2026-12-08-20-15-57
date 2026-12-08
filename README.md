# 2026-12-08 工作日志

## 银行系统 Demo（汇丰风格）— 全栈交付完成
- 需求：Spring Boot 3.5 + MyBatis + MySQL + Redis + JWT 后端；Vue 3 + TS + Vite 6 前端；参照汇丰银行；可运行 Demo；Docker Compose 一键启动。功能含账户与交易、银行卡、贷款理财、用户权限 + 电话银行轻量。
- 走标准 SOP 团队流程（software-bank）：产品经理 PRD → 架构师设计+任务分解 → 工程师两批编码 → QA 测试；已全量交付并清理团队。
- 项目根目录：C:/Users/wyg/WorkBuddy/2026-12-08-20-15-57
- 关键文档：docs/prd.md、docs/architecture.md、docs/test-report.md；启动说明 README.md。
- 规模：后端 79 Java + 3 Mapper XML；前端 11 页面 + 5 组件 + 9 API 模块；10 张表（架构文档写 12 但实际清单 10，按 10 实现）；6 个测试类 33 用例。
- 验证：mvn package / npm run build / typecheck 均通过；QA 33/33 通过，智能路由 NoOne，无源码缺陷。
- 环境限制（验收缺口）：本机无 Docker/Compose，本地 MySQL 凭据非本 Demo，未做容器端到端与真实落库验证；建议有 Docker 环境补做 `docker compose up -d --build` 全流程验收。
- 演示账号：demo_customer/demo_manager/demo_admin，密码均 123456。
- 约定：金额 BigDecimal + DECIMAL(18,2)；@Transactional + FOR UPDATE + 成对流水(tx_no) 保证账务一致；HSBC 红 #DB0011 + 深灰；入账红/支出绿（中国习惯）；annual_rate 按百分数语义（6.0000=6%）。

## 本机非 Docker 启动（已实测跑通，替代 Docker 方案）
- 环境事实：用户机为 Windows 10 家庭版 1909(build 18363)，Docker Desktop 4.x 不兼容装不上；但本机已有 JDK21/Maven3.10/Node22、MySQL8.4 服务(3306)、Redis(6379，D:/devtools/redis)。
- MySQL 账号：用户名 Andy（非 root），有全库权限；密码由用户提供（不落盘，仅环境变量传入）。avoid 写入配置文件。
- 启动步骤（下次照做）：
  1) 导入数据：`mysql.exe -u Andy -p<密码> -h 127.0.0.1 --default-character-set=utf8mb4 < sql/schema.sql`，再 `< sql/data.sql`（mysql.exe 在 C:/Program Files/MySQL/MySQL Server 8.4/bin/）。
  2) 后端：`cd backend && SPRING_DATASOURCE_USERNAME=Andy SPRING_DATASOURCE_PASSWORD=<密码> java -jar target/hsbc-bank-demo-1.0.0.jar`（application.yml 已用 ${} 环境变量占位，无需改文件）。
  3) 前端：`cd frontend && npm run dev`（Vite 端口 5173，代理 /api → localhost:8081）。
- 实测结论：三角色登录 OK；客户查余额/存款(+1000)/转账(账户1→2 ±2000)账务一致；经理见待审批贷款；客户访问 /admin/users 返回 403；前端 5173 页面 + API 代理均 200。
- 坑：curl 测试存款时多传后端 DTO 没有的 remark 字段会报 code=1001 参数错误（前端传参干净无此问题）；后台起 npm run dev 用 `cmd &` 会被回收，须用工具的 run_in_background。

