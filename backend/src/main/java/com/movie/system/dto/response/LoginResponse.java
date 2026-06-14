package com.movie.system.dto.response;

import com.movie.system.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor // 全参构造器
public class LoginResponse {

    private String token;
    private User user;
}
