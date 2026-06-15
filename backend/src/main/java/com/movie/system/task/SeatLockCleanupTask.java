package com.movie.system.task;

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

    /**
     * 每 30 秒清理一次过期的座位锁定
     */
    @Scheduled(fixedRate = 30000)
    public void releaseExpiredLocks() {
        int released = seatService.releaseExpiredLocks();
        if (released > 0) {
            log.info("定时清理：释放了 {} 个过期锁定座位", released);
        }
    }
}
