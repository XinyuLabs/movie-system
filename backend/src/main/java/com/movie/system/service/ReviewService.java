package com.movie.system.service;

import com.movie.system.common.PageResult;
import com.movie.system.dto.request.CreateReviewRequest;
import com.movie.system.dto.response.MovieRatingDTO;
import com.movie.system.dto.response.ReviewDTO;
import com.movie.system.entity.*;
import com.movie.system.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final OrderRepository orderRepository;
    private final ShowtimeRepository showtimeRepository;

    // ==================== 用户端 ====================

    /**
     * 发表或修改评论（UPSERT：每人每电影一条）
     */
    @Transactional
    public ReviewDTO createReview(Long userId, Long movieId, CreateReviewRequest request) {
        // 检查电影是否存在
        movieRepository.findById(Objects.requireNonNull(movieId, "电影ID不能为空"))
                .orElseThrow(() -> new IllegalArgumentException("电影不存在"));

        // 检查用户是否有至少一张 COMPLETED 订单（已观影）
        checkUserHasCompletedOrder(userId, movieId);

        // UPSERT：查找是否已有评论
        Review review = reviewRepository.findByUserIdAndMovieId(userId, movieId)
                .orElseGet(Review::new);

        if (review.getId() == null) {
            // 新建
            review.setUserId(userId);
            review.setMovieId(movieId);
        }

        review.setRating(request.getRating());
        review.setContent(request.getContent());
        review = reviewRepository.save(review);

        return toDTO(review);
    }

    /**
     * 用户删除自己的评论
     */
    @Transactional
    public void deleteReview(Long userId, Long reviewId) {
        Review review = reviewRepository.findById(Objects.requireNonNull(reviewId, "评论ID不能为空"))
                .orElseThrow(() -> new IllegalArgumentException("评论不存在"));

        if (!review.getUserId().equals(userId)) {
            throw new IllegalArgumentException("只能删除自己的评论");
        }

        reviewRepository.delete(review);
    }

    /**
     * 获取电影评论列表（分页 + 排序）
     */
    public PageResult<ReviewDTO> getMovieReviews(Long movieId, int page, int pageSize,
                                                  String sortBy, String sortDir) {
        // 映射安全的排序字段
        String safeSortBy = switch (sortBy) {
            case "rating" -> "rating";
            default -> "createTime";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir)
                ? Sort.Direction.ASC : Sort.Direction.DESC;

        Sort sort = Sort.by(direction, safeSortBy);
        PageRequest pageRequest = PageRequest.of(page - 1, pageSize, sort);

        Page<Review> reviewPage = reviewRepository.findByMovieId(movieId, pageRequest);

        List<ReviewDTO> list = reviewPage.getContent().stream()
                .map(this::toDTO)
                .toList();

        return new PageResult<>(list, reviewPage.getTotalElements(), page, pageSize);
    }

    /**
     * 获取电影平均评分
     */
    public MovieRatingDTO getMovieRating(Long movieId) {
        double avg = reviewRepository.avgRatingByMovieId(movieId);
        long count = reviewRepository.countByMovieId(movieId);
        return new MovieRatingDTO(avg, count);
    }

    /**
     * 获取当前用户的所有评论
     */
    public List<ReviewDTO> getMyReviews(Long userId) {
        return reviewRepository.findByUserIdOrderByCreateTimeDesc(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // ==================== 管理端 ====================

    /**
     * 管理端：全站评论列表，可按电影标题筛选、排序
     */
    public PageResult<ReviewDTO> getAllReviews(String movieTitle, int page, int pageSize,
                                               String sortBy, String sortDir) {
        String safeSortBy = switch (sortBy) {
            case "rating" -> "rating";
            default -> "createTime";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir)
                ? Sort.Direction.ASC : Sort.Direction.DESC;

        Sort sort = Sort.by(direction, safeSortBy);
        PageRequest pageRequest = PageRequest.of(page - 1, pageSize, sort);

        Page<Review> reviewPage;
        if (movieTitle != null && !movieTitle.isBlank()) {
            reviewPage = reviewRepository.findByMovieTitleContaining(movieTitle.trim(), pageRequest);
        } else {
            reviewPage = reviewRepository.findAll(pageRequest);
        }

        List<ReviewDTO> list = reviewPage.getContent().stream()
                .map(this::toDTO)
                .toList();

        return new PageResult<>(list, reviewPage.getTotalElements(), page, pageSize);
    }

    /**
     * 管理端：删除任何评论
     */
    @Transactional
    public void adminDeleteReview(Long reviewId) {
        Objects.requireNonNull(reviewId, "reviewId must not be null");
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("评论不存在"));
        reviewRepository.delete(review);
    }

    // ==================== 私有方法 ====================

    /**
     * 检查用户是否有至少一张已完成（COMPLETED）的该电影订单
     */
    private void checkUserHasCompletedOrder(Long userId, Long movieId) {
        List<Order> completedOrders = orderRepository.findByUserIdAndStatus(userId, "COMPLETED");
        boolean hasOrder = completedOrders.stream()
                .map(Order::getShowtimeId)
                .filter(Objects::nonNull)
                .distinct()
                .anyMatch(showtimeId ->
                        showtimeRepository.findById(Objects.requireNonNull(showtimeId, "场次ID不能为空"))
                                .map(s -> s.getMovieId().equals(movieId))
                                .orElse(false)
                );
        if (!hasOrder) {
            throw new IllegalArgumentException("请先购票观影后再评论");
        }
    }

    /**
     * 实体转 DTO，填充用户名、昵称
     */
    private ReviewDTO toDTO(Review review) {
        ReviewDTO dto = new ReviewDTO();
        dto.setId(review.getId());
        dto.setUserId(review.getUserId());
        dto.setMovieId(review.getMovieId());
        dto.setRating(review.getRating());
        dto.setContent(review.getContent());
        dto.setCreateTime(review.getCreateTime());
        dto.setUpdateTime(review.getUpdateTime());

        // 填充用户名和昵称
        userRepository.findById(Objects.requireNonNull(review.getUserId(), "用户ID不能为空")).ifPresent(user -> {
            dto.setUsername(user.getUsername());
            dto.setNickname(user.getNickname());
        });

        // 填充电影标题
        movieRepository.findById(Objects.requireNonNull(review.getMovieId(), "电影ID不能为空")).ifPresent(movie -> {
            dto.setMovieTitle(movie.getTitle());
        });

        return dto;
    }
}
