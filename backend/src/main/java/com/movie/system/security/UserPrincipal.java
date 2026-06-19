package com.movie.system.security;

/**
 * 认证主体，由 JwtAuthFilter 设置到 SecurityContext。
 * 替代直接传 username 字符串，方便 Controller 通过 @AuthenticationPrincipal 获取用户信息。
 */
public record UserPrincipal(Long id, String username, String role) {
}
