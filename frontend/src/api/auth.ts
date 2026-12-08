import { get, post, put } from './request';
import type {
  ChangePasswordRequest,
  KycRequest,
  LoginRequest,
  LoginVO,
  RegisterRequest,
  UserInfoVO,
} from '../types';

export function register(data: RegisterRequest): Promise<number> {
  return post<number>('/auth/register', data);
}

export function login(data: LoginRequest): Promise<LoginVO> {
  return post<LoginVO>('/auth/login', data);
}

export function logout(): Promise<void> {
  return post<void>('/auth/logout');
}

export function getMe(): Promise<UserInfoVO> {
  return get<UserInfoVO>('/auth/me');
}

export function kyc(data: KycRequest): Promise<void> {
  return post<void>('/user/kyc', data);
}

export function changePassword(data: ChangePasswordRequest): Promise<void> {
  return put<void>('/user/password', data);
}
