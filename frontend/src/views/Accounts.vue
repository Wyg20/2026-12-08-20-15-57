<template>
  <div>
    <PageHeader title="账户管理" subtitle="查看我的账户余额与开户状态">
      <template #actions>
        <el-button @click="kycDialogVisible = true">实名认证</el-button>
        <el-button type="primary" @click="handleOpenAccount" :loading="opening">新开账户</el-button>
      </template>
    </PageHeader>

    <div class="grid-3 section-gap">
      <AccountCard
        v-for="account in accounts"
        :key="account.id"
        :account="account"
        clickable
        @detail="goTransactions"
      />
    </div>

    <div class="hsbc-card">
      <h3 class="card-title">账户明细</h3>
      <el-table :data="accounts" border stripe style="width: 100%">
        <el-table-column prop="accountNo" label="账户号" min-width="200" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">{{ row.accountType === 'LOAN' ? '贷款账户' : '借记账户' }}</template>
        </el-table-column>
        <el-table-column label="余额" width="160" align="right">
          <template #default="{ row }">
            <span class="money-amount">{{ formatCurrency(row.balance) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="currency" label="币种" width="80" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }"><StatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="开户时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goTransactions(row.id)">查流水</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无账户" /></template>
      </el-table>
    </div>

    <!-- KYC 弹窗 -->
    <el-dialog v-model="kycDialogVisible" title="实名认证（KYC）" width="460px">
      <el-form ref="kycFormRef" :model="kycForm" :rules="kycRules" label-width="88px">
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="kycForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="kycForm.idCard" placeholder="请输入 18 位身份证号" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="kycForm.phone" placeholder="请输入 11 位手机号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="kycDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="kycLoading" @click="submitKyc">确认认证</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import AccountCard from '../components/AccountCard.vue';
import StatusTag from '../components/StatusTag.vue';
import { useUserStore } from '../store/user';
import * as accountApi from '../api/account';
import * as authApi from '../api/auth';
import { formatCurrency, formatDateTime } from '../utils/format';
import type { AccountVO, KycRequest } from '../types';

const router = useRouter();
const userStore = useUserStore();
const accounts = ref<AccountVO[]>([]);
const opening = ref(false);
const kycDialogVisible = ref(false);
const kycLoading = ref(false);
const kycFormRef = ref<FormInstance>();
const kycForm = ref<KycRequest>({ realName: '', idCard: '', phone: '' });

const kycRules: FormRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: /^\d{17}[\dXx]$/, message: '身份证号格式不正确', trigger: 'blur' },
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
};

async function loadAccounts(): Promise<void> {
  accounts.value = await accountApi.listAccounts();
}

async function handleOpenAccount(): Promise<void> {
  if (userStore.userInfo?.kycStatus !== 'VERIFIED') {
    ElMessage.warning('请先完成实名认证');
    kycDialogVisible.value = true;
    return;
  }
  opening.value = true;
  try {
    await accountApi.openAccount({ cardType: 'DEBIT' });
    ElMessage.success('开户成功，已自动生成借记卡');
    await loadAccounts();
  } catch {
    // 统一提示
  } finally {
    opening.value = false;
  }
}

async function submitKyc(): Promise<void> {
  const valid = await kycFormRef.value?.validate().catch(() => false);
  if (!valid) return;
  kycLoading.value = true;
  try {
    await authApi.kyc(kycForm.value);
    ElMessage.success('实名认证成功');
    kycDialogVisible.value = false;
    await userStore.fetchProfile();
  } catch {
    // 统一提示
  } finally {
    kycLoading.value = false;
  }
}

function goTransactions(id: number): void {
  router.push({ path: '/transactions', query: { accountId: String(id) } });
}

onMounted(() => {
  loadAccounts().catch(() => undefined);
});
</script>
