import { get, post } from './request';
import type { CallbackRequest, CallbackTicketVO, HotlineInfo } from '../types';

export function hotline(): Promise<HotlineInfo> {
  return get<HotlineInfo>('/support/hotline');
}

export function requestCallback(data: CallbackRequest): Promise<void> {
  return post<void>('/support/callback', data);
}

export function callbackTickets(): Promise<CallbackTicketVO[]> {
  return get<CallbackTicketVO[]>('/support/callbacks');
}
