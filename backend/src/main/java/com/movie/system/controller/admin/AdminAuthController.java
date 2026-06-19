package com.movie.system.controller.admin;

import com.movie.system.common.Result;
import com.movie.system.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 session 恢复。
 * JwtAuthFilter 会读取 admin_token cookie，路径 /api/admin/auth/me 匹配 /api/admin/* 前缀。
 */
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AuthService authService;

    /**
     * 管理端通过 admin_token cookie 恢复 session。
     */
    @GetMapping("/me")
    public Result<AuthService.UserInfo> me(Authentication auth) {
        return authService.me(auth);
    }
}
