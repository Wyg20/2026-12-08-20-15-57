<template>
  <div>
    <PageHeader title="交易操作" subtitle="存款、取款、转账与流水查询" />

    <div class="grid-2 section-gap">
      <div class="hsbc-card">
        <h3 class="card-title">资金操作</h3>
        <el-tabs v-model="activeTab" @tab-change="onTabChange">
          <el-tab-pane label="存款" name="deposit">
            <el-form :model="depositForm" label-width="80px">
              <el-form-item label="存入账户">
                <el-select v-model="depositForm.accountId" placeholder="请选择账户" style="width: 100%">
                  <el-option v-for="a in debitAccounts" :key="a.id" :label="`${a.accountNo}（${formatMoney(a.balance)}）`" :value="a.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="金额">
                <el-input-number v-model="depositForm.amount" :min="0.01" :precision="2" :step="100" style="width: 100%" />
              </el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitDeposit">确认存款</el-button>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="取款" name="withdraw">
            <el-form :model="withdrawForm" label-width="80px">
              <el-form-item label="取出账户">
                <el-select v-model="withdrawForm.accountId" placeholder="请选择账户" style="width: 100%">
                  <el-option v-for="a in debitAccounts" :key="a.id" :label="`${a.accountNo}（${formatMoney(a.balance)}）`" :value="a.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="金额">
                <el-input-number v-model="withdrawForm.amount" :min="0.01" :precision="2" :step="100" style="width: 100%" />
              </el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitWithdraw">确认取款</el-button>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="转账" name="transfer">
            <el-form :model="transferForm" label-width="88px">
              <el-form-item label="转出账户">
                <el-select v-model="transferForm.fromAccountId" placeholder="请选择账户" style="width: 100%">
                  <el-option v-for="a in debitAccounts" :key="a.id" :label="`${a.accountNo}（${formatMoney(a.balance)}）`" :value="a.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="转入账户号">
                <el-input v-model="transferForm.toAccountNo" placeholder="请输入转入账户号" clearable />
              </el-form-item>
              <el-form-item label="金额">
                <el-input-number v-model="transferForm.amount" :min="0.01" :precision="2" :step="100" style="width: 100%" />
              </el-form-item>
              <el-form-item label="备注">
                <el-input v-model="transferForm.remark" placeholder="选填" clearable />
              </el-form-item>
              <div class="transfer-actions">
                <el-button type="primary" :loading="submitting" @click="submitTransfer(false)">同行转账</el-button>
                <el-button :loading="submitting" @click="submitTransfer(true)">跨行转账（模拟）</el-button>
              </div>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>

      <div class="hsbc-card">
        <h3 class="card-title">账户余额速览</h3>
        <div v-for="a in debitAccounts" :key="a.id" class="balance-row">
          <span>{{ a.accountNo }}</span>
          <span class="money-amount">{{ formatCurrency(a.balance) }}</span>
        </div>
        <el-empty v-if="!debitAccounts.length" description="暂无可用账户" :image-size="60" />
        <el-alert
          class="tip-alert"
          title="账务说明"
          type="info"
          :closable="false"
          description="每笔资金变动均实时记账并生成流水；冻结或挂失的银行卡不可交易。"
        />
      </div>
    </div>

    <div class="hsbc-card">
      <div class="section-header">
        <h3 class="card-title">交易流水</h3>
        <el-button link type="primary" @click="router.push('/statements')">前往对账单 →</el-button>
      </div>
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="账户">
          <el-select v-model="query.accountId" placeholder="全部账户" clearable style="width: 210px">
            <el-option v-for="a in accounts" :key="a.id" :label="a.accountNo" :value="a.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 150px">
            <el-option v-for="(label, value) in TRANSACTION_TYPE_LABELS" :key="value" :label="label" :value="value" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始">
          <el-date-picker v-model="query.startDate" type="datetime" placeholder="开始时间" value-format="YYYY-MM-DD HH:mm:ss" style="width: 200px" />
        </el-form-item>
        <el-form-item label="结束">
          <el-date-picker v-model="query.endDate" type="datetime" placeholder="结束时间" value-format="YYYY-MM-DD HH:mm:ss" style="width: 200px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search(1)">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" border stripe style="width: 100%" v-loading="loading">
        <el-table-column label="方向" width="80">
          <template #default="{ row }">
            <span :class="row.direction === 'CREDIT' ? 'money-in' : 'money-out'">
              {{ row.direction === 'CREDIT' ? '入账' : '支出' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="120">
          <template #default="{ row }">{{ TRANSACTION_TYPE_LABELS[row.type] || row.type }}</template>
        </el-table-column>
        <el-table-column prop="txNo" label="流水号" min-width="190" />
        <el-table-column prop="counterpartyAccount" label="对方账户" min-width="190">
          <template #default="{ row }">{{ row.counterpartyAccount || '-' }}</template>
        </el-table-column>
        <el-table-column label="金额" width="140" align="right">
          <template #default="{ row }">
            <span class="money-amount" :class="row.direction === 'CREDIT' ? 'money-in' : 'money-out'">
              {{ row.direction === 'CREDIT' ? '+' : '-' }}{{ formatMoney(row.amount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="变动后余额" width="150" align="right">
          <template #default="{ row }">{{ formatMoney(row.balanceAfter) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150">
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="交易时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <template #empty><el-empty description="暂无交易记录" /></template>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[5, 10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="search(query.page)"
        @size-change="search(1)"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import * as accountApi from '../api/account';
import * as transactionApi from '../api/transaction';
import { formatCurrency, formatDateTime, formatMoney } from '../utils/format';
import { TRANSACTION_TYPE_LABELS, type AccountVO, type TransactionVO } from '../types';

const route = useRoute();
const router = useRouter();
const accounts = ref<AccountVO[]>([]);
const records = ref<TransactionVO[]>([]);
const total = ref(0);
const loading = ref(false);
const submitting = ref(false);

const activeTab = ref('deposit');
const depositForm = ref({ accountId: undefined as number | undefined, amount: 100 });
const withdrawForm = ref({ accountId: undefined as number | undefined, amount: 100 });
const transferForm = ref({
  fromAccountId: undefined as number | undefined,
  toAccountNo: '',
  amount: 100,
  remark: '',
});

const query = ref({
  accountId: undefined as number | undefined,
  startDate: '',
  endDate: '',
  type: '',
  page: 1,
  size: 10,
});

const debitAccounts = computed(() => accounts.value.filter((a) => a.accountType === 'DEBIT' && a.status === 'ACTIVE'));

async function loadAccounts(): Promise<void> {
  accounts.value = await accountApi.listAccounts();
  if (!depositForm.value.accountId && debitAccounts.value.length) {
    depositForm.value.accountId = debitAccounts.value[0].id;
  }
  if (!withdrawForm.value.accountId && debitAccounts.value.length) {
    withdrawForm.value.accountId = debitAccounts.value[0].id;
  }
  if (!transferForm.value.fromAccountId && debitAccounts.value.length) {
    transferForm.value.fromAccountId = debitAccounts.value[0].id;
  }
}

async function search(page?: number): Promise<void> {
  if (page) query.value.page = page;
  loading.value = true;
  try {
    const result = await transactionApi.queryTransactions({
      accountId: query.value.accountId,
      startDate: query.value.startDate || undefined,
      endDate: query.value.endDate || undefined,
      type: query.value.type || undefined,
      page: query.value.page,
      size: query.value.size,
    });
    records.value = result.list;
    total.value = result.total;
  } catch {
    // 统一提示
  } finally {
    loading.value = false;
  }
}

function resetQuery(): void {
  query.value = { accountId: undefined, startDate: '', endDate: '', type: '', page: 1, size: 10 };
  search(1);
}

function onTabChange(name: string | number): void {
  void name;
}

async function runAction(action: () => Promise<unknown>, successMessage: string): Promise<void> {
  submitting.value = true;
  try {
    await action();
    ElMessage.success(successMessage);
    await Promise.all([loadAccounts(), search()]);
  } catch {
    // 统一提示
  } finally {
    submitting.value = false;
  }
}

function submitDeposit(): void {
  if (!depositForm.value.accountId || !depositForm.value.amount) {
    ElMessage.warning('请选择账户并输入金额');
    return;
  }
  runAction(
    () => accountApi.deposit({ accountId: depositForm.value.accountId as number, amount: depositForm.value.amount }),
    '存款成功',
  );
}

function submitWithdraw(): void {
  if (!withdrawForm.value.accountId || !withdrawForm.value.amount) {
    ElMessage.warning('请选择账户并输入金额');
    return;
  }
  runAction(
    () => accountApi.withdraw({ accountId: withdrawForm.value.accountId as number, amount: withdrawForm.value.amount }),
    '取款成功',
  );
}

function submitTransfer(cross: boolean): void {
  if (!transferForm.value.fromAccountId || !transferForm.value.toAccountNo || !transferForm.value.amount) {
    ElMessage.warning('请填写完整的转账信息');
    return;
  }
  const data = {
    fromAccountId: transferForm.value.fromAccountId,
    toAccountNo: transferForm.value.toAccountNo,
    amount: transferForm.value.amount,
    remark: transferForm.value.remark || undefined,
  };
  runAction(
    () => (cross ? accountApi.transferCross(data) : accountApi.transfer(data)),
    cross ? '跨行转账模拟成功' : '转账成功',
  );
}

onMounted(async () => {
  const tab = route.query.tab;
  if (typeof tab === 'string' && ['deposit', 'withdraw', 'transfer'].includes(tab)) {
    activeTab.value = tab;
  }
  const accountId = route.query.accountId;
  if (typeof accountId === 'string' && /^\d+$/.test(accountId)) {
    query.value.accountId = Number(accountId);
  }
  try {
    await loadAccounts();
    await search();
  } catch {
    // 统一提示
  }
});
</script>

<style scoped>
.balance-row {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid var(--hsbc-gray-3);
  font-size: 13px;
}

.balance-row:last-of-type {
  margin-bottom: 16px;
}

.transfer-actions {
  display: flex;
  gap: 10px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.query-form {
  margin-bottom: 12px;
}

.tip-alert {
  margin-top: 16px;
}
</style>
