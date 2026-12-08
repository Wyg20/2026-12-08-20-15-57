<template>
  <div>
    <PageHeader title="理财中心" subtitle="精选理财产品与我的持仓" />

    <h3 class="card-title section-gap">在售产品</h3>
    <div class="grid-3 section-gap">
      <div v-for="product in products" :key="product.id" class="hsbc-card product-card">
        <div class="product-head">
          <span class="product-name">{{ product.name }}</span>
          <StatusTag :status="product.status" />
        </div>
        <div class="product-code">{{ product.productCode }}</div>
        <div class="product-rate">{{ formatRate(product.annualRate) }}</div>
        <div class="product-meta">
          <span>期限 {{ product.termDays }} 天</span>
          <span>起购 {{ formatMoney(product.minAmount) }}</span>
          <span>风险 {{ product.riskLevel }}</span>
        </div>
        <el-button type="primary" class="product-button" @click="openPurchase(product)">立即购买</el-button>
      </div>
    </div>
    <el-empty v-if="!products.length" description="暂无在售产品" />

    <div class="hsbc-card">
      <div class="section-header">
        <h3 class="card-title">我的持仓</h3>
        <el-button link @click="loadData">刷新</el-button>
      </div>
      <el-table :data="holdings" border stripe style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="持仓ID" width="90" />
        <el-table-column prop="productName" label="产品名称" min-width="180">
          <template #default="{ row }">{{ row.productName || '-' }}</template>
        </el-table-column>
        <el-table-column label="持有金额" width="160" align="right">
          <template #default="{ row }"><span class="money-amount">{{ formatCurrency(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="购买时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.purchaseTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }"><StatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              size="small"
              :disabled="row.status !== 'HOLDING'"
              @click="redeemHolding(row)"
            >
              赎回
            </el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无理财持仓" /></template>
      </el-table>
    </div>

    <!-- 购买弹窗 -->
    <el-dialog v-model="purchaseDialogVisible" title="购买理财产品" width="460px">
      <div v-if="selectedProduct" class="purchase-summary">
        <div class="summary-name">{{ selectedProduct.name }}</div>
        <div class="summary-row">
          <span>年化收益率</span><span class="summary-rate">{{ formatRate(selectedProduct.annualRate) }}</span>
        </div>
        <div class="summary-row"><span>产品期限</span><span>{{ selectedProduct.termDays }} 天</span></div>
        <div class="summary-row"><span>起购金额</span><span>{{ formatMoney(selectedProduct.minAmount) }}</span></div>
      </div>
      <el-form :model="purchaseForm" label-width="90px">
        <el-form-item label="购买金额">
          <el-input-number v-model="purchaseForm.amount" :min="0.01" :precision="2" :step="1000" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="purchaseDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitPurchase">确认购买</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import StatusTag from '../components/StatusTag.vue';
import * as wealthApi from '../api/wealth';
import { formatCurrency, formatDateTime, formatMoney, formatRate } from '../utils/format';
import type { WealthHoldingVO, WealthVO } from '../types';

const products = ref<WealthVO[]>([]);
const holdings = ref<WealthHoldingVO[]>([]);
const loading = ref(false);
const submitting = ref(false);
const purchaseDialogVisible = ref(false);
const selectedProduct = ref<WealthVO | null>(null);
const purchaseForm = ref({ amount: 1000 });

async function loadData(): Promise<void> {
  loading.value = true;
  try {
    const [productList, holdingList] = await Promise.all([
      wealthApi.wealthProducts(),
      wealthApi.wealthHoldings(),
    ]);
    products.value = productList;
    holdings.value = holdingList;
  } catch {
    // 统一提示
  } finally {
    loading.value = false;
  }
}

function openPurchase(product: WealthVO): void {
  selectedProduct.value = product;
  purchaseForm.value.amount = product.minAmount;
  purchaseDialogVisible.value = true;
}

async function submitPurchase(): Promise<void> {
  if (!selectedProduct.value || !purchaseForm.value.amount) {
    ElMessage.warning('请填写购买金额');
    return;
  }
  submitting.value = true;
  try {
    await wealthApi.purchase({ productId: selectedProduct.value.id, amount: purchaseForm.value.amount });
    ElMessage.success('购买成功');
    purchaseDialogVisible.value = false;
    await loadData();
  } catch {
    // 统一提示
  } finally {
    submitting.value = false;
  }
}

async function redeemHolding(holding: WealthHoldingVO): Promise<void> {
  try {
    await ElMessageBox.confirm(`确认赎回 ${formatCurrency(holding.amount)}？`, '赎回确认', { type: 'warning' });
    await wealthApi.redeem(holding.id);
    ElMessage.success('赎回成功，资金已返回借记账户');
    await loadData();
  } catch {
    // 用户取消或接口失败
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

.product-card {
  border-top: 3px solid var(--hsbc-red);
}

.product-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.product-name {
  font-size: 15px;
  font-weight: 600;
}

.product-code {
  font-size: 12px;
  color: var(--hsbc-gray-2);
  margin-bottom: 12px;
}

.product-rate {
  font-size: 26px;
  font-weight: 700;
  color: var(--hsbc-red);
  margin-bottom: 12px;
}

.product-meta {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--hsbc-gray-1);
  margin-bottom: 16px;
}

.product-button {
  width: 100%;
}

.purchase-summary {
  background: var(--hsbc-gray-4);
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 18px;
}

.summary-name {
  font-weight: 600;
  margin-bottom: 8px;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--hsbc-gray-1);
  padding: 3px 0;
}

.summary-rate {
  color: var(--hsbc-red);
  font-weight: 600;
}
</style>
