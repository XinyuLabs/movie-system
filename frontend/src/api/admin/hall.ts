import request from "../request";
import type { ApiResponse } from "@/types/api";

export interface HallData {
  id?: number;
  name: string;
  rows: number;
  cols: number;
  seatMap?: string;
  status?: string;
  createTime?: string;
}

export const getHallList = () => {
  return request.get<ApiResponse<HallData[]>>("/admin/halls");
};

export const getHallById = (id: number) => {
  return request.get<ApiResponse<HallData>>(`/admin/halls/${id}`);
};

export const createHall = (data: { name: string; rows: number; cols: number }) => {
  return request.post<ApiResponse<HallData>>("/admin/halls", data);
};

export const updateHall = (id: number, data: { name: string; rows: number; cols: number; status?: string }) => {
  return request.put<ApiResponse<HallData>>(`/admin/halls/${id}`, data);
};

export const deleteHall = (id: number) => {
  return request.delete<ApiResponse<string>>(`/admin/halls/${id}`);
};
