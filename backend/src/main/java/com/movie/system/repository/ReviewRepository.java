package com.movie.system.repository;

import com.movie.system.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByUserIdAndMovieId(Long userId, Long movieId);

    Page<Review> findByMovieId(Long movieId, Pageable pageable);

    List<Review> findByUserIdOrderByCreateTimeDesc(Long userId);

    long countByMovieId(Long movieId);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.movieId = :movieId")
    Double avgRatingByMovieId(@Param("movieId") Long movieId);

    @Query("SELECT r FROM Review r WHERE r.movieId IN " +
           "(SELECT m.id FROM Movie m WHERE m.title LIKE %:movieTitle%)")
    Page<Review> findByMovieTitleContaining(@Param("movieTitle") String movieTitle, Pageable pageable);

    void deleteByUserIdAndId(Long userId, Long id);
}
