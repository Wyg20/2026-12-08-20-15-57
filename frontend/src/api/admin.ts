import { get, put } from './request';
import type { PageResult, SysRole, UserInfoVO } from '../types';

export function listUsers(page: number, size: number): Promise<PageResult<UserInfoVO>> {
  return get<PageResult<UserInfoVO>>('/admin/users', { page, size });
}

/** 后端状态参数通过 @RequestParam 传入。 */
export function updateUserStatus(id: number, status: string): Promise<void> {
  return put<void>(`/admin/users/${id}/status?status=${encodeURIComponent(status)}`);
}

export function listRoles(): Promise<SysRole[]> {
  return get<SysRole[]>('/roles');
}
