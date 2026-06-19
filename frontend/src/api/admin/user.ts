import request from '../request'
import type { ApiResponse } from '@/types/api'
import type { PageResult } from '@/types/api'

export interface UserDTO {
  id: number
  username: string
  nickname: string
  createTime: string
  orderCount: number
}

export const getUserList = (params: { page: number; pageSize: number; keyword?: string }) =>
  request.get<ApiResponse<PageResult<UserDTO>>>("/admin/users", { params })

export const resetUserPassword = (userId: number) =>
  request.put<ApiResponse<void>>(`/admin/users/${userId}/reset-password`)
