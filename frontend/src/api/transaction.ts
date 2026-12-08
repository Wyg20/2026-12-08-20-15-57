import { download, get } from './request';
import type { PageResult, TransactionVO } from '../types';

export interface TransactionQuery {
  accountId?: number | null;
  startDate?: string;
  endDate?: string;
  type?: string;
  page?: number;
  size?: number;
}

export function queryTransactions(params: TransactionQuery): Promise<PageResult<TransactionVO>> {
  const clean: Record<string, unknown> = {};
  Object.keys(params).forEach((key) => {
    const value = (params as unknown as Record<string, unknown>)[key];
    if (value !== null && value !== undefined && value !== '') {
      clean[key] = value;
    }
  });
  return get<PageResult<TransactionVO>>('/transactions', clean);
}

export function statement(accountId: number, month?: string): Promise<TransactionVO[]> {
  return get<TransactionVO[]>('/transactions/statement', { accountId, month });
}

export function exportStatement(accountId: number, month?: string): Promise<Blob> {
  return download('/transactions/statement/export', { accountId, month });
}
