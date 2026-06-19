import request from "./request";
import type { ApiResponse } from "@/types/api";
import type { PageResult } from "@/types/api";

export interface ReviewDTO {
  id: number;
  userId: number;
  movieId: number;
  movieTitle: string;
  username: string;
  nickname: string;
  rating: number;
  content: string;
  createTime: string;
}

export interface MovieRatingDTO {
  avgRating: number;
  count: number;
}

export interface CreateReviewRequest {
  rating: number;
  content: string;
}

/** 获取电影评论列表 */
export const getMovieReviews = (
  movieId: number,
  params?: { page?: number; pageSize?: number; sortBy?: string; sortDir?: string }
) => {
  return request.get<ApiResponse<PageResult<ReviewDTO>>>(`/movies/${movieId}/reviews`, { params });
};

/** 获取电影平均评分 */
export const getMovieRating = (movieId: number) => {
  return request.get<ApiResponse<MovieRatingDTO>>(`/movies/${movieId}/rating`);
};

/** 发表/修改评论（UPSERT） */
export const createReview = (movieId: number, data: CreateReviewRequest) => {
  return request.post<ApiResponse<ReviewDTO>>(`/movies/${movieId}/reviews`, data);
};

/** 删除自己的评论 */
export const deleteMyReview = (reviewId: number) => {
  return request.delete<ApiResponse<void>>(`/reviews/${reviewId}`);
};

/** 获取我的所有评论 */
export const getMyReviews = () => {
  return request.get<ApiResponse<ReviewDTO[]>>("/reviews/my");
};

/** 管理员：获取全部评论 */
export const getAdminReviews = (params?: {
  movieTitle?: string;
  page?: number;
  pageSize?: number;
  sortBy?: string;
  sortDir?: string;
}) => {
  return request.get<ApiResponse<PageResult<ReviewDTO>>>("/admin/reviews", { params });
};

/** 管理员：删除评论 */
export const adminDeleteReview = (reviewId: number) => {
  return request.delete<ApiResponse<void>>(`/admin/reviews/${reviewId}`);
};
