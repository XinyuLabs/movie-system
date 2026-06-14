package com.movie.system.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class HallRequest {

    @NotBlank(message = "影厅名称不能为空")
    private String name;

    @Min(value = 1, message = "行数不能为空")
    private int rows;

    @Min(value = 1, message = "列数不能为空")
    private int cols;

    private String seatMap;

    private String status;
}
