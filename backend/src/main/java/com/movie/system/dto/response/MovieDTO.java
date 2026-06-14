package com.movie.system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MovieDTO {

    private Long id;

    private String title;

    private String year;

    private String directors;

    private String actors;

    private String genres;

    private String region;

    private String language;

    private String releaseDate;

    private String runtime;

    private String aka;

    private double rating;

    private Integer votes;

    private String summary;

    private String posterUrl;

    private String status;
}
