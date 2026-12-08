import { get, post } from './request';
import type { LoanApplyRequest, LoanVO, RepaymentScheduleVO } from '../types';

export function applyLoan(data: LoanApplyRequest): Promise<LoanVO> {
  return post<LoanVO>('/loans/apply', data);
}

export function myLoans(): Promise<LoanVO[]> {
  return get<LoanVO[]>('/loans/my');
}

export function loanSchedule(id: number): Promise<RepaymentScheduleVO[]> {
  return get<RepaymentScheduleVO[]>(`/loans/${id}/schedule`);
}

export function pendingLoans(): Promise<LoanVO[]> {
  return get<LoanVO[]>('/loans/pending');
}

export function approveLoan(id: number, remark?: string): Promise<void> {
  return post<void>(`/loans/${id}/approve`, { remark: remark || '' });
}

export function rejectLoan(id: number, remark?: string): Promise<void> {
  return post<void>(`/loans/${id}/reject`, { remark: remark || '' });
}

/** 主动还款：后端以 @RequestParam 接收 amount。 */
export function repayLoan(id: number, amount: number): Promise<void> {
  return post<void>(`/loans/${id}/repay?amount=${encodeURIComponent(String(amount))}`);
}
