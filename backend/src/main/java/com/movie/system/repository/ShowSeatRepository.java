package com.movie.system.repository;

import com.movie.system.entity.ShowSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {

        List<ShowSeat> findByShowtimeId(Long showtimeId);

        List<ShowSeat> findByShowtimeIdAndSeatIdIn(Long showtimeId, Collection<Long> seatIds);

        /** 原子锁定：只在座位为 AVAILABLE 时才更新为 LOCKED */
        @Modifying
        @Query("UPDATE ShowSeat s SET s.status = 'LOCKED', s.lockedAt = :now, s.lockedBy = :userId " +
                        "WHERE s.showtimeId = :showtimeId AND s.seatId = :seatId AND s.status = 'AVAILABLE'")
        int lockAvailable(@Param("showtimeId") Long showtimeId, @Param("seatId") Long seatId,
                        @Param("now") LocalDateTime now, @Param("userId") Long userId);

        /** 原子释放：仅当座位为 LOCKED 且由当前用户锁定时才更新为 AVAILABLE */
        @Modifying
        @Query("UPDATE ShowSeat s SET s.status = 'AVAILABLE', s.lockedAt = NULL, s.lockedBy = NULL " +
                        "WHERE s.showtimeId = :showtimeId AND s.seatId = :seatId AND s.status = 'LOCKED' AND s.lockedBy = :userId")
        int releaseLocked(@Param("showtimeId") Long showtimeId, @Param("seatId") Long seatId,
                        @Param("userId") Long userId);

        /** 原子确认支付：仅当座位为 LOCKED 且由当前用户锁定时才更新为 SOLD */
        @Modifying
        @Query("UPDATE ShowSeat s SET s.status = 'SOLD', s.lockedAt = NULL, s.lockedBy = NULL " +
                        "WHERE s.showtimeId = :showtimeId AND s.seatId = :seatId AND s.status = 'LOCKED' AND s.lockedBy = :userId")
        int markSold(@Param("showtimeId") Long showtimeId, @Param("seatId") Long seatId,
                        @Param("userId") Long userId);

        @Modifying
        @Query("UPDATE ShowSeat s SET s.status = 'AVAILABLE', s.lockedAt = NULL, s.lockedBy = NULL " +
                        "WHERE s.status = 'LOCKED' AND s.lockedAt < :time")
        int batchReleaseExpired(@Param("time") LocalDateTime time);

        /** 批量原子锁定：只在所有座位均为 AVAILABLE 时才更新为 LOCKED */
        @Modifying
        @Query("UPDATE ShowSeat s SET s.status = 'LOCKED', s.lockedAt = :now, s.lockedBy = :userId " +
                        "WHERE s.showtimeId = :showtimeId AND s.seatId IN :seatIds AND s.status = 'AVAILABLE'")
        int batchLockAvailable(@Param("showtimeId") Long showtimeId, @Param("seatIds") Collection<Long> seatIds,
                        @Param("now") LocalDateTime now, @Param("userId") Long userId);

        /** 批量确认支付：原子地将一批座位的状态从 LOCKED 改为 SOLD */
        @Modifying
        @Query("UPDATE ShowSeat s SET s.status = 'SOLD', s.lockedAt = NULL, s.lockedBy = NULL " +
                        "WHERE s.showtimeId = :showtimeId AND s.seatId IN :seatIds AND s.status = 'LOCKED' AND s.lockedBy = :userId")
        int batchMarkSold(@Param("showtimeId") Long showtimeId, @Param("seatIds") Collection<Long> seatIds,
                        @Param("userId") Long userId);

        /** 批量释放已售座位（管理员退款） */
        @Modifying
        @Query("UPDATE ShowSeat s SET s.status = 'AVAILABLE' " +
                        "WHERE s.showtimeId = :showtimeId AND s.seatId IN :seatIds AND s.status = 'SOLD'")
        int batchReleaseSold(@Param("showtimeId") Long showtimeId, @Param("seatIds") Collection<Long> seatIds);

        /** 查询所有过期锁定座位的 ShowSeat ID（用于联动取消订单） */
        @Query("SELECT s.id FROM ShowSeat s WHERE s.status = 'LOCKED' AND s.lockedAt < :time")
        List<Long> findExpiredShowSeatIds(@Param("time") LocalDateTime time);

        /** 删除某场次的所有座位记录 */
        @Modifying
        @Query("DELETE FROM ShowSeat s WHERE s.showtimeId = :showtimeId")
        int deleteByShowtimeId(@Param("showtimeId") Long showtimeId);
}
