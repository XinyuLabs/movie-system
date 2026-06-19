import request from "../request";
import type { ApiResponse } from "@/types/api";

export interface MovieData {
  id?: number;
  title: string;
  year?: number;
  directors?: string;
  actors?: string;
  genres?: string;
  region?: string;
  language?: string;
  releaseDate?: string;
  runtime?: number;
  aka?: string;
  rating?: number;
  votes?: number;
  summary?: string;
  posterUrl?: string;
  status?: string;
  createTime?: string;
}

export const getMovieList = () => {
  return request.get<ApiResponse<MovieData[]>>("/admin/movies");
};

export const createMovie = (data: Partial<MovieData>) => {
  return request.post<ApiResponse<MovieData>>("/admin/movies", data);
};

export const updateMovie = (id: number, data: Partial<MovieData>) => {
  return request.put<ApiResponse<MovieData>>(`/admin/movies/${id}`, data);
};

export const deleteMovie = (id: number) => {
  return request.delete<ApiResponse<string>>(`/admin/movies/${id}`);
};
