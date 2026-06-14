package com.movie.system.repository;

import com.movie.system.entity.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    List<Showtime> findByShowDateOrderByShowTime(String showDate);

    List<Showtime> findByMovieId(Long movieId);

    List<Showtime> findAllByOrderByShowDateDescShowTimeDesc();
}
