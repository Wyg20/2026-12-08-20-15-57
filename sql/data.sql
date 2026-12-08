-- 汇丰风格银行演示系统 — 种子数据
-- 说明：sys_user.password_hash 为占位值，后端 DataSeeder 启动时统一用 BCrypt("123456") 覆盖 id=1/2/3。
USE hsbc_demo;

-- 角色字典
INSERT INTO sys_role (role_code, role_name, description) VALUES
  ('CUSTOMER', '个人客户', '账户、交易、银行卡、贷款申请与理财'),
  ('MANAGER',  '客户经理', '贷款审批、回拨工单与客户查看'),
  ('ADMIN',    '系统管理员', '用户与角色管理，拥有全部权限')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), description = VALUES(description);

-- 演示账号（密码由 DataSeeder 兜底重置为 BCrypt("123456")）
INSERT INTO sys_user (id, username, password_hash, real_name, id_card, phone, role_code, kyc_status, status) VALUES
  (1, 'demo_customer', '$2a$10$placeholderplaceholderplaceholderplaceholderplaceholderplaceholder', '张小明', '310101199001011234', '13800138000', 'CUSTOMER', 'VERIFIED', 'ACTIVE'),
  (2, 'demo_manager',  '$2a$10$placeholderplaceholderplaceholderplaceholderplaceholderplaceholder', '李经理', '310101198805062345', '13900139000', 'MANAGER',  'VERIFIED', 'ACTIVE'),
  (3, 'demo_admin',    '$2a$10$placeholderplaceholderplaceholderplaceholderplaceholderplaceholder', '王管理员', '310101198203034567', '13700137000', 'ADMIN',    'VERIFIED', 'ACTIVE')
ON DUPLICATE KEY UPDATE username = VALUES(username);

-- 客户演示账户
INSERT INTO account (id, account_no, user_id, account_type, balance, currency, status) VALUES
  (1, '6222021234567890001', 1, 'DEBIT', 50000.00, 'CNY', 'ACTIVE'),
  (2, '6222021234567890002', 1, 'DEBIT', 12880.50, 'CNY', 'ACTIVE')
ON DUPLICATE KEY UPDATE account_no = VALUES(account_no);

-- 客户演示银行卡
INSERT INTO bank_card (id, card_no, account_id, user_id, card_type, status) VALUES
  (1, '6222021234567890001', 1, 1, 'DEBIT', 'ACTIVE'),
  (2, '6222021234567890002', 2, 1, 'DEBIT', 'ACTIVE')
ON DUPLICATE KEY UPDATE card_no = VALUES(card_no);

-- 历史交易流水
INSERT INTO transaction_record (tx_no, account_id, counterparty_account, type, amount, balance_after, direction, remark, create_time) VALUES
  ('TX202611010001', 1, NULL,                 'DEPOSIT',     60000.00, 60000.00, 'CREDIT', '工资入账',        '2026-11-01 09:15:00'),
  ('TX202611050002', 1, '6222021234567890002', 'TRANSFER_OUT', 5000.00, 55000.00, 'DEBIT',  '转至本人储蓄账户', '2026-11-05 14:20:00'),
  ('TX202611050002', 2, '6222021234567890001', 'TRANSFER_IN',  5000.00, 5000.00,  'CREDIT', '来自本人主账户',   '2026-11-05 14:20:00'),
  ('TX202611100003', 1, NULL,                 'WITHDRAW',    5000.00, 50000.00, 'DEBIT',  'ATM 取款',        '2026-11-10 10:05:00'),
  ('TX202611180004', 2, NULL,                 'DEPOSIT',     7880.50, 12880.50, 'CREDIT', '理财到期返款',    '2026-11-18 16:30:00')
ON DUPLICATE KEY UPDATE tx_no = VALUES(tx_no);

-- 待审批贷款申请（供经理演示审批放款）
INSERT INTO loan (id, loan_no, user_id, amount, term_months, purpose, annual_rate, status, create_time) VALUES
  (1, 'LOAN202612080001', 1, 30000.00, 12, '家庭装修', 6.0000, 'PENDING', '2026-12-08 10:00:00')
ON DUPLICATE KEY UPDATE loan_no = VALUES(loan_no);

-- 理财产品
INSERT INTO wealth_product (id, product_code, name, annual_rate, term_days, min_amount, risk_level, status) VALUES
  (1, 'WM001', '稳健增利 30 天', 2.8000, 30,  1000.00, 'R2', 'ON_SALE'),
  (2, 'WM002', '安心理财 90 天', 3.5000, 90,  5000.00, 'R2', 'ON_SALE'),
  (3, 'WM003', '精选成长 180 天', 4.2000, 180, 10000.00, 'R3', 'ON_SALE'),
  (4, 'WM004', '活期现金宝',     1.8000, 1,   100.00,  'R1', 'ON_SALE')
ON DUPLICATE KEY UPDATE product_code = VALUES(product_code);

-- 回拨工单
INSERT INTO callback_ticket (id, phone, subject, status, assignee, create_time) VALUES
  (1, '13800138000', '咨询贷款利率与还款方式', 'PENDING',   NULL, '2026-12-07 09:30:00'),
  (2, '13900139000', '信用卡账单问题',         'PROCESSED', 'demo_manager', '2026-12-06 15:45:00')
ON DUPLICATE KEY UPDATE subject = VALUES(subject);
