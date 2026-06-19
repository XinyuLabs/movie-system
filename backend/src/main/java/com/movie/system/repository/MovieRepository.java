package com.movie.system.repository;

import com.movie.system.entity.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    // 按标题模糊搜索（LIKE %keyword%）
    Page<Movie> findByTitleContaining(String keyword, Pageable pageable);

    // 按类型筛选（LIKE %genre%）
    Page<Movie> findByGenresContaining(String genre, Pageable pageable);

    // 取评分最高的前5部（给Banner轮播用）
    List<Movie> findTop5ByOrderByRatingDesc();

    // 按创建时间降序获取所有电影
    List<Movie> findAllByOrderByCreateTimeDesc();
}
