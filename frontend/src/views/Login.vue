<template>
  <div class="login-page">
    <div class="login-panel">
      <div class="login-brand">
        <span class="brand-mark"></span>
        <span>汇丰银行 Demo</span>
      </div>
      <p class="login-subtitle">个人网上银行演示系统</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" class="login-form" @keyup.enter="submit">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" size="large" clearable />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            size="large"
            show-password
            clearable
          />
        </el-form-item>
        <el-button type="primary" size="large" class="login-button" :loading="loading" @click="submit">
          登录
        </el-button>
      </el-form>

      <div class="demo-accounts">
        <div class="demo-title">演示账号（密码统一 123456）</div>
        <div class="demo-list">
          <el-button v-for="item in demoAccounts" :key="item.username" size="small" plain @click="fill(item.username)">
            {{ item.username }} · {{ item.label }}
          </el-button>
        </div>
      </div>

      <div class="login-footer">
        还没有账号？<router-link to="/register">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { useUserStore } from '../store/user';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();
const formRef = ref<FormInstance>();
const loading = ref(false);

const form = ref({ username: '', password: '' });

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

const demoAccounts = [
  { username: 'demo_customer', label: '个人客户' },
  { username: 'demo_manager', label: '客户经理' },
  { username: 'demo_admin', label: '系统管理员' },
];

function fill(username: string): void {
  form.value.username = username;
  form.value.password = '123456';
}

async function submit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  loading.value = true;
  try {
    await userStore.login(form.value.username, form.value.password);
    ElMessage.success('登录成功');
    const redirect = route.query.redirect;
    const target = typeof redirect === 'string' ? redirect : '/dashboard';
    await router.push(target);
  } catch {
    // 错误信息由 Axios 响应拦截器统一提示
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #333333 0%, #4a4a4a 55%, #db0011 180%);
  padding: 24px;
}

.login-panel {
  width: 420px;
  max-width: 100%;
  background: #fff;
  border-radius: 12px;
  padding: 36px;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.25);
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 22px;
  font-weight: 700;
}

.brand-mark {
  width: 16px;
  height: 16px;
  background: var(--hsbc-red);
  transform: rotate(45deg);
}

.login-subtitle {
  margin: 8px 0 28px;
  color: var(--hsbc-gray-2);
  font-size: 13px;
}

.login-button {
  width: 100%;
}

.demo-accounts {
  margin-top: 24px;
  padding: 16px;
  background: var(--hsbc-gray-4);
  border-radius: 8px;
}

.demo-title {
  font-size: 12px;
  color: var(--hsbc-gray-1);
  margin-bottom: 10px;
}

.demo-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.login-footer {
  margin-top: 24px;
  text-align: center;
  font-size: 13px;
  color: var(--hsbc-gray-1);
}
</style>
