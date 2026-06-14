<template>
  <div class="admin-layout">
    <el-container style="height: 100vh">
      <el-aside width="220px" class="admin-sidebar">
        <div class="sidebar-logo">🎬 管理后台</div>
        <el-menu
          :router="true"
          :default-active="route.path"
          background-color="var(--bg-sidebar)"
          text-color="#bfcbd9"
          active-text-color="var(--blue)"
        >
          <el-menu-item index="/admin/dashboard">
            <el-icon><DataAnalysis /></el-icon>
            <span>数据大屏</span>
          </el-menu-item>
          <el-menu-item index="/admin/movies">
            <el-icon><Film /></el-icon>
            <span>电影管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/halls">
            <el-icon><HomeFilled /></el-icon>
            <span>影厅管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/showtimes">
            <el-icon><Clock /></el-icon>
            <span>排片管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/orders">
            <el-icon><List /></el-icon>
            <span>订单管理</span>
          </el-menu-item>
          <el-menu-item index="/admin/users">
            <el-icon><User /></el-icon>
            <span>用户管理</span>
          </el-menu-item>
        </el-menu>
      </el-aside>
      <el-container>
        <el-header class="admin-header">
          <span class="header-title">{{ route.meta?.title || '管理后台' }}</span>
          <div class="header-right">
            <el-button text @click="handleLogout">退出</el-button>
          </div>
        </el-header>
        <el-main class="admin-main">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import {
  DataAnalysis, Film, HomeFilled, Clock, List, User,
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.admin-layout { height: 100vh; }
.admin-sidebar { background: var(--bg-sidebar); overflow-y: auto; }
.sidebar-logo {
  height: 60px; display: flex; align-items: center; justify-content: center;
  color: var(--white); font-size: 16px; font-weight: 600;
}
.admin-header {
  background: var(--bg-header); border-bottom: 1px solid var(--border-color);
  display: flex; align-items: center; justify-content: space-between;
}
.header-title { font-size: 16px; font-weight: 500; }
.admin-main { background: var(--bg-body); }
</style>
