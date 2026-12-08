<template>
  <div>
    <PageHeader :title="`欢迎回来，${userStore.displayName}`" subtitle="账户总览与快捷服务">
      <template #actions>
        <el-button type="primary" @click="router.push('/transactions')">开始交易</el-button>
      </template>
    </PageHeader>

    <div class="grid-4 section-gap">
      <div class="hsbc-card stat-card">
        <div class="stat-label">我的账户</div>
        <div class="stat-value">{{ accounts.length }}</div>
        <div class="stat-foot">个</div>
      </div>
      <div class="hsbc-card stat-card">
        <div class="stat-label">账户总资产</div>
        <div class="stat-value money-amount">{{ formatMoney(totalBalance) }}</div>
        <div class="stat-foot">CNY</div>
      </div>
      <div class="hsbc-card stat-card">
        <div class="stat-label">近期交易</div>
        <div class="stat-value">{{ recentTx.length }}</div>
        <div class="stat-foot">笔</div>
      </div>
      <div class="hsbc-card stat-card">
        <div class="stat-label">在售理财</div>
        <div class="stat-value">{{ products.length }}</div>
        <div class="stat-foot">款</div>
      </div>
    </div>

    <div class="section-gap">
      <h3 class="card-title">我的账户</h3>
      <div v-if="accounts.length" class="grid-3">
        <AccountCard
          v-for="account in accounts"
          :key="account.id"
          :account="account"
          clickable
          @detail="goTransactions"
        />
      </div>
      <el-empty v-else description="暂无账户，请前往账户管理开户" :image-size="70" />
    </div>

    <div class="grid-2 section-gap">
      <div>
        <h3 class="card-title">快捷操作</h3>
        <QuickActions @action="handleQuickAction" />
      </div>
      <div>
        <h3 class="card-title">近期交易</h3>
        <div class="hsbc-card">
          <TransactionItem v-for="tx in recentTx" :key="tx.id" :tx="tx" />
          <el-empty v-if="!recentTx.length" description="暂无交易记录" :image-size="60" />
        </div>
      </div>
    </div>

    <div>
      <div class="section-header">
        <h3 class="card-title">理财产品推荐</h3>
        <el-button link type="primary" @click="router.push('/wealth')">查看全部 →</el-button>
      </div>
      <div class="grid-3">
        <div v-for="product in products.slice(0, 3)" :key="product.id" class="hsbc-card product-card">
          <div class="product-name">{{ product.name }}</div>
          <div class="product-rate">{{ formatRate(product.annualRate) }}</div>
          <div class="product-meta">
            <span>{{ product.termDays }} 天</span>
            <span>起购 {{ formatMoney(product.minAmount) }}</span>
            <StatusTag :status="product.status" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import PageHeader from '../components/PageHeader.vue';
import AccountCard from '../components/AccountCard.vue';
import QuickActions from '../components/QuickActions.vue';
import TransactionItem from '../components/TransactionItem.vue';
import StatusTag from '../components/StatusTag.vue';
import { useUserStore } from '../store/user';
import * as accountApi from '../api/account';
import * as transactionApi from '../api/transaction';
import * as wealthApi from '../api/wealth';
import { formatMoney, formatRate } from '../utils/format';
import type { AccountVO, TransactionVO, WealthVO } from '../types';

const router = useRouter();
const userStore = useUserStore();
const accounts = ref<AccountVO[]>([]);
const recentTx = ref<TransactionVO[]>([]);
const products = ref<WealthVO[]>([]);

const totalBalance = computed(() =>
  accounts.value
    .filter((account) => account.accountType === 'DEBIT')
    .reduce((sum, account) => sum + Number(account.balance || 0), 0),
);

async function loadData(): Promise<void> {
  const [accountList, productList] = await Promise.all([
    accountApi.listAccounts(),
    wealthApi.wealthProducts(),
  ]);
  accounts.value = accountList;
  products.value = productList;
  if (accountList.length > 0) {
    const page = await transactionApi.queryTransactions({ accountId: accountList[0].id, page: 1, size: 5 });
    recentTx.value = page.list;
  } else {
    recentTx.value = [];
  }
}

function goTransactions(id: number): void {
  router.push({ path: '/transactions', query: { accountId: String(id) } });
}

function handleQuickAction(action: 'deposit' | 'withdraw' | 'transfer' | 'statement'): void {
  const path = action === 'statement' ? '/statements' : '/transactions';
  router.push({ path, query: action === 'statement' ? {} : { tab: action } });
}

onMounted(() => {
  loadData().catch(() => {
    // 请求失败由拦截器统一提示
  });
});
</script>

<style scoped>
.stat-card {
  position: relative;
  border-left: 3px solid var(--hsbc-red);
}

.stat-label {
  font-size: 13px;
  color: var(--hsbc-gray-1);
}

.stat-value {
  font-size: 26px;
  font-weight: 600;
  margin: 8px 0 4px;
}

.stat-foot {
  font-size: 12px;
  color: var(--hsbc-gray-2);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.product-card {
  border-top: 3px solid var(--hsbc-red);
}

.product-name {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 10px;
}

.product-rate {
  font-size: 24px;
  font-weight: 700;
  color: var(--hsbc-red);
  margin-bottom: 12px;
}

.product-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: var(--hsbc-gray-1);
  flex-wrap: wrap;
}
</style>
