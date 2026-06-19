import request from "./request";
import type { ApiResponse } from "@/types/api";

export interface OrderDTO {
  id: number;
  orderNo: string;
  userId: number;
  showtimeId: number;
  movieId: number;
  totalPrice: number;
  status: "PENDING" | "PAID" | "COMPLETED" | "REFUNDING" | "CANCELLED";
	paidAt: string | null;
	remark: string | null;
	createTime: string;
	movieTitle: string;
	hallName: string;
	showDate: string;
	showTime: string;
	seats: string[];
	remainingSeconds: number;
}

export interface PayResult {
	success: boolean;
	message: string;
}

/** 创建订单（锁定座位 + 生成 PENDING 订单） */
export const createOrder = (showtimeId: number, seatIds: number[]) => {
	return request.post<ApiResponse<OrderDTO>>("/orders/create", {
		showtimeId,
		seatIds,
	});
};

/** 支付订单 */
export const payOrder = (orderId: number) => {
	return request.post<ApiResponse<PayResult>>(`/orders/${orderId}/pay`);
};

/** 取消订单（仅 PENDING） */
export const cancelOrder = (orderId: number) => {
	return request.delete<ApiResponse<OrderDTO>>(`/orders/${orderId}`);
};

/** 我的订单列表 */
export const getMyOrders = () => {
	return request.get<ApiResponse<OrderDTO[]>>("/orders/my");
};

/** 订单详情 */
export const getOrderDetail = (orderId: number) => {
	return request.get<ApiResponse<OrderDTO>>(`/orders/${orderId}`);
};

/** 管理员：所有订单 */
export const getAdminOrders = () => {
	return request.get<ApiResponse<OrderDTO[]>>("/admin/orders");
};

/** 用户申请退款 */
export const requestRefund = (orderId: number) => {
	return request.post<ApiResponse<OrderDTO>>(`/orders/${orderId}/refund-request`);
};

/** 管理员：退款（同意） */
export const adminRefund = (orderId: number) => {
	return request.post<ApiResponse<OrderDTO>>(
		`/admin/orders/${orderId}/refund`,
	);
};

/** 管理员：拒绝退款 */
export const adminRejectRefund = (orderId: number) => {
	return request.post<ApiResponse<OrderDTO>>(
		`/admin/orders/${orderId}/reject-refund`,
	);
};
