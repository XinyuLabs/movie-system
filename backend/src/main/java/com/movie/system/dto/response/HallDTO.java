package com.movie.system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class HallDTO {

    private Long id;

    private String name;

    private Integer rows;

    private Integer cols;

    private String seatMap;

    private String status;

    private LocalDateTime createTime;
}
