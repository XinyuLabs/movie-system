package com.movie.system.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ShowtimeRequest {

    @Min(value = 1, message = "电影不能为空")
    private long movieId;

    @Min(value = 1, message = "影厅不能为空")
    private long hallId;

    @NotBlank(message = "放映日期不能为空")
    private String showDate;

    @NotBlank(message = "放映时间不能为空")
    private String showTime;

    @NotNull(message = "票价不能为空")
    private Double price;

    private String status;
}
