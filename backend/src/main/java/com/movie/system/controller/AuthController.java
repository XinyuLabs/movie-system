package com.movie.system.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.movie.system.service.AuthService;
import com.movie.system.common.Result;
import com.movie.system.dto.response.LoginResponse;
import com.movie.system.dto.request.LoginRequest;
import com.movie.system.dto.request.RegisterRequest;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController // 这是一个REST控制器，用于处理HTTP请求
@RequestMapping("/api/auth") // 这个控制器处理所有以 /api/auth 开头的请求
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthService authService;

    @PostMapping("/login")
    // @Valid — 按照DTO类中的注解 (@NotBlank或@Size) 规则自动校验请求体，不合法则返回 400
    // @RequestBody — 从 JSON 请求体反序列化，并注入到 LoginRequest 对象中
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req){
        return authService.login(req);
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest req){
        return authService.register(req);
    }
}
