import request from "../request";
import type { ApiResponse } from "@/types/api";

export interface ShowtimeData {
	id?: number;
	movieId: number;
	hallId: number;
	showDate: string;
	showTime: string;
	price: number;
	status?: string;
	createTime?: string;
	movieTitle?: string;
	hallName?: string;
}

export const getShowtimeList = (date?: string) => {
	return request.get<ApiResponse<ShowtimeData[]>>("/admin/showtimes", {
		params: date ? { date } : undefined,
	});
};

export const getShowtimeById = (id: number) => {
	return request.get<ApiResponse<ShowtimeData>>(`/admin/showtimes/${id}`);
};

export const createShowtime = (data: {
	movieId: number;
	hallId: number;
	showDate: string;
	showTime: string;
	price: number;
}) => {
	return request.post<ApiResponse<ShowtimeData>>("/admin/showtimes", data);
};

export const updateShowtime = (
	id: number,
	data: {
		movieId: number;
		hallId: number;
		showDate: string;
		showTime: string;
		price: number;
		status?: string;
	}
) => {
	return request.put<ApiResponse<ShowtimeData>>(`/admin/showtimes/${id}`, data);
};

export const deleteShowtime = (id: number) => {
	return request.delete<ApiResponse<string>>(`/admin/showtimes/${id}`);
};
