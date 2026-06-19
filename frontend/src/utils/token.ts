const USER_KEY = 'movie_user'

/**
 * token 由后端 HttpOnly cookie 管理，前端不再读写 localStorage token。
 * 此文件只缓存用户基本信息（用于页面快速展示，如头像、昵称）。
 */

interface UserInfo {
  id: number
  nickname: string
  username: string
  role: 'USER' | 'ADMIN'
}

export function getUser(): UserInfo | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

export function setUser(user: UserInfo): void {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function removeUser(): void {
  localStorage.removeItem(USER_KEY)
}
