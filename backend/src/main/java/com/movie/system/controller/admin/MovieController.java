package com.movie.system.controller.admin;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.movie.system.service.MovieService;
import com.movie.system.common.Result;
import com.movie.system.dto.request.MovieRequest;
import com.movie.system.dto.response.MovieDTO;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RestController("adminMovieController")
@RequestMapping("/api/admin/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;

    // GET /api/admin/movies — 电影列表
    @GetMapping
    public Result<List<MovieDTO>> listMovies() {
        List<MovieDTO> list = movieService.listAll();
        return Result.success(list);
    }

    // GET /api/admin/movies/{id} — 单个电影
    @GetMapping("/{id}")
    public Result<MovieDTO> getMovieById(@PathVariable Long id) {
        MovieDTO movie = movieService.getById(id);
        if (movie == null) {
            return Result.badRequest("电影不存在");
        }
        return Result.success(movie);
    }

    // POST /api/admin/movies — 新增电影
    @PostMapping
    public Result<MovieDTO> createMovie(@Valid @RequestBody MovieRequest request) {
        MovieDTO movie = movieService.create(request);
        return Result.success(movie);
    }

    // PUT /api/admin/movies/{id} — 编辑电影
    @PutMapping("/{id}")
    public Result<MovieDTO> updateMovie(@PathVariable Long id, @Valid @RequestBody MovieRequest request) {
        MovieDTO movie = movieService.update(id, request);
        if (movie == null) {
            return Result.badRequest("电影不存在");
        }
        return Result.success(movie);
    }

    // DELETE /api/admin/movies/{id} — 删除电影
    @DeleteMapping("/{id}")
    public Result<String> deleteMovie(@PathVariable Long id) {
        boolean deleted = movieService.delete(id);
        if (!deleted) {
            return Result.badRequest("电影不存在");
        }
        return Result.success("删除成功");
    }
}
