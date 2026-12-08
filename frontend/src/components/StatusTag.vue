<template>
  <el-tag :type="tagType" size="small" effect="light">{{ label }}</el-tag>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { STATUS_LABELS } from '../types';

const props = defineProps<{
  status: string;
  label?: string;
}>();

const label = computed(() => props.label || STATUS_LABELS[props.status] || props.status);

const tagType = computed<'success' | 'danger' | 'warning' | 'info' | 'primary'>(() => {
  const map: Record<string, 'success' | 'danger' | 'warning' | 'info' | 'primary'> = {
    ACTIVE: 'success',
    VERIFIED: 'success',
    PAID: 'success',
    PROCESSED: 'success',
    REPAID: 'success',
    ON_SALE: 'success',
    HOLDING: 'success',
    APPROVED: 'success',
    FROZEN: 'warning',
    LOST: 'danger',
    DISABLED: 'danger',
    REJECTED: 'danger',
    OFF_SALE: 'info',
    UNBOUND: 'info',
    REDEEMED: 'info',
    UNVERIFIED: 'warning',
    PENDING: 'warning',
  };
  return map[props.status] || 'info';
});
</script>
