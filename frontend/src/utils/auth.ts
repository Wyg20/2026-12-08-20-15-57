const TOKEN_KEY = 'hsbc_demo_token';

/** 读取本地 Token，不存在时返回空串。 */
export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || '';
}

/** 保存 Token。 */
export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token);
}

/** 清除 Token。 */
export function removeToken(): void {
  localStorage.removeItem(TOKEN_KEY);
}

/** 是否已登录。 */
export function hasToken(): boolean {
  return getToken().length > 0;
}

/**
 * 从 JWT payload 中解析角色（仅用于路由守卫快速判断，最终权限以后端为准）。
 * 解析失败返回空串。
 */
export function parseTokenRole(token: string): string {
  try {
    const parts = token.split('.');
    if (parts.length < 2) return '';
    let payload = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    while (payload.length % 4 !== 0) {
      payload += '=';
    }
    const decoded = JSON.parse(decodeURIComponent(escape(window.atob(payload)))) as Record<string, unknown>;
    const role = decoded['role'];
    return typeof role === 'string' ? role : '';
  } catch {
    return '';
  }
}
