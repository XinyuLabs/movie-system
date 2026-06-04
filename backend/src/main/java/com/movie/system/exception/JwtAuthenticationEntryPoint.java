package com.movie.system.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.system.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 未认证（无有效token）时的统一返回处理。
 * 替换 Spring Security 默认的 403 页面，返回 JSON {code:401, message:"未登录或token无效"}
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setContentType("application/json;charset=utf-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        Result<?> result = Result.unauthorized("未登录或token无效");
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
