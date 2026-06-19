package com.movie.system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieRatingDTO {
    private double avgRating;  // average rating 0.0-10.0
    private long count;        // number of reviews
}
