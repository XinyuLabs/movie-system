package com.movie.system.controller.admin;

import com.movie.system.common.Result;
import com.movie.system.dto.response.OrderDTO;
import com.movie.system.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController("adminOrderController")
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // GET /api/admin/orders — 所有订单列表
    @GetMapping
    public Result<List<OrderDTO>> listOrders() {
        return Result.success(orderService.getAdminOrders());
    }

    // POST /api/admin/orders/{id}/refund — 管理员退款
    @PostMapping("/{id}/refund")
    public Result<OrderDTO> refundOrder(@PathVariable Long id) {
        OrderDTO order = orderService.adminRefund(id);
        return Result.success(order);
    }

    // POST /api/admin/orders/{id}/reject-refund — 管理员拒绝退款
    @PostMapping("/{id}/reject-refund")
    public Result<OrderDTO> rejectRefund(@PathVariable Long id) {
        OrderDTO order = orderService.rejectRefund(id);
        return Result.success(order);
    }
}
