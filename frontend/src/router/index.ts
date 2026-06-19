import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    // ─── 认证页 ──────────────────────
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/auth/Login.vue'),
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('@/views/auth/Register.vue'),
    },

    // ─── 用户端 ──────────────────────
    {
      path: '/',
      component: () => import('@/layouts/UserLayout.vue'),
      children: [
        {
          path: '',
          name: 'Home',
          component: () => import('@/views/user/Home.vue'),
        },
        {
          path: 'movie/:id',
          name: 'MovieDetail',
          component: () => import('@/views/user/MovieDetail.vue'),
        },
        {
          path: 'orders',
          name: 'Orders',
          component: () => import('@/views/user/Orders.vue'),
        },
        {
          path: 'payment/:id',
          name: 'Payment',
          component: () => import('@/views/user/PaymentPage.vue'),
        },
        {
          path: 'profile',
          name: 'Profile',
          component: () => import('@/views/user/Profile.vue'),
        },
      ],
    },

    // ─── 管理员端 ────────────────────
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      children: [
        {
          path: '',
          redirect: '/admin/dashboard',
        },
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: () => import('@/views/admin/Dashboard.vue'),
        },
        {
          path: 'movies',
          name: 'MovieManage',
          component: () => import('@/views/admin/MovieManage.vue'),
        },
        {
          path: 'halls',
          name: 'HallManage',
          component: () => import('@/views/admin/HallManage.vue'),
        },
        {
          path: 'showtimes',
          name: 'ShowtimeManage',
          component: () => import('@/views/admin/ShowtimeManage.vue'),
        },
        {
          path: 'orders',
          name: 'OrderManage',
          component: () => import('@/views/admin/OrderManage.vue'),
        },
        {
          path: 'reviews',
          name: 'ReviewManage',
          component: () => import('@/views/admin/ReviewManage.vue'),
        },
        {
          path: 'users',
          name: 'UserManage',
          component: () => import('@/views/admin/UserManage.vue'),
        },
      ],
    },
  ],
})

// ─── 路由守卫 ──────────────────────
const whiteList = ['/login', '/register'] // 白名单：不登录也能访问

router.beforeEach(async (to, _from, next) => {
  const authStore = useAuthStore()

  // 白名单页面：直接放行
  if (whiteList.includes(to.path)) {
    next()
    return
  }

  // 确保 auth store 已完成初始化（/me 请求）
  if (!authStore.initialized) {
    const isAdminRoute = to.path.startsWith('/admin')
    await authStore.init(isAdminRoute)
  }

  // 未登录 → 踢回登录页
  if (!authStore.isLoggedIn()) {
    next(`/login?redirect=${to.path}`)
    return
  }

  // 管理员路由需要 ADMIN 角色
  if (to.path.startsWith('/admin') && authStore.user?.role !== 'ADMIN') {
    next(`/login?redirect=${to.path}`)
    return
  }

  next()
})

export default router
