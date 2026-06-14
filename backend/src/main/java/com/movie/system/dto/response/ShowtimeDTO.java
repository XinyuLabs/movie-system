package com.movie.system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ShowtimeDTO {

    private Long id;

    private Long movieId;

    private Long hallId;

    private String showDate;

    private String showTime;

    private Double price;

    private String status;

    private LocalDateTime createTime;

    private String movieTitle;

    private String hallName;
}
