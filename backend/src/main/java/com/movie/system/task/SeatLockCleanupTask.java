package com.movie.system.task;

import com.movie.system.service.OrderService;
import com.movie.system.service.SeatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeatLockCleanupTask {

    private final SeatService seatService;
    private final OrderService orderService;

    /**
     * 每 30 秒执行一次：
     * 1. 释放过期的座位锁定（LOCKED → AVAILABLE）
     * 2. 取消超时的 PENDING 订单
     * 3. 标记场次已结束的 PAID 订单为 COMPLETED
     */
    @Scheduled(fixedRate = 30000)
    public void cleanup() {
        // 1. 释放过期 LOCKED 座位
        int released = seatService.releaseExpiredLocks();
        if (released > 0) {
            log.info("定时清理：释放了 {} 个过期锁定座位", released);
        }

        // 2. 取消超时 PENDING 订单（关联已释放的座位）
        int cancelled = orderService.cancelExpiredOrders();
        if (cancelled > 0) {
            log.info("定时清理：取消了 {} 个超时订单", cancelled);
        }

        // 3. 标记场次已结束的 PAID 订单为 COMPLETED
        int completed = orderService.completeExpiredOrders();
        if (completed > 0) {
            log.info("定时清理：标记了 {} 个订单为 COMPLETED", completed);
        }
    }
}
