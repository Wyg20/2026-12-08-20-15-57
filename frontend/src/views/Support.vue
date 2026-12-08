<template>
  <div>
    <PageHeader title="电话银行" subtitle="客服热线、常见问题与预约回拨" />

    <div class="grid-2 section-gap">
      <div class="hsbc-card hotline-card">
        <h3 class="card-title">客服热线</h3>
        <div v-if="hotlineInfo" class="hotline-number">{{ hotlineInfo.hotline }}</div>
        <div class="hotline-row"><span>服务时间</span><span>{{ hotlineInfo?.serviceTime || '-' }}</span></div>
        <div class="hotline-row"><span>贷款咨询</span><span>{{ hotlineInfo?.loanConsult || '-' }}</span></div>
        <div class="hotline-row"><span>投诉建议</span><span>{{ hotlineInfo?.complaint || '-' }}</span></div>
        <el-alert
          class="hotline-alert"
          :title="hotlineInfo?.remark || '演示号码，请勿真实拨打'"
          type="warning"
          :closable="false"
        />
      </div>

      <div class="hsbc-card">
        <h3 class="card-title">常见问题</h3>
        <el-collapse>
          <el-collapse-item title="如何开通网上银行？" name="1">
            注册账号后完成实名认证（KYC），即可在账户管理中开户并办理业务。
          </el-collapse-item>
          <el-collapse-item title="为什么交易被拒绝？" name="2">
            请检查账户是否冻结、银行卡是否冻结或挂失，以及余额是否充足。
          </el-collapse-item>
          <el-collapse-item title="贷款多久可以审批？" name="3">
            演示环境中客户经理审批通过后即时放款，并自动生成等额本息还款计划。
          </el-collapse-item>
          <el-collapse-item title="理财产品何时起息？" name="4">
            演示环境中购买成功后即生成持仓，赎回时资金实时返回借记账户。
          </el-collapse-item>
        </el-collapse>
      </div>
    </div>

    <div class="grid-2 section-gap">
      <div class="hsbc-card">
        <h3 class="card-title">预约回拨</h3>
        <el-form ref="callbackFormRef" :model="callbackForm" :rules="callbackRules" label-width="88px">
          <el-form-item label="回拨号码" prop="phone">
            <el-input v-model="callbackForm.phone" placeholder="请输入手机号" clearable />
          </el-form-item>
          <el-form-item label="咨询主题" prop="subject">
            <el-input v-model="callbackForm.subject" placeholder="请简要描述咨询内容" clearable />
          </el-form-item>
          <el-button type="primary" :loading="submitting" @click="submitCallback">提交预约</el-button>
        </el-form>
      </div>

      <div v-if="isManagerView" class="hsbc-card">
        <div class="section-header">
          <h3 class="card-title">回拨工单</h3>
          <el-button link @click="loadTickets">刷新</el-button>
        </div>
        <el-table :data="tickets" border stripe style="width: 100%" height="300">
          <el-table-column prop="id" label="工单号" width="80" />
          <el-table-column prop="phone" label="手机号" width="130">
            <template #default="{ row }">{{ maskPhone(row.phone) }}</template>
          </el-table-column>
          <el-table-column prop="subject" label="咨询主题" min-width="150" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><StatusTag :status="row.status" /></template>
          </el-table-column>
          <el-table-column prop="assignee" label="处理人" width="120">
            <template #default="{ row }">{{ row.assignee || '-' }}</template>
          </el-table-column>
        </el-table>
      </div>
      <div v-else class="hsbc-card">
        <h3 class="card-title">服务提示</h3>
        <p class="service-tip">如需人工协助，请提交预约回拨，客户经理会在工作时间与您联系。</p>
        <p class="service-tip">紧急业务请直接拨打页面左侧客服热线。</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import StatusTag from '../components/StatusTag.vue';
import { useUserStore } from '../store/user';
import * as supportApi from '../api/support';
import { maskPhone } from '../utils/format';
import type { CallbackRequest, CallbackTicketVO, HotlineInfo } from '../types';

const userStore = useUserStore();
const isManagerView = computed(() => userStore.role === 'MANAGER' || userStore.role === 'ADMIN');
const hotlineInfo = ref<HotlineInfo | null>(null);
const tickets = ref<CallbackTicketVO[]>([]);
const submitting = ref(false);
const callbackFormRef = ref<FormInstance>();
const callbackForm = ref<CallbackRequest>({ phone: '', subject: '' });

const callbackRules: FormRules = {
  phone: [
    { required: true, message: '请输入回拨号码', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
  subject: [{ required: true, message: '请输入咨询主题', trigger: 'blur' }],
};

async function loadData(): Promise<void> {
  hotlineInfo.value = await supportApi.hotline();
  if (isManagerView.value) {
    await loadTickets();
  }
}

async function loadTickets(): Promise<void> {
  tickets.value = await supportApi.callbackTickets();
}

async function submitCallback(): Promise<void> {
  const valid = await callbackFormRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitting.value = true;
  try {
    await supportApi.requestCallback(callbackForm.value);
    ElMessage.success('预约成功，客户经理将尽快与您联系');
    callbackForm.value = { phone: '', subject: '' };
    callbackFormRef.value?.resetFields();
    if (isManagerView.value) await loadTickets();
  } catch {
    // 统一提示
  } finally {
    submitting.value = false;
  }
}

onMounted(() => {
  loadData().catch(() => undefined);
});
</script>

<style scoped>
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.hotline-card {
  border-top: 3px solid var(--hsbc-red);
}

.hotline-number {
  font-size: 30px;
  font-weight: 700;
  color: var(--hsbc-red);
  margin-bottom: 16px;
  letter-spacing: 1px;
}

.hotline-row {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--hsbc-gray-1);
  padding: 6px 0;
  border-bottom: 1px dashed var(--hsbc-gray-3);
}

.hotline-alert {
  margin-top: 16px;
}

.service-tip {
  font-size: 13px;
  line-height: 2;
  color: var(--hsbc-gray-1);
  margin: 0 0 8px;
}
</style>
