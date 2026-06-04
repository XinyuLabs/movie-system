import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getToken, setToken, removeToken, getUser, setUser, removeUser } from '@/utils/token'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(getToken())
  const user = ref<any>(getUser())

  function login(newToken: string, userInfo: any) {
    token.value = newToken
    user.value = userInfo
    setToken(newToken)
    setUser(userInfo)
  }

  function logout() {
    token.value = null
    user.value = null
    removeToken()
    removeUser()
  }

  function isLoggedIn(): boolean {
    return !!token.value
  }

  return { token, user, login, logout, isLoggedIn }
})
