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


