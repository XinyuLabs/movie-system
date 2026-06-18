package com.movie.system.service;

import com.movie.system.dto.response.SeatDTO;
import com.movie.system.entity.Seat;
import com.movie.system.entity.ShowSeat;
import com.movie.system.entity.Showtime;
import com.movie.system.repository.SeatRepository;
import com.movie.system.repository.ShowSeatRepository;
import com.movie.system.repository.ShowtimeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SeatService {

    private static final int LOCK_DURATION_MINUTES = 10;

    private final ShowtimeRepository showtimeRepository;
    private final SeatRepository seatRepository;
    private final ShowSeatRepository showSeatRepository;

    /**
     * 获取某场次的座位图（座位布局 + 每个座位的状态）
     */
    public List<SeatDTO> getSeatMap(Long showtimeId) {
        Objects.requireNonNull(showtimeId, "场次ID不能为空");
        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("场次不存在"));

        // 检查是否已初始化 ShowSeat（防止管理员建场次后还没生成）
        List<ShowSeat> showSeats = showSeatRepository.findByShowtimeId(showtimeId);
        if (showSeats.isEmpty()) {
            showSeats = initShowSeats(showtime);
        }

        // 按 seatId 快速查找状态和 showSeatId
        Map<Long, String> statusMap = showSeats.stream()
                .collect(Collectors.toMap(ShowSeat::getSeatId, ShowSeat::getStatus));
        Map<Long, Long> showSeatIdMap = showSeats.stream()
                .collect(Collectors.toMap(ShowSeat::getSeatId, ShowSeat::getId));

        // 合并 Seat（布局）+ ShowSeat（状态）
        List<Seat> seats = seatRepository.findByHallIdOrderByRowLabelAscColLabelAsc(showtime.getHallId());
        return seats.stream().map(seat -> {
            SeatDTO vo = new SeatDTO();
            vo.setShowSeatId(showSeatIdMap.get(seat.getId()));
            vo.setSeatId(seat.getId());
            vo.setRowLabel(seat.getRowLabel());
            vo.setColLabel(seat.getColLabel());
            vo.setType(seat.getType());
            vo.setStatus(statusMap.getOrDefault(seat.getId(), "UNAVAILABLE"));
            return vo;
        }).toList();
    }

    /**
     * 锁定座位（批量原子操作）
     */
    @Transactional
    public void lockSeats(Long showtimeId, List<Long> seatIds, Long userId) {
        Objects.requireNonNull(showtimeId, "场次ID不能为空");
        Objects.requireNonNull(userId, "用户ID不能为空");

        LocalDateTime now = LocalDateTime.now();
        int updated = showSeatRepository.batchLockAvailable(showtimeId, seatIds, now, userId);
        if (updated != seatIds.size()) {
            throw new IllegalArgumentException("座位已被锁定，请刷新重试");
        }
    }

    /**
     * 释放座位（用户超时主动释放 / 取消订单）
     */
    @Transactional
    public void releaseSeats(Long showtimeId, List<Long> seatIds, Long userId) {
        Objects.requireNonNull(showtimeId, "场次ID不能为空");
        Objects.requireNonNull(userId, "用户ID不能为空");
        for (Long seatId : seatIds) {
            // 原子操作：仅当 status='LOCKED' 且由当前用户锁定时才释放
            showSeatRepository.releaseLocked(showtimeId, seatId, userId);
        }
    }

    /**
     * 定时任务：批量释放所有过期锁定
     */
    @Transactional
    public int releaseExpiredLocks() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(LOCK_DURATION_MINUTES);
        return showSeatRepository.batchReleaseExpired(threshold);
    }

    /**
     * 初始化场次的座位状态（管理员创建场次时自动调用）
     */
    public List<ShowSeat> initShowSeats(Showtime showtime) {
        List<Seat> seats = seatRepository.findByHallIdOrderByRowLabelAscColLabelAsc(showtime.getHallId());
        List<ShowSeat> showSeats = seats.stream().map(seat -> {
            ShowSeat ss = new ShowSeat();
            ss.setShowtimeId(showtime.getId());
            ss.setSeatId(seat.getId());
            // status 由 @PrePersist 默认设为 AVAILABLE
            return ss;
        }).toList();
        return showSeatRepository.saveAll(Objects.requireNonNull(showSeats));
    }
}
