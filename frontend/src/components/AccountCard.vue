<template>
  <div class="hsbc-card account-card">
    <div class="account-top">
      <span class="account-type">{{ account.accountType === 'LOAN' ? '贷款账户' : '借记账户' }}</span>
      <StatusTag :status="account.status" />
    </div>
    <div class="account-no">{{ account.accountNo }}</div>
    <div class="account-balance money-amount">{{ formatCurrency(account.balance) }}</div>
    <div class="account-bottom">
      <span>{{ account.currency }}</span>
      <span>开户时间 {{ formatDateTime(account.createTime) }}</span>
    </div>
    <div v-if="clickable" class="account-link" @click="$emit('detail', account.id)">查看交易流水 →</div>
  </div>
</template>

<script setup lang="ts">
import StatusTag from './StatusTag.vue';
import { formatCurrency, formatDateTime } from '../utils/format';
import type { AccountVO } from '../types';

defineProps<{
  account: AccountVO;
  clickable?: boolean;
}>();

defineEmits<{
  (event: 'detail', id: number): void;
}>();
</script>

<style scoped>
.account-card {
  border-top: 3px solid var(--hsbc-red);
}

.account-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.account-type {
  font-size: 13px;
  color: var(--hsbc-gray-1);
  font-weight: 600;
}

.account-no {
  font-size: 15px;
  letter-spacing: 1px;
  color: var(--hsbc-gray-1);
  font-variant-numeric: tabular-nums;
}

.account-balance {
  font-size: 26px;
  color: var(--hsbc-dark);
  margin: 10px 0 14px;
}

.account-bottom {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--hsbc-gray-2);
}

.account-link {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--hsbc-gray-3);
  color: var(--hsbc-red);
  font-size: 13px;
  cursor: pointer;
}
</style>
