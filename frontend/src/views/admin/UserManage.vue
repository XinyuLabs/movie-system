<template>
  <div class="user-manage">
    <h2 class="page-title">用户管理</h2>

    <!-- 搜索 -->
    <div class="toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索用户名/昵称"
        style="width: 260px"
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">搜索</el-button>
    </div>

    <!-- 表格 -->
    <el-table
      :data="users"
      v-loading="loading"
      element-loading-text="加载中..."
      stripe
      border
      style="width: 100%"
    >
      <el-table-column prop="username" label="用户名" min-width="120" show-overflow-tooltip />
      <el-table-column prop="nickname" label="昵称" min-width="120" show-overflow-tooltip />
      <el-table-column label="角色" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'primary'" size="small">
            {{ row.role === 'ADMIN' ? '管理员' : '用户' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="180">
        <template #default="{ row }">
          {{ formatDate(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column prop="orderCount" label="订单数" width="80" align="center">
        <template #default="{ row }">
          {{ row.orderCount ?? 0 }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            size="small"
            type="warning"
            :loading="resettingId === row.id"
            @click="handleResetPassword(row)"
          >
            重置密码
          </el-button>
        </template>
      </el-table-column>

      <!-- 空状态 -->
      <template #empty>
        <div v-if="!loading" class="empty-state">
          <el-empty description="暂无用户数据" />
        </div>
        <div v-else>
          <el-skeleton :rows="5" animated />
        </div>
      </template>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="fetchUsers"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { getUserList, resetUserPassword } from "@/api/admin/user";
import type { UserDTO } from "@/api/admin/user";

const loading = ref(false);
const users = ref<UserDTO[]>([]);
const page = ref(1);
const pageSize = 20;
const total = ref(0);
const keyword = ref("");
const resettingId = ref<number | null>(null);

onMounted(() => {
  fetchUsers();
});

function handleSearch() {
  page.value = 1;
  fetchUsers();
}

async function fetchUsers() {
  loading.value = true;
  try {
    const res = await getUserList({
      page: page.value,
      pageSize: pageSize,
      keyword: keyword.value || undefined,
    });
    users.value = res.data.data.list;
    total.value = res.data.data.total;
  } catch {
    users.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

async function handleResetPassword(user: UserDTO) {
  try {
    await ElMessageBox.confirm(
      `确定重置用户「${user.nickname || user.username}」的密码？`,
      "重置密码",
      {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      }
    );
  } catch {
    return;
  }

  resettingId.value = user.id;
  try {
    await resetUserPassword(user.id);
    ElMessage.success("密码已重置为 123456");
  } catch (err: any) {
    ElMessage.error(err.response?.data?.message || "重置失败");
  } finally {
    resettingId.value = null;
  }
}

function formatDate(dateStr: string): string {
  if (!dateStr) return "-";
  return dateStr.slice(0, 16).replace("T", " ");
}
</script>

<style scoped>
.user-manage {
  padding: 0;
}

.page-title {
  margin-bottom: 20px;
  font-size: 20px;
  font-weight: 600;
}

.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  align-items: center;
}

.pagination-wrap {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

.empty-state {
  padding: 40px 0;
}
</style>
