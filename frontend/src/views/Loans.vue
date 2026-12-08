<template>
  <div>
    <PageHeader
      :title="isManagerView ? '贷款审批' : '贷款中心'"
      :subtitle="isManagerView ? '审核客户贷款申请并执行放款' : '申请贷款、查看还款计划'"
    />

    <!-- 经理/管理员视角 -->
    <template v-if="isManagerView">
      <div class="hsbc-card">
        <div class="section-header">
          <h3 class="card-title">待审批申请</h3>
          <el-button link @click="loadManagerData">刷新</el-button>
        </div>
        <el-table :data="pending" border stripe style="width: 100%" v-loading="loading">
          <el-table-column prop="loanNo" label="贷款编号" min-width="190" />
          <el-table-column prop="userId" label="客户ID" width="90" />
          <el-table-column label="申请金额" width="150" align="right">
            <template #default="{ row }">{{ formatCurrency(row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="termMonths" label="期数" width="80">
            <template #default="{ row }">{{ row.termMonths }} 期</template>
          </el-table-column>
          <el-table-column label="年利率" width="100">
            <template #default="{ row }">{{ formatRate(row.annualRate) }}</template>
          </el-table-column>
          <el-table-column prop="purpose" label="用途" min-width="140">
            <template #default="{ row }">{{ row.purpose || '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><StatusTag :status="row.status" /></template>
          </el-table-column>
          <el-table-column label="申请时间" min-width="170">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="{ row }">
              <el-button type="success" size="small" :loading="processing === row.id" @click="approve(row)">通过</el-button>
              <el-button type="danger" size="small" plain :loading="processing === row.id" @click="reject(row)">拒绝</el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty description="暂无待审批申请" /></template>
        </el-table>
      </div>
    </template>

    <!-- 客户视角 -->
    <template v-else>
      <div class="grid-2 section-gap">
        <div class="hsbc-card">
          <h3 class="card-title">贷款申请</h3>
          <el-form ref="applyFormRef" :model="applyForm" :rules="applyRules" label-width="88px">
            <el-form-item label="贷款金额" prop="amount">
              <el-input-number v-model="applyForm.amount" :min="1000" :precision="2" :step="1000" style="width: 100%" />
            </el-form-item>
            <el-form-item label="贷款期数" prop="termMonths">
              <el-select v-model="applyForm.termMonths" style="width: 100%">
                <el-option v-for="n in [3, 6, 12, 24, 36]" :key="n" :label="`${n} 期（${n} 个月）`" :value="n" />
              </el-select>
            </el-form-item>
            <el-form-item label="贷款用途" prop="purpose">
              <el-input v-model="applyForm.purpose" placeholder="如：家庭装修" clearable />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitApply">提交申请</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="hsbc-card">
          <h3 class="card-title">等额本息说明</h3>
          <p class="explain">月利率 = 年利率 ÷ 12 ÷ 100；月供 = 本金 × 月利率 × (1+月利率)ⁿ ÷ ((1+月利率)ⁿ − 1)。</p>
          <p class="explain">审批通过后自动生成贷款账户、发放资金至借记账户，并生成逐期还款计划。</p>
          <p class="explain">演示贷款年利率为 6.00%，单级审批即可放款。</p>
        </div>
      </div>

      <div class="hsbc-card">
        <div class="section-header">
          <h3 class="card-title">我的贷款</h3>
          <el-button link @click="loadMyData">刷新</el-button>
        </div>
        <el-table :data="myLoans" border stripe style="width: 100%" v-loading="loading">
          <el-table-column prop="loanNo" label="贷款编号" min-width="190" />
          <el-table-column label="金额" width="150" align="right">
            <template #default="{ row }">{{ formatCurrency(row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="termMonths" label="期数" width="80">
            <template #default="{ row }">{{ row.termMonths }} 期</template>
          </el-table-column>
          <el-table-column label="年利率" width="100">
            <template #default="{ row }">{{ formatRate(row.annualRate) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><StatusTag :status="row.status" /></template>
          </el-table-column>
          <el-table-column label="申请时间" min-width="170">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="230" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="showSchedule(row)">还款计划</el-button>
              <el-button
                v-if="row.status === 'ACTIVE'"
                link
                type="success"
                size="small"
                @click="repay(row)"
              >
                还款
              </el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty description="暂无贷款申请" /></template>
        </el-table>
      </div>
    </template>

    <!-- 还款计划弹窗 -->
    <el-dialog v-model="scheduleDialogVisible" title="等额本息还款计划" width="900px">
      <el-table :data="schedules" border stripe style="width: 100%">
        <el-table-column prop="termIndex" label="期次" width="70" />
        <el-table-column label="应还日期" width="130">
          <template #default="{ row }">{{ formatDate(row.dueDate) }}</template>
        </el-table-column>
        <el-table-column label="本金" width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.principal) }}</template>
        </el-table-column>
        <el-table-column label="利息" width="130" align="right">
          <template #default="{ row }">{{ formatMoney(row.interest) }}</template>
        </el-table-column>
        <el-table-column label="本期合计" width="140" align="right">
          <template #default="{ row }">
            <span class="money-amount money-out">{{ formatMoney(row.totalPayment) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="剩余本金" width="150" align="right">
          <template #default="{ row }">{{ formatMoney(row.remainingPrincipal) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :status="row.status" /></template>
        </el-table-column>
        <template #empty><el-empty description="暂无还款计划" /></template>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import StatusTag from '../components/StatusTag.vue';
import { useUserStore } from '../store/user';
import * as loanApi from '../api/loan';
import { formatCurrency, formatDate, formatDateTime, formatMoney, formatRate } from '../utils/format';
import type { LoanApplyRequest, LoanVO, RepaymentScheduleVO } from '../types';

const userStore = useUserStore();
const isManagerView = computed(() => userStore.role === 'MANAGER' || userStore.role === 'ADMIN');
const loading = ref(false);
const submitting = ref(false);
const processing = ref<number | null>(null);
const myLoans = ref<LoanVO[]>([]);
const pending = ref<LoanVO[]>([]);
const schedules = ref<RepaymentScheduleVO[]>([]);
const scheduleDialogVisible = ref(false);
const applyFormRef = ref<FormInstance>();
const applyForm = ref<LoanApplyRequest>({ amount: 30000, termMonths: 12, purpose: '' });

const applyRules: FormRules = {
  amount: [{ required: true, message: '请输入贷款金额', trigger: 'blur' }],
  termMonths: [{ required: true, message: '请选择贷款期数', trigger: 'change' }],
};

async function loadMyData(): Promise<void> {
  loading.value = true;
  try {
    myLoans.value = await loanApi.myLoans();
  } catch {
    // 统一提示
  } finally {
    loading.value = false;
  }
}

async function loadManagerData(): Promise<void> {
  loading.value = true;
  try {
    pending.value = await loanApi.pendingLoans();
  } catch {
    // 统一提示
  } finally {
    loading.value = false;
  }
}

async function submitApply(): Promise<void> {
  const valid = await applyFormRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitting.value = true;
  try {
    await loanApi.applyLoan(applyForm.value);
    ElMessage.success('贷款申请已提交，等待客户经理审批');
    await loadMyData();
  } catch {
    // 统一提示
  } finally {
    submitting.value = false;
  }
}

async function showSchedule(loan: LoanVO): Promise<void> {
  try {
    schedules.value = await loanApi.loanSchedule(loan.id);
    scheduleDialogVisible.value = true;
  } catch {
    // 统一提示
  }
}

async function approve(loan: LoanVO): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认通过贷款 ${loan.loanNo} 并放款 ${formatCurrency(loan.amount)}？`, '审批确认', {
      type: 'warning',
    });
    processing.value = loan.id;
    await loanApi.approveLoan(loan.id);
    ElMessage.success('审批通过，放款成功');
    await loadManagerData();
  } catch {
    // 用户取消或接口失败
  } finally {
    processing.value = null;
  }
}

async function reject(loan: LoanVO): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认拒绝贷款 ${loan.loanNo}？`, '审批确认', { type: 'warning' });
    processing.value = loan.id;
    await loanApi.rejectLoan(loan.id);
    ElMessage.success('已拒绝该申请');
    await loadManagerData();
  } catch {
    // 用户取消或接口失败
  } finally {
    processing.value = null;
  }
}

async function repay(loan: LoanVO): Promise<void> {
  try {
    const { value } = await ElMessageBox.prompt('请输入还款金额', '主动还款', {
      confirmButtonText: '确认还款',
      cancelButtonText: '取消',
      inputPattern: /^\d+(\.\d{1,2})?$/,
      inputErrorMessage: '金额格式不正确',
    });
    await loanApi.repayLoan(loan.id, Number(value));
    ElMessage.success('还款成功');
    await loadMyData();
  } catch {
    // 用户取消
  }
}

onMounted(() => {
  if (isManagerView.value) loadManagerData().catch(() => undefined);
  else loadMyData().catch(() => undefined);
});
</script>

<style scoped>
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.explain {
  font-size: 13px;
  line-height: 1.9;
  color: var(--hsbc-gray-1);
  margin: 0 0 10px;
}
</style>
