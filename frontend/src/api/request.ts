import axios, { type AxiosResponse, type InternalAxiosRequestConfig } from 'axios';
import { ElMessage } from 'element-plus';
import { getToken, removeToken } from '../utils/auth';
import type { Result } from '../types';

/** Axios 实例：统一前缀 /api，请求拦截注入 Token，响应拦截解包 Result。 */
export const http = axios.create({
  baseURL: '/api',
  timeout: 20000,
});

http.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = getToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error: unknown) => Promise.reject(error),
);

http.interceptors.response.use(
  (response: AxiosResponse) => {
    // CSV 导出等二进制响应直接返回，不参与 Result 解包
    if (response.config.responseType === 'blob') {
      return response.data;
    }
    const body = response.data as Result<unknown>;
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) {
        return body.data;
      }
      if (body.code === 1002) {
        removeToken();
        ElMessage.error('登录已失效，请重新登录');
        if (window.location.hash !== '#/login') {
          window.location.hash = '#/login';
        }
      } else {
        ElMessage.error(body.message || '请求失败');
      }
      return Promise.reject(new Error(body.message || '请求失败'));
    }
    return response.data;
  },
  (error: { response?: { data?: Result<unknown> }; message?: string }) => {
    const serverMessage = error.response?.data?.message;
    ElMessage.error(serverMessage || error.message || '网络异常，请稍后重试');
    return Promise.reject(error);
  },
);

/** GET 请求，返回解包后的 data。 */
export function get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  return http.get(url, { params }) as unknown as Promise<T>;
}

/** POST 请求，返回解包后的 data。 */
export function post<T>(url: string, data?: unknown): Promise<T> {
  return http.post(url, data) as unknown as Promise<T>;
}

/** PUT 请求，返回解包后的 data。 */
export function put<T>(url: string, data?: unknown): Promise<T> {
  return http.put(url, data) as unknown as Promise<T>;
}

/** DELETE 请求，返回解包后的 data。 */
export function del<T>(url: string): Promise<T> {
  return http.delete(url) as unknown as Promise<T>;
}

/** 二进制下载（CSV 对账单）。 */
export function download(url: string, params?: Record<string, unknown>): Promise<Blob> {
  return http.get(url, { params, responseType: 'blob' }) as unknown as Promise<Blob>;
}
