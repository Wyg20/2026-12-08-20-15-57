import { get, post } from './request';
import type { PurchaseRequest, WealthHoldingVO, WealthVO } from '../types';

export function wealthProducts(): Promise<WealthVO[]> {
  return get<WealthVO[]>('/wealth/products');
}

export function purchase(data: PurchaseRequest): Promise<void> {
  return post<void>('/wealth/purchase', data);
}

export function wealthHoldings(): Promise<WealthHoldingVO[]> {
  return get<WealthHoldingVO[]>('/wealth/holdings');
}

export function redeem(id: number): Promise<void> {
  return post<void>(`/wealth/${id}/redeem`);
}
