package com.movie.system.controller;

import com.movie.system.common.PageResult;
import com.movie.system.common.Result;
import com.movie.system.dto.request.CreateReviewRequest;
import com.movie.system.dto.response.MovieRatingDTO;
import com.movie.system.dto.response.ReviewDTO;
import com.movie.system.security.UserPrincipal;
import com.movie.system.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /**
     * 获取电影评论列表（需登录）
     * GET /api/movies/{movieId}/reviews?page=1&pageSize=10&sortBy=createTime&sortDir=desc
     */
    @GetMapping("/api/movies/{movieId}/reviews")
    public Result<PageResult<ReviewDTO>> getMovieReviews(
            @PathVariable Long movieId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "createTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return Result.success(reviewService.getMovieReviews(movieId, page, pageSize, sortBy, sortDir));
    }

    /**
     * 获取电影平均评分（需登录）
     * GET /api/movies/{movieId}/rating
     */
    @GetMapping("/api/movies/{movieId}/rating")
    public Result<MovieRatingDTO> getMovieRating(@PathVariable Long movieId) {
        return Result.success(reviewService.getMovieRating(movieId));
    }

    /**
     * 发表/修改评论（UPSERT，每人每电影一条）
     * POST /api/movies/{movieId}/reviews
     */
    @PostMapping("/api/movies/{movieId}/reviews")
    public Result<ReviewDTO> createReview(
            @PathVariable Long movieId,
            @Valid @RequestBody CreateReviewRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return Result.success(reviewService.createReview(user.id(), movieId, request));
    }

    /**
     * 删除自己的评论
     * DELETE /api/reviews/{id}
     */
    @DeleteMapping("/api/reviews/{id}")
    public Result<Void> deleteReview(@PathVariable Long id,
                                     @AuthenticationPrincipal UserPrincipal user) {
        reviewService.deleteReview(user.id(), id);
        return Result.success();
    }

    /**
     * 获取自己的所有评论
     * GET /api/reviews/my
     */
    @GetMapping("/api/reviews/my")
    public Result<List<ReviewDTO>> getMyReviews(@AuthenticationPrincipal UserPrincipal user) {
        return Result.success(reviewService.getMyReviews(user.id()));
    }
}
