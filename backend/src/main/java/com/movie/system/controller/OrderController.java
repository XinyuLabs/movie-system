package com.movie.system.controller;

import com.movie.system.common.Result;
import com.movie.system.dto.response.OrderDTO;
import com.movie.system.security.UserPrincipal;
import com.movie.system.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // ==================== 用户端 ====================

    /**
     * 创建订单（锁定座位 + 生成 PENDING 订单）
     * POST /api/orders/create
     */
    @PostMapping("/api/orders/create")
    public Result<OrderDTO> createOrder(@RequestBody CreateRequest request,
                                        @AuthenticationPrincipal UserPrincipal user) {
        OrderDTO order = orderService.createOrder(user.id(), request.showtimeId, request.seatIds);
        return Result.success(order);
    }

    /**
     * 支付订单
     * POST /api/orders/{id}/pay
     */
    @PostMapping("/api/orders/{id}/pay")
    public Result<OrderService.PayResult> payOrder(@PathVariable Long id,
                                                   @AuthenticationPrincipal UserPrincipal user) {
        OrderService.PayResult result = orderService.payOrder(user.id(), id);
        if (result.isSuccess()) {
            return Result.success(result);
        }
        return Result.error(400, result.message());
    }

    /**
     * 取消订单（仅 PENDING 状态）
     * DELETE /api/orders/{id}
     */
    @DeleteMapping("/api/orders/{id}")
    public Result<OrderDTO> cancelOrder(@PathVariable Long id,
                                        @AuthenticationPrincipal UserPrincipal user) {
        OrderDTO order = orderService.cancelOrder(user.id(), id);
        return Result.success(order);
    }

    /**
     * 我的订单列表
     * GET /api/orders/my
     */
    @GetMapping("/api/orders/my")
    public Result<List<OrderDTO>> getMyOrders(@AuthenticationPrincipal UserPrincipal user) {
        return Result.success(orderService.getMyOrders(user.id()));
    }

    /**
     * 订单详情
     * GET /api/orders/{id}
     */
    @GetMapping("/api/orders/{id}")
    public Result<OrderDTO> getOrderDetail(@PathVariable Long id,
                                           @AuthenticationPrincipal UserPrincipal user) {
        OrderDTO order = orderService.getOrderDetail(user.id(), id);
        return Result.success(order);
    }

    /**
     * 用户申请退款
     * POST /api/orders/{id}/refund-request
     */
    @PostMapping("/api/orders/{id}/refund-request")
    public Result<OrderDTO> requestRefund(@PathVariable Long id,
                                          @AuthenticationPrincipal UserPrincipal user) {
        OrderDTO order = orderService.requestRefund(user.id(), id);
        return Result.success(order);
    }

    static class CreateRequest {
        public Long showtimeId;
        public List<Long> seatIds;
    }
}
