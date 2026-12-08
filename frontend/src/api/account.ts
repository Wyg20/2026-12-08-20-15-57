import { get, post } from './request';
import type {
  AccountVO,
  DepositRequest,
  OpenAccountRequest,
  TransferRequest,
  WithdrawRequest,
} from '../types';

export function openAccount(data?: OpenAccountRequest): Promise<AccountVO> {
  return post<AccountVO>('/accounts/open', data || { cardType: 'DEBIT' });
}

export function listAccounts(): Promise<AccountVO[]> {
  return get<AccountVO[]>('/accounts');
}

export function getAccount(id: number): Promise<AccountVO> {
  return get<AccountVO>(`/accounts/${id}`);
}

export function deposit(data: DepositRequest): Promise<AccountVO> {
  return post<AccountVO>('/accounts/deposit', data);
}

export function withdraw(data: WithdrawRequest): Promise<AccountVO> {
  return post<AccountVO>('/accounts/withdraw', data);
}

export function transfer(data: TransferRequest): Promise<void> {
  return post<void>('/accounts/transfer', data);
}

export function transferCross(data: TransferRequest): Promise<void> {
  return post<void>('/accounts/transfer-cross', data);
}
