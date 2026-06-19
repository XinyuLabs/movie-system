package com.movie.system.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import com.movie.system.repository.MovieRepository;
import com.movie.system.dto.request.MovieRequest;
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

    public List<MovieDTO> listAll() {
        return movieRepository.findAllByOrderByCreateTimeDesc()
                .stream().map(Movie::toDTO).toList();
    }

    @Transactional
    public MovieDTO create(MovieRequest request) {
        Movie movie = new Movie();
        movie.setTitle(request.getTitle());
        movie.setYear(request.getYear());
        movie.setDirectors(request.getDirectors());
        movie.setActors(request.getActors());
        movie.setGenres(request.getGenres());
        movie.setRegion(request.getRegion());
        movie.setLanguage(request.getLanguage());
        movie.setReleaseDate(request.getReleaseDate());
        movie.setRuntime(request.getRuntime());
        movie.setAka(request.getAka());
        movie.setRating(request.getRating());
        movie.setVotes(request.getVotes());
        movie.setSummary(request.getSummary());
        movie.setPosterUrl(request.getPosterUrl());
        movie.setStatus(request.getStatus() != null ? request.getStatus() : "SHOWING");
        movieRepository.save(movie);
        return movie.toDTO();
    }

    public MovieDTO update(Long id, MovieRequest request) {
        Objects.requireNonNull(id, "电影ID不能为空");
        Movie movie = movieRepository.findById(id).orElse(null);
        if (movie == null)
            return null;

        movie.setTitle(request.getTitle());
        movie.setYear(request.getYear());
        movie.setDirectors(request.getDirectors());
        movie.setActors(request.getActors());
        movie.setGenres(request.getGenres());
        movie.setRegion(request.getRegion());
        movie.setLanguage(request.getLanguage());
        movie.setReleaseDate(request.getReleaseDate());
        movie.setRuntime(request.getRuntime());
        movie.setAka(request.getAka());
        movie.setRating(request.getRating());
        movie.setVotes(request.getVotes());
        movie.setSummary(request.getSummary());
        movie.setPosterUrl(request.getPosterUrl());
        movie.setStatus(request.getStatus() != null ? request.getStatus() : "SHOWING");
        movieRepository.save(movie);
        return movie.toDTO();
    }

    public boolean delete(Long id) {
        Objects.requireNonNull(id, "电影ID不能为空");
        if (!movieRepository.existsById(id))
            return false;
        movieRepository.deleteById(id);
        return true;
    }
}
