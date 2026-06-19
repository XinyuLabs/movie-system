package com.movie.system.controller;

import com.movie.system.common.Result;
import com.movie.system.dto.response.SeatDTO;
import com.movie.system.security.UserPrincipal;
import com.movie.system.service.SeatService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class SeatController {

    private final SeatService seatService;

    /**
     * 获取某场次的座位图
     * GET /api/showtimes/{showtimeId}/seats
     */
    @GetMapping("/api/showtimes/{showtimeId}/seats")
    public Result<List<SeatDTO>> getSeatMap(@PathVariable Long showtimeId) {
        List<SeatDTO> seatMap = seatService.getSeatMap(showtimeId);
        return Result.success(seatMap);
    }

    /**
     * 锁定座位
     * POST /api/seats/lock
     * Body: { "showtimeId": 1, "seatIds": [1,2,3] }
     */
    @PostMapping("/api/seats/lock")
    public Result<Void> lockSeats(@RequestBody LockRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        seatService.lockSeats(request.showtimeId, request.seatIds, user.id());
        return Result.success();
    }

    /**
     * 释放座位（超时 / 取消）
     * POST /api/seats/release
     * Body: { "showtimeId": 1, "seatIds": [1,2,3] }
     */
    @PostMapping("/api/seats/release")
    public Result<Void> releaseSeats(@RequestBody LockRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        seatService.releaseSeats(request.showtimeId, request.seatIds, user.id());
        return Result.success();
    }

    /**
     * 锁定 / 释放 请求体
     */
    static class LockRequest {
        public Long showtimeId;
        public List<Long> seatIds;
    }
}
