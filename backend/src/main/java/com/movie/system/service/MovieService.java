package com.movie.system.service;

import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.movie.system.repository.MovieRepository;
import com.movie.system.dto.response.MovieDTO;
import com.movie.system.common.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.movie.system.entity.Movie;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class MovieService {

    private final MovieRepository movieRepository;

    public PageResult<MovieDTO> listMovies(int page, int pageSize, String genre, String keyword) {

        // 1. 创建分页对象（page从1开始，Spring从0开始，所以要减1）
        Pageable pageable = PageRequest.of(page - 1, pageSize);

        // 2. 根据参数决定调哪个方法
        Page<Movie> moviePage;
        if (genre != null && !genre.isBlank()) {
            moviePage = movieRepository.findByGenresContaining(genre, pageable);
        } else if (keyword != null && !keyword.isBlank()) {
            moviePage = movieRepository.findByTitleContaining(keyword, pageable);
        } else {
            moviePage = movieRepository.findAll(pageable);
        }

        // 3. 把 Page<Movie> 转成 PageResult<MovieDTO>
        List<MovieDTO> dtoList = moviePage.getContent()
                .stream().map(Movie::toDTO).toList();

        return new PageResult<MovieDTO>(dtoList, moviePage.getTotalElements(), page, pageSize);
    }

    public MovieDTO getById(Long id) {
        Objects.requireNonNull(id, "电影ID不能为空");
        return movieRepository.findById(id).map(Movie::toDTO).orElse(null);
    }

    public List<MovieDTO> getTopRatedMovies() {
        return movieRepository.findTop5ByOrderByRatingDesc()
                .stream().map(Movie::toDTO).toList();
    }
}
