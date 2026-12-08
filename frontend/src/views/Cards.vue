<template>
  <div>
    <PageHeader title="银行卡" subtitle="银行卡绑定、冻结与挂失管理">
      <template #actions>
        <el-button @click="creditDialogVisible = true">申请信用卡</el-button>
        <el-button type="primary" @click="bindDialogVisible = true">绑定银行卡</el-button>
      </template>
    </PageHeader>

    <div class="grid-3 section-gap">
      <div v-for="card in cards" :key="card.id" class="hsbc-card bank-card">
        <div class="card-top">
          <span class="card-type">{{ card.cardType === 'CREDIT' ? '信用卡' : '借记卡' }}</span>
          <StatusTag :status="card.status" />
        </div>
        <div class="card-number">{{ card.cardNo }}</div>
        <div class="card-info">
          <div><span>关联账户</span><span>{{ card.accountNo || '-' }}</span></div>
          <div><span>绑定时间</span><span>{{ formatDateTime(card.bindTime) }}</span></div>
        </div>
        <div class="card-actions">
          <el-button size="small" type="warning" plain :disabled="card.status !== 'ACTIVE'" @click="freeze(card.id)">
            冻结
          </el-button>
          <el-button size="small" type="danger" plain :disabled="card.status === 'LOST'" @click="lost(card.id)">
            挂失
          </el-button>
          <el-button size="small" link type="primary" @click="showBill(card)">账单</el-button>
        </div>
      </div>
    </div>

    <el-empty v-if="!cards.length" description="暂无银行卡，请先开户或绑卡" />

    <!-- 绑卡弹窗 -->
    <el-dialog v-model="bindDialogVisible" title="绑定银行卡" width="460px">
      <el-form :model="bindForm" label-width="90px">
        <el-form-item label="关联账户">
          <el-select v-model="bindForm.accountId" placeholder="请选择账户" style="width: 100%">
            <el-option v-for="a in accounts" :key="a.id" :label="a.accountNo" :value="a.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="卡类型">
          <el-select v-model="bindForm.cardType" style="width: 100%">
            <el-option label="借记卡" value="DEBIT" />
            <el-option label="信用卡" value="CREDIT" />
          </el-select>
        </el-form-item>
        <el-form-item label="卡号">
          <el-input v-model="bindForm.cardNo" placeholder="留空则自动生成" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bindDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBind">确认绑定</el-button>
      </template>
    </el-dialog>

    <!-- 信用卡申请弹窗 -->
    <el-dialog v-model="creditDialogVisible" title="申请信用卡（演示）" width="420px">
      <el-form :model="creditForm" label-width="90px">
        <el-form-item label="关联账户">
          <el-select v-model="creditForm.accountId" placeholder="请选择账户" style="width: 100%">
            <el-option v-for="a in accounts" :key="a.id" :label="a.accountNo" :value="a.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="creditDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCredit">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 账单弹窗 -->
    <el-dialog v-model="billDialogVisible" title="卡片账单" width="800px">
      <el-table :data="billRecords" border stripe style="width: 100%">
        <el-table-column prop="txNo" label="流水号" min-width="180" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">{{ TRANSACTION_TYPE_LABELS[row.type] || row.type }}</template>
        </el-table-column>
        <el-table-column label="金额" width="130" align="right">
          <template #default="{ row }">
            <span :class="row.direction === 'CREDIT' ? 'money-in' : 'money-out'">
              {{ formatMoney(row.amount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" />
        <el-table-column label="交易时间" min-width="160">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <template #empty><el-empty description="暂无账单记录" /></template>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import StatusTag from '../components/StatusTag.vue';
import * as accountApi from '../api/account';
import * as cardApi from '../api/card';
import { formatDateTime, formatMoney } from '../utils/format';
import { TRANSACTION_TYPE_LABELS, type AccountVO, type CardVO, type TransactionVO } from '../types';

const cards = ref<CardVO[]>([]);
const accounts = ref<AccountVO[]>([]);
const billRecords = ref<TransactionVO[]>([]);
const submitting = ref(false);
const bindDialogVisible = ref(false);
const creditDialogVisible = ref(false);
const billDialogVisible = ref(false);
const bindForm = ref({ accountId: undefined as number | undefined, cardType: 'DEBIT', cardNo: '' });
const creditForm = ref({ accountId: undefined as number | undefined });

async function loadData(): Promise<void> {
  const [cardList, accountList] = await Promise.all([cardApi.listCards(), accountApi.listAccounts()]);
  cards.value = cardList;
  accounts.value = accountList;
  if (!bindForm.value.accountId && accountList.length) bindForm.value.accountId = accountList[0].id;
  if (!creditForm.value.accountId && accountList.length) creditForm.value.accountId = accountList[0].id;
}

async function changeStatus(id: number, action: 'freeze' | 'lost'): Promise<void> {
  try {
    await ElMessageBox.confirm(
      action === 'freeze' ? '冻结后该卡不可交易，确认冻结？' : '挂失后该卡不可交易，确认挂失？',
      action === 'freeze' ? '冻结银行卡' : '挂失银行卡',
      { type: 'warning' },
    );
    if (action === 'freeze') await cardApi.freezeCard(id);
    else await cardApi.lostCard(id);
    ElMessage.success(action === 'freeze' ? '已冻结' : '已挂失');
    await loadData();
  } catch {
    // 用户取消
  }
}

function freeze(id: number): void {
  changeStatus(id, 'freeze');
}

function lost(id: number): void {
  changeStatus(id, 'lost');
}

async function submitBind(): Promise<void> {
  if (!bindForm.value.accountId) {
    ElMessage.warning('请选择关联账户');
    return;
  }
  submitting.value = true;
  try {
    await cardApi.bindCard({
      accountId: bindForm.value.accountId,
      cardType: bindForm.value.cardType,
      cardNo: bindForm.value.cardNo || undefined,
    });
    ElMessage.success('绑卡成功');
    bindDialogVisible.value = false;
    await loadData();
  } catch {
    // 统一提示
  } finally {
    submitting.value = false;
  }
}

async function submitCredit(): Promise<void> {
  if (!creditForm.value.accountId) {
    ElMessage.warning('请选择关联账户');
    return;
  }
  submitting.value = true;
  try {
    await cardApi.applyCreditCard({ accountId: creditForm.value.accountId, cardType: 'CREDIT' });
    ElMessage.success('信用卡申请成功');
    creditDialogVisible.value = false;
    await loadData();
  } catch {
    // 统一提示
  } finally {
    submitting.value = false;
  }
}

async function showBill(card: CardVO): Promise<void> {
  try {
    billRecords.value = await cardApi.cardBill(card.id);
    billDialogVisible.value = true;
  } catch {
    // 统一提示
  }
}

onMounted(() => {
  loadData().catch(() => undefined);
});
</script>

<style scoped>
.bank-card {
  border-top: 4px solid var(--hsbc-red);
  background: linear-gradient(135deg, #ffffff 0%, #fafafa 100%);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
}

.card-type {
  font-weight: 600;
  color: var(--hsbc-gray-1);
}

.card-number {
  font-size: 20px;
  letter-spacing: 3px;
  font-variant-numeric: tabular-nums;
  margin-bottom: 18px;
}

.card-info div {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--hsbc-gray-2);
  padding: 4px 0;
}

.card-actions {
  display: flex;
  gap: 8px;
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid var(--hsbc-gray-3);
  align-items: center;
}
</style>
