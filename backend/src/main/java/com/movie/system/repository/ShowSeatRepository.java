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

    @Modifying
    @Query("UPDATE ShowSeat s SET s.status = 'AVAILABLE', s.lockedAt = NULL, s.lockedBy = NULL " +
            "WHERE s.status = 'LOCKED' AND s.lockedAt < :time")
    int batchReleaseExpired(@Param("time") LocalDateTime time);
}
