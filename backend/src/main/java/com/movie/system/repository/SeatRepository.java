package com.movie.system.repository;

import com.movie.system.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByHallIdOrderByRowLabelAscColLabelAsc(Long hallId);

    Optional<Seat> findByHallIdAndRowLabelAndColLabel(Long hallId, String rowLabel, String colLabel);
}
