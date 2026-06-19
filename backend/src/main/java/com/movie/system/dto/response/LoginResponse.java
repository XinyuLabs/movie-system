package com.movie.system.dto.response;

import com.movie.system.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录/注册响应体。
 * token 通过 HttpOnly cookie 下发，响应体只返回用户信息，不暴露 token。
 */
@Data
@AllArgsConstructor
public class LoginResponse {

    private User user;
}
