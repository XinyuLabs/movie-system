import request from './request'
import type { ApiResponse } from '@/types/api'

export const updateProfile = (data: { nickname: string }) =>
  request.put<ApiResponse<void>>("/user/profile", data)

export const changePassword = (data: { oldPassword: string; newPassword: string; confirmPassword: string }) =>
  request.put<ApiResponse<void>>("/user/password", data)
