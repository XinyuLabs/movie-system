import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/token'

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
          path: 'seat/:showtimeId',
          name: 'SeatSelection',
          component: () => import('@/views/user/SeatSelection.vue'),
        },
        {
          path: 'orders',
          name: 'Orders',
          component: () => import('@/views/user/Orders.vue'),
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

router.beforeEach((to, _from, next) => {
  const token = getToken()

  if (whiteList.includes(to.path)) {
    // 已登录用户访问登录/注册页 → 直接跳首页
    if (token) {
      next('/')
    } else {
      next()
    }
  } else {
    // 没 token → 踢回登录页，带上来源路径
    if (!token) {
      // ${to.path} 是模板字符串的变量插值——把 to.path 的值拼进去
      next(`/login?redirect=${to.path}`)
    } else {
      next()
    }
  }
})

export default router
