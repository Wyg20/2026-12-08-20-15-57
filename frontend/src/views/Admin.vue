<template>
  <div>
    <PageHeader title="管理后台" subtitle="用户管理与角色权限一览" />

    <div class="hsbc-card section-gap">
      <div class="section-header">
        <h3 class="card-title">用户管理</h3>
        <el-button link @click="loadData">刷新</el-button>
      </div>
      <el-table :data="users" border stripe style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" min-width="140" />
        <el-table-column prop="realName" label="姓名" width="120">
          <template #default="{ row }">{{ row.realName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="120">
          <template #default="{ row }">{{ roleLabel(row.roleCode) }}</template>
        </el-table-column>
        <el-table-column label="KYC" width="110">
          <template #default="{ row }"><StatusTag :status="row.kycStatus" /></template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }"><StatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="注册时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              :type="row.status === 'ACTIVE' ? 'danger' : 'success'"
              size="small"
              plain
              :loading="processing === row.id"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'ACTIVE' ? '禁用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="暂无用户" /></template>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[5, 10, 20]"
        layout="total, sizes, prev, pager, next"
        @current-change="loadUsers"
        @size-change="loadUsers"
      />
    </div>

    <div class="hsbc-card">
      <h3 class="card-title">角色权限</h3>
      <el-table :data="roles" border stripe style="width: 100%">
        <el-table-column prop="roleCode" label="角色编码" width="150" />
        <el-table-column prop="roleName" label="角色名称" width="150" />
        <el-table-column prop="description" label="权限说明" min-width="360">
          <template #default="{ row }">{{ row.description || '-' }}</template>
        </el-table-column>
        <template #empty><el-empty description="暂无角色数据" /></template>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import PageHeader from '../components/PageHeader.vue';
import StatusTag from '../components/StatusTag.vue';
import * as adminApi from '../api/admin';
import { formatDateTime } from '../utils/format';
import type { SysRole, UserInfoVO } from '../types';

const users = ref<UserInfoVO[]>([]);
const roles = ref<SysRole[]>([]);
const loading = ref(false);
const processing = ref<number | null>(null);
const page = ref(1);
const size = ref(10);
const total = ref(0);

const roleLabels: Record<string, string> = {
  CUSTOMER: '个人客户',
  MANAGER: '客户经理',
  ADMIN: '系统管理员',
};

function roleLabel(code: string): string {
  return roleLabels[code] || code;
}

async function loadUsers(): Promise<void> {
  loading.value = true;
  try {
    const result = await adminApi.listUsers(page.value, size.value);
    users.value = result.list;
    total.value = result.total;
  } catch {
    // 统一提示
  } finally {
    loading.value = false;
  }
}

async function loadData(): Promise<void> {
  await Promise.all([loadUsers(), adminApi.listRoles().then((data) => { roles.value = data; })]);
}

async function toggleStatus(user: UserInfoVO): Promise<void> {
  const next = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE';
  try {
    await ElMessageBox.confirm(
      `确认将用户 ${user.username} 设为「${next === 'ACTIVE' ? '启用' : '禁用'}」？`,
      '状态变更',
      { type: 'warning' },
    );
    processing.value = user.id;
    await adminApi.updateUserStatus(user.id, next);
    ElMessage.success('状态已更新');
    await loadUsers();
  } catch {
    // 用户取消或接口失败
  } finally {
    processing.value = null;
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
</style>
