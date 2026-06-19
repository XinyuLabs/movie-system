import request from "./request";
import type { ApiResponse } from "@/types/api";

// 定义登录请求参数类型
export interface LoginData {
  username: string;
  password: string;
}

// 定义注册请求参数类型
export interface RegisterData {
  username: string;
  password: string;
  nickname?: string; // 可选字段，默认为username
}

// 定义返回用户信息类型
export interface UserInfo {
  id: number;
  username: string;
  nickname: string;
  role: 'USER' | 'ADMIN';
}

// 定义登录注册成功后的返回类型
// token 通过 HttpOnly cookie 下发，响应体只含用户信息
export interface LoginResult {
  user: UserInfo;
}

export const loginApi = (data: LoginData) => {
  return request.post<ApiResponse<LoginResult>>("auth/login", data)
}

export const registerApi = (data: RegisterData) => {
  return request.post<ApiResponse<LoginResult>>("auth/register", data)
}