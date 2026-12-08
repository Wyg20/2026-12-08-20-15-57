<template>
  <div class="hsbc-card quick-actions">
    <h3 class="card-title">快捷操作</h3>
    <div class="action-grid">
      <div class="action-item" @click="$emit('action', 'deposit')">
        <span class="action-icon icon-in">存</span>
        <span>存款</span>
      </div>
      <div class="action-item" @click="$emit('action', 'withdraw')">
        <span class="action-icon icon-out">取</span>
        <span>取款</span>
      </div>
      <div class="action-item" @click="$emit('action', 'transfer')">
        <span class="action-icon icon-transfer">转</span>
        <span>转账</span>
      </div>
      <div class="action-item" @click="$emit('action', 'statement')">
        <span class="action-icon icon-statement">单</span>
        <span>对账单</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'action', action: 'deposit' | 'withdraw' | 'transfer' | 'statement'): void;
}>();
</script>

<style scoped>
.action-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}

.action-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 12px 4px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  color: var(--hsbc-gray-1);
  transition: background 0.2s ease;
}

.action-item:hover {
  background: var(--hsbc-red-light);
  color: var(--hsbc-red);
}

.action-icon {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 15px;
  font-weight: 600;
}

.icon-in {
  background: var(--money-in);
}

.icon-out {
  background: var(--money-out);
}

.icon-transfer {
  background: var(--hsbc-red);
}

.icon-statement {
  background: var(--hsbc-dark);
}

@media (max-width: 768px) {
  .action-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
