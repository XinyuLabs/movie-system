package com.movie.system.controller.admin;

import com.movie.system.common.PageResult;
import com.movie.system.common.Result;
import com.movie.system.dto.response.ReviewDTO;
import com.movie.system.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController("adminReviewController")
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewService reviewService;

    /**
     * 全站评论列表，可按电影标题筛选、排序
     * GET /api/admin/reviews?movieTitle=流浪地球&page=1&pageSize=20&sortBy=createTime&sortDir=desc
     */
    @GetMapping
    public Result<PageResult<ReviewDTO>> listReviews(
            @RequestParam(required = false) String movieTitle,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "createTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return Result.success(reviewService.getAllReviews(movieTitle, page, pageSize, sortBy, sortDir));
    }

    /**
     * 管理员删除任何评论
     * DELETE /api/admin/reviews/{id}
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteReview(@PathVariable Long id) {
        reviewService.adminDeleteReview(id);
        return Result.success();
    }
}
