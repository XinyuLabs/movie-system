package com.movie.system.controller;

import org.springframework.web.bind.annotation.*;
import com.movie.system.service.MovieService;
import com.movie.system.service.ShowtimeService;
import com.movie.system.common.Result;
import com.movie.system.dto.response.MovieDTO;
import com.movie.system.dto.response.ShowtimeDTO;
import lombok.RequiredArgsConstructor;
import com.movie.system.common.PageResult;
import java.util.List;

@RestController
@RequestMapping("/api/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;
    private final ShowtimeService showtimeService;

    // 公开：电影列表（支持分页、分类筛选、搜索）
    // GET /api/movies?page=1&pageSize=10&genre=剧情&keyword=肖申克
    @GetMapping
    public Result<PageResult<MovieDTO>> listMovies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String keyword) {

        PageResult<MovieDTO> result = movieService.listMovies(page, pageSize, genre, keyword);
        return Result.success(result); // 编译器通过方法签名和参数类型自动推断
    }

    // 公开：某电影的所有场次
    // GET /api/movies/{movieId}/showtimes
    @GetMapping("/{movieId}/showtimes")
    public Result<List<ShowtimeDTO>> getShowtimes(@PathVariable Long movieId) {
        List<ShowtimeDTO> list = showtimeService.getByMovieId(movieId);
        return Result.success(list);
    }

    // 公开：Top5 评分最高电影
    // GET /api/movies/top
    @GetMapping("/top")
    public Result<List<MovieDTO>> getTopRatedMovies() {
        List<MovieDTO> list = movieService.getTopRatedMovies();
        return Result.success(list);
    }

    // 登录后可查看电影详情
    // GET /api/movies/{id}
    @GetMapping("/{id}")
    public Result<MovieDTO> getMovieById(@PathVariable Long id) {
        MovieDTO movie = movieService.getById(id);
        if (movie == null) {
            return Result.badRequest("电影不存在");
        }
        return Result.success(movie);
    }
}