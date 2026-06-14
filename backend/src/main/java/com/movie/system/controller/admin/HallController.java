package com.movie.system.controller.admin;

import org.springframework.web.bind.annotation.*;
import com.movie.system.service.HallService;
import com.movie.system.common.Result;
import com.movie.system.dto.request.HallRequest;
import com.movie.system.dto.response.HallDTO;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RestController
@RequestMapping("/api/admin/halls")
@RequiredArgsConstructor
public class HallController {

    private final HallService hallService;

    // GET /api/admin/halls — 影厅列表
    @GetMapping
    public Result<List<HallDTO>> listHalls() {
        List<HallDTO> list = hallService.listAll();
        return Result.success(list);
    }

    // GET /api/admin/halls/{id} — 单个影厅
    @GetMapping("/{id}")
    public Result<HallDTO> getHallById(@PathVariable Long id) {
        HallDTO hall = hallService.getById(id);
        if (hall == null) {
            return Result.badRequest("影厅不存在");
        }
        return Result.success(hall);
    }

    // POST /api/admin/halls — 新增影厅
    @PostMapping
    public Result<HallDTO> createHall(@RequestBody HallRequest request) {
        HallDTO hall = hallService.create(request);
        return Result.success(hall);
    }

    // PUT /api/admin/halls/{id} — 编辑影厅
    @PutMapping("/{id}")
    public Result<HallDTO> updateHall(@PathVariable Long id, @RequestBody HallRequest request) {
        HallDTO hall = hallService.update(id, request);
        if (hall == null) {
            return Result.badRequest("影厅不存在");
        }
        return Result.success(hall);
    }

    // DELETE /api/admin/halls/{id} — 删除影厅
    @DeleteMapping("/{id}")
    public Result<String> deleteHall(@PathVariable Long id) {
        boolean deleted = hallService.delete(id);
        if (!deleted) {
            return Result.badRequest("影厅不存在");
        }
        return Result.success("删除成功");
    }
}
