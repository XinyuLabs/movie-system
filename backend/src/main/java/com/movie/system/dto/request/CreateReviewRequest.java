package com.movie.system.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateReviewRequest {
    @NotNull(message = "评分不能为空")
    @Min(value = 0, message = "评分范围为 0-10")
    @Max(value = 10, message = "评分范围为 0-10")
    private Integer rating;

    @NotBlank(message = "评论内容不能为空")
    private String content;
}
