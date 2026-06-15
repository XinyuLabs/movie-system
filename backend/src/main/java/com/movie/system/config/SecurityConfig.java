package com.movie.system.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import com.movie.system.exception.JwtAuthenticationEntryPoint;
import com.movie.system.security.JwtAuthFilter;

@Configuration // 配置类
@EnableWebSecurity // 启用Spring Security
public class SecurityConfig {

    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    public SecurityConfig(JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint) {
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http
                // CORS：允许前端跨域访问
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable()) // 禁用CSRF
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 使用无状态会话管理，即每次请求都需要重新认证
                .authorizeHttpRequests(auth -> auth // 配置请求的权限
                        .requestMatchers("/api/auth/**").permitAll() // 允许所有用户访问注册和登录接口
                        .requestMatchers(HttpMethod.GET, "/api/movies", "/api/movies/top").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/movies/**").permitAll() // 电影列表和Top5公开
                        .requestMatchers("/posters/**").permitAll() // 海报静态资源公开
                        .requestMatchers("/api/admin/**").hasRole("ADMIN") // 管理员接口需要ADMIN角色
                        .anyRequest().authenticated() // 其他请求都需要认证
                )
                .exceptionHandling(ex -> ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*"); // 允许所有来源（开发阶段）
        config.addAllowedMethod("*");        // 允许所有 HTTP 方法
        config.addAllowedHeader("*");        // 允许所有请求头
        config.setAllowCredentials(true);    // 允许携带凭证（cookie/token）
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean // 将方法返回的Bean交给Spring管理
    public PasswordEncoder passwordEncoder() {
        // 使用BCrypt加密密码
        return new BCryptPasswordEncoder();
    }
}
