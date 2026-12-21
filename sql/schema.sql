-- 汇丰风格银行演示系统 — 建库建表脚本
-- 字符集统一 utf8mb4，引擎 InnoDB，金额 DECIMAL(18,2)
CREATE DATABAS  E IF NOT EXISTS hsbc_demo
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
USE hsbc_demo;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(64)  NOT NULL COMMENT '登录名',
  password_hash VARCHAR(255) NOT NULL COMMENT 'BCrypt 密码哈希',
  real_name     VARCHAR(64)  DEFAULT NULL COMMENT '真实姓名',
  id_card       VARCHAR(32)  DEFAULT NULL COMMENT '身份证号',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  role_code     VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER' COMMENT 'CUSTOMER/MANAGER/ADMIN',
  kyc_status    VARCHAR(20)  NOT NULL DEFAULT 'UNVERIFIED' COMMENT 'UNVERIFIED/VERIFIED',
  status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户主表';

-- 2. 角色字典表
CREATE TABLE IF NOT EXISTS sys_role (
  role_code   VARCHAR(20)  NOT NULL COMMENT '角色编码',
  role_name   VARCHAR(64)  NOT NULL COMMENT '角色名称',
  description VARCHAR(255) DEFAULT NULL COMMENT '角色描述',
  PRIMARY KEY (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色字典';

-- 3. 账户表
CREATE TABLE IF NOT EXISTS account (
  id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  account_no  VARCHAR(32)   NOT NULL COMMENT '账户号',
  user_id     BIGINT        NOT NULL COMMENT '所属用户ID',
  account_type VARCHAR(20)  NOT NULL DEFAULT 'DEBIT' COMMENT 'DEBIT/LOAN',
  balance     DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '余额',
  currency    VARCHAR(10)   NOT NULL DEFAULT 'CNY' COMMENT '币种',
  status      VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/FROZEN',
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开户时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_no (account_no),
  KEY idx_account_user (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账户表';

-- 4. 银行卡表
CREATE TABLE IF NOT EXISTS bank_card (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  card_no    VARCHAR(32) NOT NULL COMMENT '完整卡号（展示层脱敏）',
  account_id BIGINT      NOT NULL COMMENT '关联账户ID',
  user_id    BIGINT      NOT NULL COMMENT '所属用户ID',
  card_type  VARCHAR(20) NOT NULL DEFAULT 'DEBIT' COMMENT 'DEBIT/CREDIT',
  status     VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/FROZEN/LOST/UNBOUND',
  bind_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_bank_card_no (card_no),
  KEY idx_card_account (account_id),
  KEY idx_card_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='银行卡表';

-- 5. 交易流水表
CREATE TABLE IF NOT EXISTS transaction_record (
  id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  tx_no              VARCHAR(64)   NOT NULL COMMENT '业务流水号，同笔转账共用',
  account_id         BIGINT        NOT NULL COMMENT '账户ID',
  counterparty_account VARCHAR(64) DEFAULT NULL COMMENT '对方账户号',
  type               VARCHAR(32)   NOT NULL COMMENT 'DEPOSIT/WITHDRAW/TRANSFER_IN/TRANSFER_OUT/LOAN_DISBURSE/LOAN_REPAY/WEALTH_PURCHASE/WEALTH_REDEEM',
  amount             DECIMAL(18,2) NOT NULL COMMENT '发生额',
  balance_after      DECIMAL(18,2) NOT NULL COMMENT '变动后余额',
  direction          VARCHAR(10)   NOT NULL COMMENT 'CREDIT/DEBIT',
  remark             VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  create_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '交易时间',
  PRIMARY KEY (id),
  KEY idx_tx_account_time_type (account_id, create_time, type),
  KEY idx_tx_no (tx_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='交易流水表';

-- 6. 贷款表
CREATE TABLE IF NOT EXISTS loan (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  loan_no        VARCHAR(64)   NOT NULL COMMENT '贷款编号',
  user_id        BIGINT        NOT NULL COMMENT '申请人ID',
  loan_account_id BIGINT       DEFAULT NULL COMMENT '放款生成的贷款账户ID',
  amount         DECIMAL(18,2) NOT NULL COMMENT '贷款金额',
  term_months    INT           NOT NULL COMMENT '期数（月）',
  purpose        VARCHAR(255)  DEFAULT NULL COMMENT '贷款用途',
  annual_rate    DECIMAL(10,4) NOT NULL DEFAULT 6.0000 COMMENT '年利率（百分数，如6.00表示6%）',
  status         VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/ACTIVE/REPAID',
  approve_by     VARCHAR(64)   DEFAULT NULL COMMENT '审批人用户名',
  approve_time   DATETIME      DEFAULT NULL COMMENT '审批时间',
  create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_loan_no (loan_no),
  KEY idx_loan_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='贷款申请表';

-- 7. 还款计划表
CREATE TABLE IF NOT EXISTS repayment_schedule (
  id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  loan_id           BIGINT        NOT NULL COMMENT '贷款ID',
  term_index        INT           NOT NULL COMMENT '期次',
  principal         DECIMAL(18,2) NOT NULL COMMENT '本期本金',
  interest          DECIMAL(18,2) NOT NULL COMMENT '本期利息',
  total_payment     DECIMAL(18,2) NOT NULL COMMENT '本期应还合计',
  remaining_principal DECIMAL(18,2) NOT NULL COMMENT '本期后剩余本金',
  due_date          DATE          NOT NULL COMMENT '应还日期',
  status            VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PAID',
  PRIMARY KEY (id),
  KEY idx_repay_loan (loan_id, term_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='等额本息还款计划';

-- 8. 理财产品表
CREATE TABLE IF NOT EXISTS wealth_product (
  id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  product_code VARCHAR(64)   NOT NULL COMMENT '产品编码',
  name         VARCHAR(128)  NOT NULL COMMENT '产品名称',
  annual_rate  DECIMAL(10,4) NOT NULL COMMENT '年化收益率（百分数，如2.80表示2.8%）',
  term_days    INT           NOT NULL COMMENT '期限（天）',
  min_amount   DECIMAL(18,2) NOT NULL COMMENT '起购金额',
  risk_level   VARCHAR(20)   NOT NULL DEFAULT 'R2' COMMENT 'R1/R2/R3/R4/R5',
  status       VARCHAR(20)   NOT NULL DEFAULT 'ON_SALE' COMMENT 'ON_SALE/OFF_SALE',
  create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_wealth_product_code (product_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='理财产品表';

-- 9. 理财持仓表
CREATE TABLE IF NOT EXISTS wealth_holding (
  id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id      BIGINT        NOT NULL COMMENT '用户ID',
  product_id   BIGINT        NOT NULL COMMENT '产品ID',
  amount       DECIMAL(18,2) NOT NULL COMMENT '持有金额',
  purchase_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '购买时间',
  status       VARCHAR(20)   NOT NULL DEFAULT 'HOLDING' COMMENT 'HOLDING/REDEEMED',
  PRIMARY KEY (id),
  KEY idx_holding_user (user_id, status),
  KEY idx_holding_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='理财持仓表';

-- 10. 回拨工单表
CREATE TABLE IF NOT EXISTS callback_ticket (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  phone       VARCHAR(20) NOT NULL COMMENT '回拨手机号',
  subject     VARCHAR(128) NOT NULL COMMENT '咨询主题',
  status      VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSED',
  assignee    VARCHAR(64) DEFAULT NULL COMMENT '处理人',
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_callback_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='电话银行回拨工单';
