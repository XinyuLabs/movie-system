package com.movie.system.controller;

import org.springframework.web.bind.annotation.*;
import com.movie.system.service.AuthService;
import com.movie.system.common.Result;
import com.movie.system.dto.response.LoginResponse;
import com.movie.system.dto.request.LoginRequest;
import com.movie.system.dto.request.RegisterRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req,
                                       HttpServletResponse response) {
        return authService.login(req, response);
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest req,
                                          HttpServletResponse response) {
        return authService.register(req, response);
    }

    /**
     * 用户端通过 cookie 恢复 session（读取 token cookie）。
     */
    @GetMapping("/me")
    public Result<AuthService.UserInfo> me(Authentication auth) {
        return authService.me(auth);
    }

    /**
     * 清除认证 cookie（通用退出，会清除 token 和 admin_token）。
     */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletResponse response) {
        return authService.logout(response);
    }
}
