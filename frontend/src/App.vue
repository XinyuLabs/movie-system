<template>
  <router-view />
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

/**
 * 应用初始化：从 cookie 恢复登录状态。
 * 路由守卫也会触发 init，这里作为兜底提前执行。
 */
const route = useRoute()
const authStore = useAuthStore()

onMounted(async () => {
  if (!authStore.initialized) {
    const isAdminRoute = route.path.startsWith('/admin')
    await authStore.init(isAdminRoute)
  }
})
</script>
