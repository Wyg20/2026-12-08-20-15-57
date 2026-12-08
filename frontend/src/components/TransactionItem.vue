<template>
  <div class="tx-item">
    <div class="tx-left">
      <div class="tx-title">{{ typeLabel }}</div>
      <div class="tx-meta">
        <span v-if="tx.counterpartyAccount">对方账户 {{ tx.counterpartyAccount }}</span>
        <span>{{ formatDateTime(tx.createTime) }}</span>
      </div>
      <div v-if="tx.remark" class="tx-remark">{{ tx.remark }}</div>
    </div>
    <div class="tx-right">
      <div class="tx-amount money-amount" :class="isIncome ? 'money-in' : 'money-out'">
        {{ isIncome ? '+' : '-' }}{{ formatMoney(tx.amount) }}
      </div>
      <div class="tx-balance">余额 {{ formatMoney(tx.balanceAfter) }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { formatDateTime, formatMoney } from '../utils/format';
import { TRANSACTION_TYPE_LABELS, type TransactionVO } from '../types';

const props = defineProps<{
  tx: TransactionVO;
}>();

/** 中国账务配色习惯：入账（CREDIT）红色，支出（DEBIT）绿色。 */
const isIncome = computed(() => props.tx.direction === 'CREDIT');
const typeLabel = computed(() => TRANSACTION_TYPE_LABELS[props.tx.type] || props.tx.type);
</script>

<style scoped>
.tx-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px solid var(--hsbc-gray-3);
}

.tx-item:last-child {
  border-bottom: none;
}

.tx-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 4px;
}

.tx-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--hsbc-gray-2);
}

.tx-remark {
  margin-top: 4px;
  font-size: 12px;
  color: var(--hsbc-gray-1);
}

.tx-right {
  text-align: right;
  flex-shrink: 0;
  margin-left: 16px;
}

.tx-amount {
  font-size: 16px;
}

.tx-balance {
  font-size: 12px;
  color: var(--hsbc-gray-2);
  margin-top: 4px;
}
</style>
