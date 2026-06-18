package com.movie.system.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import com.movie.system.repository.ShowtimeRepository;
import com.movie.system.repository.MovieRepository;
import com.movie.system.repository.HallRepository;
import com.movie.system.repository.ShowSeatRepository;
import com.movie.system.dto.request.ShowtimeRequest;
import com.movie.system.dto.response.ShowtimeDTO;
import com.movie.system.entity.Showtime;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShowtimeService {

    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;
    private final HallRepository hallRepository;
    private final ShowSeatRepository showSeatRepository;
    private final SeatService seatService;

    public List<ShowtimeDTO> getByMovieId(Long movieId) {
        Objects.requireNonNull(movieId, "电影ID不能为空");
        return showtimeRepository.findByMovieId(movieId)
                .stream().map(this::attachNames).toList();
    }

    public List<ShowtimeDTO> listAll(String date) {
        List<Showtime> list;
        if (date != null && !date.isBlank()) {
            list = showtimeRepository.findByShowDateOrderByShowTime(date);
        } else {
            list = showtimeRepository.findAllByOrderByShowDateDescShowTimeDesc();
        }
        return list.stream().map(this::attachNames).toList();
    }

    public ShowtimeDTO getById(Long id) {
        Objects.requireNonNull(id, "场次ID不能为空");
        return showtimeRepository.findById(id)
                .map(this::attachNames)
                .orElse(null);
    }

    @Transactional
    public ShowtimeDTO create(ShowtimeRequest request) {
        if (!movieRepository.existsById(request.getMovieId())) {
            return null;
        }
        if (!hallRepository.existsById(request.getHallId())) {
            return null;
        }

        Showtime showtime = new Showtime();
        showtime.setMovieId(request.getMovieId());
        showtime.setHallId(request.getHallId());
        showtime.setShowDate(request.getShowDate());
        showtime.setShowTime(request.getShowTime());
        showtime.setPrice(request.getPrice());
        showtime.setStatus(request.getStatus() != null ? request.getStatus() : "SHOWING");
        showtimeRepository.save(showtime);

        // 自动生成该场次的所有座位状态
        seatService.initShowSeats(showtime);

        return attachNames(showtime);
    }

    public ShowtimeDTO update(Long id, ShowtimeRequest request) {
        Objects.requireNonNull(id, "场次ID不能为空");
        Showtime showtime = showtimeRepository.findById(id).orElse(null);
        if (showtime == null)
            return null;

        if (!movieRepository.existsById(request.getMovieId())) {
            return null;
        }
        if (!hallRepository.existsById(request.getHallId())) {
            return null;
        }

        showtime.setMovieId(request.getMovieId());
        showtime.setHallId(request.getHallId());
        showtime.setShowDate(request.getShowDate());
        showtime.setShowTime(request.getShowTime());
        showtime.setPrice(request.getPrice());
        showtime.setStatus(request.getStatus() != null ? request.getStatus() : "SHOWING");
        showtimeRepository.save(showtime);
        return attachNames(showtime);
    }

    @Transactional
    public boolean delete(Long id) {
        Objects.requireNonNull(id, "场次ID不能为空");
        if (!showtimeRepository.existsById(id))
            return false;
        // 先清理该场次的座位记录，避免孤儿数据
        showSeatRepository.deleteByShowtimeId(id);
        showtimeRepository.deleteById(id);
        return true;
    }

    private ShowtimeDTO attachNames(Showtime showtime) {
        ShowtimeDTO dto = showtime.toDTO();
        Long movieId = showtime.getMovieId();
        Long hallId = showtime.getHallId();
        if (movieId != null) {
            movieRepository.findById(movieId)
                    .ifPresent(movie -> dto.setMovieTitle(movie.getTitle()));
        }
        if (hallId != null) {
            hallRepository.findById(hallId)
                    .ifPresent(hall -> dto.setHallName(hall.getName()));
        }
        return dto;
    }
}
