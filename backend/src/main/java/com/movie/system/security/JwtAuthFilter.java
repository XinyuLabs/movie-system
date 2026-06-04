package com.movie.system.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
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
        // 1. 从请求头拿到 Authorization
        String authHeader = request.getHeader("Authorization");

        // 2. 判断有没有且是 Bearer 开头
        if (authHeader != null && authHeader.startsWith("Bearer ")) {

            String token = authHeader.substring(7);

            // 3. 验证 token
            if (jwtUtil.validateToken(token)) {

                String username = jwtUtil.getUsernameFromToken(token);
                String role = jwtUtil.getRoleFromToken(token);

                // Spring Security 里的一个认证令牌
                // 主体是用户名，权限是角色
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        username, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));

                // 把请求的额外信息（客户端 IP、sessionId 等）附到这个认证对象上。
                // 不是必选项，但方便以后审计日志查"谁从哪个 IP 访问的"
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                // 把认证对象放到 Spring Security 的上下文里
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        // 4. 放行（无论有没有 token，都放行；没 token 时 Security 会自动拦截）
        filterChain.doFilter(request, response);
    }
}