/** 统一响应体，成功 code = 0。 */
export interface Result<T> {
  code: number;
  message: string;
  data: T;
}

/** 分页返回体。 */
export interface PageResult<T> {
  list: T[];
  total: number;
  page: number;
  size: number;
}

export interface UserInfoVO {
  id: number;
  username: string;
  realName: string | null;
  idCard: string | null;
  phone: string | null;
  roleCode: string;
  kycStatus: string;
  status: string;
  createTime: string | null;
}

export interface LoginVO {
  token: string;
  userInfo: UserInfoVO;
  role: string;
}

export interface SysRole {
  roleCode: string;
  roleName: string;
  description: string | null;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  password: string;
  phone?: string;
  realName?: string;
  idCard?: string;
}

export interface KycRequest {
  realName: string;
  idCard: string;
  phone: string;
}

export interface ChangePasswordRequest {
  oldPassword: string;
  newPassword: string;
}

export interface AccountVO {
  id: number;
  accountNo: string;
  userId: number;
  accountType: string;
  balance: number;
  currency: string;
  status: string;
  createTime: string | null;
}

export interface OpenAccountRequest {
  cardType?: string;
}

export interface DepositRequest {
  accountId: number;
  amount: number;
}

export interface WithdrawRequest {
  accountId: number;
  amount: number;
}

export interface TransferRequest {
  fromAccountId: number;
  toAccountNo: string;
  amount: number;
  remark?: string;
}

export interface TransactionVO {
  id: number;
  txNo: string;
  accountId: number;
  counterpartyAccount: string | null;
  type: string;
  amount: number;
  balanceAfter: number;
  direction: string;
  remark: string | null;
  createTime: string | null;
}

export interface CardVO {
  id: number;
  cardNo: string;
  accountId: number;
  accountNo: string | null;
  cardType: string;
  status: string;
  bindTime: string | null;
}

export interface BindCardRequest {
  accountId?: number;
  cardType?: string;
  cardNo?: string;
}

export interface LoanVO {
  id: number;
  loanNo: string;
  userId: number;
  loanAccountId: number | null;
  amount: number;
  termMonths: number;
  purpose: string | null;
  annualRate: number;
  status: string;
  approveBy: string | null;
  approveTime: string | null;
  createTime: string | null;
}

export interface RepaymentScheduleVO {
  id: number;
  loanId: number;
  termIndex: number;
  principal: number;
  interest: number;
  totalPayment: number;
  remainingPrincipal: number;
  dueDate: string;
  status: string;
}

export interface LoanApplyRequest {
  amount: number;
  termMonths: number;
  purpose?: string;
}

export interface WealthVO {
  id: number;
  productCode: string;
  name: string;
  annualRate: number;
  termDays: number;
  minAmount: number;
  riskLevel: string;
  status: string;
}

export interface WealthHoldingVO {
  id: number;
  productId: number;
  productName: string | null;
  amount: number;
  purchaseTime: string | null;
  status: string;
}

export interface PurchaseRequest {
  productId: number;
  amount: number;
}

export interface CallbackTicketVO {
  id: number;
  phone: string;
  subject: string;
  status: string;
  assignee: string | null;
  createTime: string | null;
}

export interface CallbackRequest {
  phone: string;
  subject: string;
}

export interface HotlineInfo {
  hotline: string;
  serviceTime: string;
  loanConsult: string;
  complaint: string;
  remark: string;
}

/** 交易类型中文映射。 */
export const TRANSACTION_TYPE_LABELS: Record<string, string> = {
  DEPOSIT: '存款',
  WITHDRAW: '取款',
  TRANSFER_IN: '转入',
  TRANSFER_OUT: '转出',
  LOAN_DISBURSE: '贷款放款',
  LOAN_REPAY: '贷款还款',
  WEALTH_PURCHASE: '理财购买',
  WEALTH_REDEEM: '理财赎回',
};

/** 状态中文映射。 */
export const STATUS_LABELS: Record<string, string> = {
  ACTIVE: '正常',
  FROZEN: '已冻结',
  LOST: '已挂失',
  UNBOUND: '已解绑',
  DISABLED: '已禁用',
  VERIFIED: '已认证',
  UNVERIFIED: '未认证',
  PENDING: '待处理',
  APPROVED: '已批准',
  REJECTED: '已拒绝',
  REPAID: '已结清',
  ON_SALE: '在售',
  OFF_SALE: '已下架',
  HOLDING: '持有中',
  REDEEMED: '已赎回',
  PROCESSED: '已处理',
  PAID: '已还款',
};
