<template>
  <el-container class="layout">
    <el-header class="layout-header">
      <div class="brand-area">
        <span class="brand-mark"></span>
        <span class="brand-name">汇丰银行 Demo</span>
        <span class="brand-sub">个人网上银行演示系统</span>
      </div>
      <div class="header-right">
        <span class="header-date">{{ today }}</span>
        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user-trigger">
            <span class="avatar">{{ displayName.slice(0, 1) }}</span>
            <span class="user-name">{{ displayName }}</span>
            <span class="role-name">{{ roleLabel }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">{{ displayName }}（{{ roleLabel }}）</el-dropdown-item>
              <el-dropdown-item command="password" divided>修改密码</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>

    <el-container class="layout-body">
      <el-aside class="layout-aside" :width="isCollapsed ? '64px' : '210px'">
        <div class="collapse-toggle" @click="isCollapsed = !isCollapsed">
          {{ isCollapsed ? '»' : '«' }}
        </div>
        <el-menu
          :default-active="route.path"
          :collapse="isCollapsed"
          :collapse-transition="false"
          background-color="#2b2b2b"
          text-color="#d8dce1"
          active-text-color="#ffffff"
          router
        >
          <el-menu-item v-for="item in visibleMenus" :key="item.path" :index="item.path">
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useUserStore } from '../store/user';
import * as authApi from '../api/auth';

const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const isCollapsed = ref(false);

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  weekday: 'long',
});

const displayName = computed(() => userStore.displayName);
const roleLabel = computed(() => {
  const labels: Record<string, string> = {
    CUSTOMER: '个人客户',
    MANAGER: '客户经理',
    ADMIN: '系统管理员',
  };
  return labels[userStore.role] || userStore.role || '未知角色';
});

interface MenuItem {
  path: string;
  title: string;
  role?: string;
}

const menus: MenuItem[] = [
  { path: '/dashboard', title: '首页仪表盘' },
  { path: '/accounts', title: '账户管理', role: 'CUSTOMER' },
  { path: '/transactions', title: '交易操作', role: 'CUSTOMER' },
  { path: '/statements', title: '交易流水', role: 'CUSTOMER' },
  { path: '/cards', title: '银行卡', role: 'CUSTOMER' },
  { path: '/loans', title: '贷款中心' },
  { path: '/wealth', title: '理财中心', role: 'CUSTOMER' },
  { path: '/support', title: '电话银行' },
  { path: '/admin', title: '管理后台', role: 'ADMIN' },
];

/** ADMIN 拥有全部菜单；未标注 role 的菜单所有登录角色可见。 */
const visibleMenus = computed(() =>
  menus.filter((item) => !item.role || userStore.role === 'ADMIN' || userStore.role === item.role),
);

async function handleCommand(command: string): Promise<void> {
  if (command === 'logout') {
    await userStore.logout();
    ElMessage.success('已安全退出');
    router.push('/login');
    return;
  }
  if (command === 'profile') {
    router.push('/dashboard');
    return;
  }
  if (command === 'password') {
    try {
      const oldResult = await ElMessageBox.prompt('请输入原密码', '修改密码 · 步骤 1', {
        confirmButtonText: '下一步',
        cancelButtonText: '取消',
        inputType: 'password',
        inputValidator: (value: string) => (value ? true : '请输入原密码'),
      });
      const newResult = await ElMessageBox.prompt('请输入新密码（至少 6 位）', '修改密码 · 步骤 2', {
        confirmButtonText: '确认修改',
        cancelButtonText: '取消',
        inputType: 'password',
        inputValidator: (value: string) => (value && value.length >= 6 ? true : '密码至少 6 位'),
      });
      await authApi.changePassword({ oldPassword: oldResult.value, newPassword: newResult.value });
      ElMessage.success('密码修改成功');
    } catch {
      // 用户取消或校验失败时不提示错误
    }
  }
}
</script>

<style scoped>
.layout {
  height: 100%;
}

.layout-header {
  height: var(--layout-header-height);
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--hsbc-dark);
  color: #fff;
  padding: 0 24px;
}

.brand-area {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-mark {
  display: inline-block;
  width: 14px;
  height: 14px;
  background: var(--hsbc-red);
  transform: rotate(45deg);
}

.brand-name {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 1px;
}

.brand-sub {
  font-size: 12px;
  opacity: 0.7;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.header-date {
  font-size: 12px;
  opacity: 0.75;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--hsbc-red);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
}

.user-name {
  font-size: 13px;
}

.role-name {
  font-size: 11px;
  padding: 2px 6px;
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 10px;
}

.layout-body {
  height: calc(100% - var(--layout-header-height));
}

.layout-aside {
  background: #2b2b2b;
  position: relative;
  overflow: hidden;
}

.collapse-toggle {
  height: 32px;
  line-height: 32px;
  text-align: center;
  color: #9aa0a6;
  cursor: pointer;
  user-select: none;
  border-bottom: 1px solid #3a3a3a;
}

.layout-aside :deep(.el-menu) {
  border-right: none;
}

.layout-main {
  background: var(--hsbc-gray-4);
  padding: 24px;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .brand-sub,
  .header-date {
    display: none;
  }

  .layout-main {
    padding: 16px;
  }
}
</style>
