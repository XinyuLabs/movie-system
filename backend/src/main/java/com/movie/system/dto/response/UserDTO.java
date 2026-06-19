package com.movie.system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class UserDTO {
    private Long id;
    private String username;
    private String nickname;
    private String role;
    private LocalDateTime createTime;
    private long orderCount;  // COMPLETED order count
}
