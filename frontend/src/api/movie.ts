import request from "./request";
import type { ApiResponse } from "@/types/api";
import type { PageResult } from "@/types/api";
import type { Movie } from "@/types/movie";

// 列表接口带 params，axios 自动转成 query string
export const getMovies = (params: {
	page: number;
	pageSize: number;
	genre?: string;
	keyword?: string;
}) => {
	return request.get<ApiResponse<PageResult<Movie>>>("/movies", { params });
};

export const getTopMovies = () => {
	return request.get<ApiResponse<Movie[]>>("/movies/top");
};

export const getMovieById = (id: number) => {
	return request.get<ApiResponse<Movie>>(`/movies/${id}`);
};

export interface ShowtimeInfo {
	id: number;
	showDate: string;
	showTime: string;
	hallName: string;
	price: number;
	status: string;
	movieTitle?: string;
}

export const getMovieShowtimes = (movieId: number) => {
	return request.get<ApiResponse<ShowtimeInfo[]>>(`/movies/${movieId}/showtimes`);
};
