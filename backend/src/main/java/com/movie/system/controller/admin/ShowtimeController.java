package com.movie.system.controller.admin;

import org.springframework.web.bind.annotation.*;
import com.movie.system.service.ShowtimeService;
import com.movie.system.common.Result;
import com.movie.system.dto.request.ShowtimeRequest;
import com.movie.system.dto.response.ShowtimeDTO;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RestController
@RequestMapping("/api/admin/showtimes")
@RequiredArgsConstructor
public class ShowtimeController {

    private final ShowtimeService showtimeService;

    // GET /api/admin/showtimes?date=2026-06-15 — 排片列表（支持按日期筛选）
    @GetMapping
    public Result<List<ShowtimeDTO>> listShowtimes(
            @RequestParam(required = false) String date) {
        List<ShowtimeDTO> list = showtimeService.listAll(date);
        return Result.success(list);
    }

    // GET /api/admin/showtimes/{id} — 单个排片
    @GetMapping("/{id}")
    public Result<ShowtimeDTO> getShowtimeById(@PathVariable Long id) {
        ShowtimeDTO showtime = showtimeService.getById(id);
        if (showtime == null) {
            return Result.badRequest("排片不存在");
        }
        return Result.success(showtime);
    }

    // POST /api/admin/showtimes — 新增排片
    @PostMapping
    public Result<ShowtimeDTO> createShowtime(@RequestBody ShowtimeRequest request) {
        ShowtimeDTO showtime = showtimeService.create(request);
        if (showtime == null) {
            return Result.badRequest("电影或影厅不存在");
        }
        return Result.success(showtime);
    }

    // PUT /api/admin/showtimes/{id} — 编辑排片
    @PutMapping("/{id}")
    public Result<ShowtimeDTO> updateShowtime(@PathVariable Long id, @RequestBody ShowtimeRequest request) {
        ShowtimeDTO showtime = showtimeService.update(id, request);
        if (showtime == null) {
            return Result.badRequest("排片不存在或电影/影厅不存在");
        }
        return Result.success(showtime);
    }

    // DELETE /api/admin/showtimes/{id} — 删除排片
    @DeleteMapping("/{id}")
    public Result<String> deleteShowtime(@PathVariable Long id) {
        boolean deleted = showtimeService.delete(id);
        if (!deleted) {
            return Result.badRequest("排片不存在");
        }
        return Result.success("删除成功");
    }
}
