package com.movie.system.controller;

import com.movie.system.common.Result;
import com.movie.system.dto.response.OrderDTO;
import com.movie.system.security.JwtUtil;
import com.movie.system.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final JwtUtil jwtUtil;

    // ==================== 用户端 ====================

    /**
     * 创建订单（锁定座位 + 生成 PENDING 订单）
     * POST /api/orders/create
     * Body: { "showtimeId": 1, "seatIds": [1,2,3] }
     */
    @PostMapping("/api/orders/create")
    public Result<OrderDTO> createOrder(@RequestBody CreateRequest request,
                                         HttpServletRequest httpRequest) {
        Long userId = getCurrentUserId(httpRequest);
        OrderDTO order = orderService.createOrder(userId, request.showtimeId, request.seatIds);
        return Result.success(order);
    }

    /**
     * 支付订单
     * POST /api/orders/{id}/pay
     */
    @PostMapping("/api/orders/{id}/pay")
    public Result<OrderService.PayResult> payOrder(@PathVariable Long id,
                                                     HttpServletRequest httpRequest) {
        Long userId = getCurrentUserId(httpRequest);
        OrderService.PayResult result = orderService.payOrder(userId, id);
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
                                         HttpServletRequest httpRequest) {
        Long userId = getCurrentUserId(httpRequest);
        OrderDTO order = orderService.cancelOrder(userId, id);
        return Result.success(order);
    }

    /**
     * 我的订单列表
     * GET /api/orders/my
     */
    @GetMapping("/api/orders/my")
    public Result<List<OrderDTO>> getMyOrders(HttpServletRequest httpRequest) {
        Long userId = getCurrentUserId(httpRequest);
        return Result.success(orderService.getMyOrders(userId));
    }

    /**
     * 订单详情
     * GET /api/orders/{id}
     */
    @GetMapping("/api/orders/{id}")
    public Result<OrderDTO> getOrderDetail(@PathVariable Long id,
                                            HttpServletRequest httpRequest) {
        Long userId = getCurrentUserId(httpRequest);
        OrderDTO order = orderService.getOrderDetail(userId, id);
        return Result.success(order);
    }

    // ==================== 用户端 ====================

    /**
     * 用户申请退款
     * POST /api/orders/{id}/refund-request
     */
    @PostMapping("/api/orders/{id}/refund-request")
    public Result<OrderDTO> requestRefund(@PathVariable Long id,
                                           HttpServletRequest httpRequest) {
        Long userId = getCurrentUserId(httpRequest);
        OrderDTO order = orderService.requestRefund(userId, id);
        return Result.success(order);
    }

    // ==================== 管理端 ====================

    /**
     * 管理员：所有订单列表
     * GET /api/admin/orders
     */
    @GetMapping("/api/admin/orders")
    public Result<List<OrderDTO>> getAdminOrders() {
        return Result.success(orderService.getAdminOrders());
    }

    /**
     * 管理员：退款（取消 PAID / REFUNDING 订单 + 释放座位）
     * POST /api/admin/orders/{id}/refund
     */
    @PostMapping("/api/admin/orders/{id}/refund")
    public Result<OrderDTO> adminRefund(@PathVariable Long id) {
        OrderDTO order = orderService.adminRefund(id);
        return Result.success(order);
    }

    /**
     * 管理员：拒绝退款（REFUNDING → PAID）
     * POST /api/admin/orders/{id}/reject-refund
     */
    @PostMapping("/api/admin/orders/{id}/reject-refund")
    public Result<OrderDTO> rejectRefund(@PathVariable Long id) {
        OrderDTO order = orderService.rejectRefund(id);
        return Result.success(order);
    }

    // ==================== 通用 ====================

    private Long getCurrentUserId(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtUtil.getUserIdFromToken(token);
        }
        throw new IllegalArgumentException("未登录");
    }

    static class CreateRequest {
        public Long showtimeId;
        public List<Long> seatIds;
    }
}
