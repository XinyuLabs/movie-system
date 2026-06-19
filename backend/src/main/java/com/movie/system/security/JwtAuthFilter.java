package com.movie.system.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.lang.NonNull;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        // 1. 从 cookie 读取 token
        //    /api/admin/* 路径 → 读 admin_token cookie
        //    其他路径 → 读 token cookie
        String token = extractTokenFromCookie(request);

        // 2. 验证 token
        if (token != null && jwtUtil.validateToken(token)) {
            Long userId = jwtUtil.getUserIdFromToken(token);
            String username = jwtUtil.getUsernameFromToken(token);
            String role = jwtUtil.getRoleFromToken(token);

            // 使用 UserPrincipal 作为主体，方便 Controller 通过 @AuthenticationPrincipal 获取
            UserPrincipal principal = new UserPrincipal(userId, username, role);

            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));

            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        // 3. 放行（没 token 时 Security 会自动拦截）
        filterChain.doFilter(request, response);
    }

    /**
     * 从 cookie 中提取 JWT token，根据请求路径选择对应的 cookie 名。
     */
    private String extractTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;

        String path = request.getRequestURI();
        String cookieName = path.startsWith("/api/admin/") ? "admin_token" : "token";

        for (Cookie c : cookies) {
            if (cookieName.equals(c.getName())) {
                String val = c.getValue();
                return val != null && !val.isEmpty() ? val : null;
            }
        }
        return null;
    }
}