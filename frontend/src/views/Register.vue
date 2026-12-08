<template>
  <div class="register-page">
    <div class="register-panel">
      <div class="register-brand">
        <span class="brand-mark"></span>
        <span>汇丰银行 Demo</span>
      </div>
      <p class="register-subtitle">开立个人账户</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px" class="register-form">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="至少 6 位" show-password clearable />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码" show-password clearable />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="选填，可稍后 KYC 补充" clearable />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="form.idCard" placeholder="选填，18 位身份证号" clearable />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="选填，11 位手机号" clearable />
        </el-form-item>
        <el-button type="primary" class="register-button" :loading="loading" @click="submit">注册</el-button>
      </el-form>

      <div class="register-footer">
        已有账号？<router-link to="/login">返回登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import * as authApi from '../api/auth';

const router = useRouter();
const formRef = ref<FormInstance>();
const loading = ref(false);

const form = ref({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  idCard: '',
  phone: '',
});

const validateConfirm = (_rule: unknown, value: string, callback: (error?: Error) => void): void => {
  if (value !== form.value.password) {
    callback(new Error('两次输入的密码不一致'));
  } else {
    callback();
  }
};

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' },
  ],
};

async function submit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  loading.value = true;
  try {
    await authApi.register({
      username: form.value.username,
      password: form.value.password,
      realName: form.value.realName || undefined,
      idCard: form.value.idCard || undefined,
      phone: form.value.phone || undefined,
    });
    ElMessage.success('注册成功，请先完成实名认证后再开户');
    await router.push('/login');
  } catch {
    // 统一由响应拦截器提示
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.register-page {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #333333 0%, #4a4a4a 55%, #db0011 180%);
  padding: 24px;
}

.register-panel {
  width: 520px;
  max-width: 100%;
  background: #fff;
  border-radius: 12px;
  padding: 32px 36px;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.25);
  max-height: 92vh;
  overflow-y: auto;
}

.register-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 21px;
  font-weight: 700;
}

.brand-mark {
  width: 16px;
  height: 16px;
  background: var(--hsbc-red);
  transform: rotate(45deg);
}

.register-subtitle {
  margin: 8px 0 24px;
  color: var(--hsbc-gray-2);
  font-size: 13px;
}

.register-button {
  width: 100%;
}

.register-footer {
  margin-top: 20px;
  text-align: center;
  font-size: 13px;
  color: var(--hsbc-gray-1);
}
</style>
