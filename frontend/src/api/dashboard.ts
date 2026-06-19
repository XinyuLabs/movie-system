import request from './request'
import type { ApiResponse } from '@/types/api'

export interface DashboardDTO {
  kpi: {
    totalRevenue: number
    totalOrders: number
    totalUsers: number
    avgRating: number
  }
  revenueTrend: Array<{ date: string; value: number }>
  orderTrend: Array<{ date: string; value: number }>
  ratingDistribution: Array<{ rating: number; count: number }>
  boxOfficeTop10: Array<{ movieId: number; movieTitle: string; revenue: number }>
  topRated5: Array<{ movieId: number; movieTitle: string; avgRating: number; count: number }>
}

export const getDashboard = () =>
  request.get<ApiResponse<DashboardDTO>>("/admin/dashboard")
