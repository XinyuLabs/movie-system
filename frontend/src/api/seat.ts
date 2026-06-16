import request from "./request";
import type { ApiResponse } from "@/types/api";

export interface SeatDTO {
	showSeatId: number;
	seatId: number;
	rowLabel: string;
	colLabel: string;
	type: string;
	status: string;
}

export const getSeatMap = (showtimeId: number) => {
	return request.get<ApiResponse<SeatDTO[]>>(`/showtimes/${showtimeId}/seats`);
};

export const lockSeats = (showtimeId: number, seatIds: number[]) => {
	return request.post<ApiResponse<number>>(`/seats/lock`, {
		showtimeId,
		seatIds,
	});
};

export const releaseSeats = (showtimeId: number, seatIds: number[]) => {
	return request.post<ApiResponse<void>>(`/seats/release`, {
		showtimeId,
		seatIds,
	});
};
