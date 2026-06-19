package com.movie.system.service;

import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import com.movie.system.common.Result;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.movie.system.security.JwtUtil;
import com.movie.system.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import com.movie.system.dto.request.LoginRequest;
import com.movie.system.dto.response.LoginResponse;
import com.movie.system.dto.request.RegisterRequest;
import com.movie.system.entity.User;
import com.movie.system.repository.UserRepository;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${app.cookie-secure:false}")
    private boolean cookieSecure;

    // ───── Cookie 常量 ─────
    private static final int COOKIE_MAX_AGE = 24 * 60 * 60; // 24h
    private static final String USER_COOKIE = "token";
    private static final String ADMIN_COOKIE = "admin_token";

    public Result<LoginResponse> login(LoginRequest req, HttpServletResponse response) {
        Optional<User> userOpt = userRepository.findByUsername(req.getUsername());
        if (userOpt.isEmpty()) {
            return Result.badRequest("用户名或密码错误");
        }
        User user = userOpt.get();

        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            return Result.badRequest("用户名或密码错误");
        }

        // token 写入 HttpOnly cookie，响应体不再返回 token（JS 不可读）
        String token = jwtUtil.generateToken(user);
        setAuthCookies(response, token, user.getRole());

        return Result.success(new LoginResponse(user));
    }

    @Transactional
    public Result<LoginResponse> register(RegisterRequest req, HttpServletResponse response) {
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname() != null ? req.getNickname() : req.getUsername());
        user.setRole("USER");

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            return Result.badRequest("用户名已存在");
        }

        String token = jwtUtil.generateToken(user);
        setAuthCookies(response, token, user.getRole());

        return Result.success(new LoginResponse(user));
    }

    /**
     * 从 SecurityContext 中提取当前登录用户信息。
     * 由 /api/auth/me 和 /api/admin/auth/me 调用，返回完整用户信息（含 nickname）。
     */
    public Result<UserInfo> me(Authentication auth) {
        if (auth == null) return Result.unauthorized("未登录");
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        // 从 DB 查完整信息（前端需要 nickname 等字段）
        User user = userRepository.findById(java.util.Objects.requireNonNull(principal.id())).orElse(null);
        if (user == null) return Result.unauthorized("用户不存在");
        return Result.success(new UserInfo(
                user.getId(), user.getUsername(), user.getNickname(), user.getRole()));
    }

    /**
     * 清除认证 cookie。
     */
    public Result<Void> logout(HttpServletResponse response) {
        clearCookie(response, USER_COOKIE);
        clearCookie(response, ADMIN_COOKIE);
        return Result.success();
    }

    // ========== 内部工具 ==========

    private void setAuthCookies(HttpServletResponse response, String token, String role) {
        // 核心原则：用户和管理员用不同 cookie 名，永不互相覆盖。
        // 用户登录 → 只设 token
        // 管理员登录 → 只设 admin_token
        String cookieName = "ADMIN".equals(role) ? ADMIN_COOKIE : USER_COOKIE;
        setCookie(response, cookieName, token);
    }

    private void setCookie(HttpServletResponse response, String name, String value) {
        Cookie cookie = new Cookie(name, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(COOKIE_MAX_AGE);
        cookie.setAttribute("SameSite", "Strict");
        if (cookieSecure) {
            cookie.setSecure(true);
        }
        response.addCookie(cookie);
    }

    private void clearCookie(HttpServletResponse response, String name) {
        Cookie cookie = new Cookie(name, null);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setHttpOnly(true);
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
    }

    /**
     * 返回给前端的用户基本信息（不含密码等敏感字段）。
     */
    public record UserInfo(Long id, String username, String nickname, String role) {
    }
}
