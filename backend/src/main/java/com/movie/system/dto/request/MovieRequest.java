package com.movie.system.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MovieRequest {

    @NotBlank(message = "电影标题不能为空")
    private String title;

    @NotBlank(message = "年份不能为空")
    private String year;

    @NotBlank(message = "导演不能为空")
    private String directors;

    @NotBlank(message = "演员不能为空")
    private String actors;

    @NotBlank(message = "类型不能为空")
    private String genres;

    private String region;

    private String language;

    @NotBlank(message = "上映日期不能为空")
    private String releaseDate;

    @NotBlank(message = "片长不能为空")
    private String runtime;

    private String aka;

    private double rating;

    private Integer votes;

    @NotBlank(message = "简介不能为空")
    private String summary;

    @NotBlank(message = "海报URL不能为空")
    private String posterUrl;

    private String status;
}
