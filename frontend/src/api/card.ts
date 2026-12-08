import { get, post, put } from './request';
import type { BindCardRequest, CardVO, TransactionVO } from '../types';

export function listCards(): Promise<CardVO[]> {
  return get<CardVO[]>('/cards');
}

export function bindCard(data: BindCardRequest): Promise<CardVO> {
  return post<CardVO>('/cards/bind', data);
}

export function freezeCard(id: number): Promise<void> {
  return put<void>(`/cards/${id}/freeze`);
}

export function lostCard(id: number): Promise<void> {
  return put<void>(`/cards/${id}/lost`);
}

export function applyCreditCard(data: BindCardRequest): Promise<CardVO> {
  return post<CardVO>('/cards/credit', data);
}

export function cardBill(id: number): Promise<TransactionVO[]> {
  return get<TransactionVO[]>(`/cards/${id}/bill`);
}
