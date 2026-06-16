package com.movie.system.controller;

import com.movie.system.common.Result;
import com.movie.system.dto.response.SeatDTO;
import com.movie.system.security.JwtUtil;
import com.movie.system.service.SeatService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class SeatController {

    private final SeatService seatService;
    private final JwtUtil jwtUtil;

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
    public Result<Long> lockSeats(@RequestBody LockRequest request,
            HttpServletRequest httpRequest) {
        Long userId = getCurrentUserId(httpRequest);
        LocalDateTime expiresAt = seatService.lockSeats(request.showtimeId, request.seatIds, userId);
        long epochMillis = expiresAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return Result.success(epochMillis);
    }

    /**
     * 释放座位（超时 / 取消）
     * POST /api/seats/release
     * Body: { "showtimeId": 1, "seatIds": [1,2,3] }
     */
    @PostMapping("/api/seats/release")
    public Result<Void> releaseSeats(@RequestBody LockRequest request) {
        seatService.releaseSeats(request.showtimeId, request.seatIds);
        return Result.success();
    }

    /**
     * 从 JWT 中提取当前用户 ID
     */
    private Long getCurrentUserId(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtUtil.getUserIdFromToken(token);
        }
        throw new IllegalArgumentException("未登录");
    }

    /**
     * 锁定 / 释放 请求体
     */
    static class LockRequest {
        public Long showtimeId;
        public List<Long> seatIds;
    }
}
