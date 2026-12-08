<template>
  <div>
    <PageHeader title="交易流水与对账单" subtitle="按月查询明细并导出 CSV">
      <template #actions>
        <el-button type="primary" :loading="exporting" :disabled="!query.accountId" @click="exportCsv">
          导出 CSV
        </el-button>
      </template>
    </PageHeader>

    <div class="hsbc-card section-gap">
      <el-form :inline="true" :model="query">
        <el-form-item label="账户">
          <el-select v-model="query.accountId" placeholder="请选择账户" style="width: 240px">
            <el-option v-for="a in accounts" :key="a.id" :label="a.accountNo" :value="a.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="月份">
          <el-date-picker
            v-model="query.month"
            type="month"
            placeholder="选择月份"
            value-format="YYYY-MM"
            style="width: 180px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadStatement">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="hsbc-card">
      <div class="section-header">
        <h3 class="card-title">
          {{ query.month || '当月' }} 对账单
          <span class="record-count">共 {{ records.length }} 笔</span>
        </h3>
      </div>
      <el-table :data="records" border stripe style="width: 100%" v-loading="loading">
        <el-table-column prop="txNo" label="流水号" min-width="190" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">{{ TRANSACTION_TYPE_LABELS[row.type] || row.type }}</template>
        </el-table-column>
        <el-table-column prop="counterpartyAccount" label="对方账户" min-width="180">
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
        <el-table-column prop="remark" label="备注" min-width="160">
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="交易时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <template #empty><el-empty description="该月份暂无交易记录" /></template>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import * as accountApi from '../api/account';
import * as transactionApi from '../api/transaction';
import { formatDateTime, formatMoney } from '../utils/format';
import { TRANSACTION_TYPE_LABELS, type AccountVO, type TransactionVO } from '../types';

const accounts = ref<AccountVO[]>([]);
const records = ref<TransactionVO[]>([]);
const loading = ref(false);
const exporting = ref(false);
const query = ref({
  accountId: undefined as number | undefined,
  month: '',
});

async function loadAccounts(): Promise<void> {
  accounts.value = await accountApi.listAccounts();
  if (!query.value.accountId && accounts.value.length) {
    query.value.accountId = accounts.value[0].id;
  }
}

async function loadStatement(): Promise<void> {
  if (!query.value.accountId) {
    ElMessage.warning('请选择账户');
    return;
  }
  loading.value = true;
  try {
    records.value = await transactionApi.statement(query.value.accountId, query.value.month || undefined);
  } catch {
    // 统一提示
  } finally {
    loading.value = false;
  }
}

async function exportCsv(): Promise<void> {
  if (!query.value.accountId) {
    ElMessage.warning('请选择账户');
    return;
  }
  exporting.value = true;
  try {
    const blob = await transactionApi.exportStatement(query.value.accountId, query.value.month || undefined);
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `对账单_${query.value.accountId}_${query.value.month || 'current'}.csv`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
    ElMessage.success('对账单已导出');
  } catch {
    // 统一提示
  } finally {
    exporting.value = false;
  }
}

onMounted(async () => {
  try {
    await loadAccounts();
    await loadStatement();
  } catch {
    // 统一提示
  }
});
</script>

<style scoped>
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.record-count {
  font-size: 12px;
  font-weight: 400;
  color: var(--hsbc-gray-2);
  margin-left: 10px;
}
</style>
