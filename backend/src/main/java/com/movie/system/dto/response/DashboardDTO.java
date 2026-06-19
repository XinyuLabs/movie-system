package com.movie.system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
public class DashboardDTO {
    // KPI
    private KpiDTO kpi;
    // 票房趋势（近 30 天）
    private List<ChartPoint> revenueTrend;
    // 新增订单趋势（近 30 天）
    private List<ChartPoint> orderTrend;
    // 评分分布（1-10 分各多少条）
    private List<RatingDist> ratingDistribution;
    // 票房 Top 10
    private List<MovieBoxOffice> boxOfficeTop10;
    // 用户评分 Top 5
    private List<MovieRating> topRated5;

    @Data
    @AllArgsConstructor
    public static class KpiDTO {
        private double totalRevenue;    // 总票房
        private long totalOrders;       // 总订单数
        private long totalUsers;        // 总用户数
        private double avgRating;       // 全站均评
    }

    @Data
    @AllArgsConstructor
    public static class ChartPoint {
        private String date;    // "2026-06-01"
        private double value;
    }

    @Data
    @AllArgsConstructor
    public static class RatingDist {
        private int rating;     // 1-10
        private long count;
    }

    @Data
    @AllArgsConstructor
    public static class MovieBoxOffice {
        private Long movieId;
        private String movieTitle;
        private double revenue;
    }

    @Data
    @AllArgsConstructor
    public static class MovieRating {
        private Long movieId;
        private String movieTitle;
        private double avgRating;
        private long count;
    }
}
