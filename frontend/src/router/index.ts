import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router';
import { ElMessage } from 'element-plus';
import MainLayout from '../layout/MainLayout.vue';
import { useUserStore } from '../store/user';
import { hasToken } from '../utils/auth';

declare module 'vue-router' {
  interface RouteMeta {
    title?: string;
    public?: boolean;
    role?: 'CUSTOMER' | 'MANAGER' | 'ADMIN';
  }
}

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/dashboard' },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue'),
    meta: { title: '注册', public: true },
  },
  {
    path: '/',
    component: MainLayout,
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '首页仪表盘' },
      },
      {
        path: 'accounts',
        name: 'Accounts',
        component: () => import('../views/Accounts.vue'),
        meta: { title: '账户管理', role: 'CUSTOMER' },
      },
      {
        path: 'transactions',
        name: 'Transactions',
        component: () => import('../views/Transactions.vue'),
        meta: { title: '交易操作', role: 'CUSTOMER' },
      },
      {
        path: 'statements',
        name: 'Statements',
        component: () => import('../views/Statements.vue'),
        meta: { title: '交易流水', role: 'CUSTOMER' },
      },
      {
        path: 'cards',
        name: 'Cards',
        component: () => import('../views/Cards.vue'),
        meta: { title: '银行卡', role: 'CUSTOMER' },
      },
      {
        path: 'loans',
        name: 'Loans',
        component: () => import('../views/Loans.vue'),
        meta: { title: '贷款中心' },
      },
      {
        path: 'wealth',
        name: 'Wealth',
        component: () => import('../views/Wealth.vue'),
        meta: { title: '理财中心', role: 'CUSTOMER' },
      },
      {
        path: 'support',
        name: 'Support',
        component: () => import('../views/Support.vue'),
        meta: { title: '电话银行' },
      },
      {
        path: 'admin',
        name: 'Admin',
        component: () => import('../views/Admin.vue'),
        meta: { title: '管理后台', role: 'ADMIN' },
      },
    ],
  },
];

const router = createRouter({
  history: createWebHashHistory(),
  routes,
});

/** 全局前置守卫：未登录跳登录页，角色不符跳首页，首次进入恢复用户信息。 */
router.beforeEach(async (to) => {
  if (to.meta.public) {
    return true;
  }
  if (!hasToken()) {
    return { path: '/login', query: { redirect: to.fullPath } };
  }

  const userStore = useUserStore();
  if (!userStore.userInfo) {
    await userStore.fetchProfile();
    if (!userStore.userInfo) {
      return { path: '/login' };
    }
  }

  const requiredRole = to.meta.role;
  if (requiredRole && userStore.role !== 'ADMIN' && userStore.role !== requiredRole) {
    ElMessage.error('无权限访问该页面');
    return { path: '/dashboard' };
  }
  return true;
});

export default router;
