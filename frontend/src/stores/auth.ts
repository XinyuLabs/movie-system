import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getUser, setUser, removeUser } from '@/utils/token'
import type { UserInfo } from '@/api/auth'

/**
 * 认证状态管理
 *
 * token 由后端 HttpOnly cookie 自动管理，前端不存储。
 * 初始化时调用 /api/auth/me（用户端）或 /api/admin/auth/me（管理端）从 cookie 恢复 session。
 * 成功后缓存 user 到 localStorage 用于页面快速展示。
 */
export const useAuthStore = defineStore('auth', () => {
  const user = ref<UserInfo | null>(getUser())

  /** 是否已完成初始化（/me 请求已返回） */
  const initialized = ref(false)

  /**
   * 从 cookie 恢复 session，由 App.vue 在挂载时调用。
   * @param isAdmin 当前是否为管理端页面（决定用哪个 /me 端点）
   */
  async function init(isAdmin = false) {
    if (initialized.value) return

    try {
      const endpoint = isAdmin ? '/api/admin/auth/me' : '/api/auth/me'
      const res = await fetch(endpoint, { credentials: 'include' })
      if (!res.ok) throw new Error('not authenticated')

      const data = await res.json()
      if (data.code === 200) {
        user.value = data.data
        setUser(data.data)
      } else {
        throw new Error(data.message || 'auth failed')
      }
    } catch {
      user.value = null
      removeUser()
    } finally {
      initialized.value = true
    }
  }

  function login(userInfo: UserInfo) {
    user.value = userInfo
    setUser(userInfo)
  }

  function logout() {
    user.value = null
    removeUser()
  }

  function isLoggedIn(): boolean {
    return !!user.value
  }

  return { user, initialized, init, login, logout, isLoggedIn }
})
