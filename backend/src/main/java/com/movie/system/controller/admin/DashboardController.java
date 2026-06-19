package com.movie.system.controller.admin;

import com.movie.system.common.Result;
import com.movie.system.dto.response.DashboardDTO;
import com.movie.system.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("adminDashboardController")
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public Result<DashboardDTO> getDashboard() {
        return Result.success(dashboardService.getDashboard());
    }
}
