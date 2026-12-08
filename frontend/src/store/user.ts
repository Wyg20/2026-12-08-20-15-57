import { defineStore } from 'pinia';
import * as authApi from '../api/auth';
import { getToken, parseTokenRole, removeToken, setToken } from '../utils/auth';
import type { LoginVO, UserInfoVO } from '../types';

/** 用户与角色状态：Token 持久化在 localStorage，用户信息通过 /auth/me 恢复。 */
export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    userInfo: null as UserInfoVO | null,
    role: parseTokenRole(getToken()),
  }),

  getters: {
    isLoggedIn: (state) => state.token.length > 0,
    displayName: (state) => state.userInfo?.realName || state.userInfo?.username || '用户',
    isAdmin: (state) => state.role === 'ADMIN',
    isManager: (state) => state.role === 'MANAGER',
    isCustomer: (state) => state.role === 'CUSTOMER',
  },

  actions: {
    /** 登录成功后写入 Token、角色与用户信息。 */
    applyLogin(data: LoginVO): void {
      setToken(data.token);
      this.token = data.token;
      this.userInfo = data.userInfo;
      this.role = data.role || parseTokenRole(data.token);
    },

    /** 调用登录接口。 */
    async login(username: string, password: string): Promise<void> {
      const data = await authApi.login({ username, password });
      this.applyLogin(data);
    },

    /** 恢复当前用户信息；失败时静默清空，由路由守卫跳转登录。 */
    async fetchProfile(): Promise<void> {
      if (!this.token) return;
      try {
        this.userInfo = await authApi.getMe();
        if (!this.role) {
          this.role = this.userInfo.roleCode;
        }
      } catch {
        this.reset();
      }
    },

    /** 退出登录：通知后端拉黑 Token，随后本地清理。 */
    async logout(): Promise<void> {
      try {
        if (this.token) {
          await authApi.logout();
        }
      } catch {
        // 后端退出失败也要清理本地状态
      }
      this.reset();
    },

    /** 清空本地登录态。 */
    reset(): void {
      removeToken();
      this.token = '';
      this.userInfo = null;
      this.role = '';
    },
  },
});
