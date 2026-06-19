package com.movie.system.service;

import com.movie.system.dto.response.DashboardDTO;
import com.movie.system.dto.response.DashboardDTO.*;
import com.movie.system.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final MovieRepository movieRepository;

    public DashboardDTO getDashboard() {
        // 1. KPI
        double totalRevenue = Optional.ofNullable(orderRepository.totalRevenue()).orElse(0.0);
        long totalOrders = orderRepository.countCompleted();
        long totalUsers = userRepository.count();
        double avgRating = Optional.ofNullable(reviewRepository.overallAvgRating()).orElse(0.0);

        // 2. 近 30 天票房趋势
        LocalDate end = LocalDate.now().plusDays(1); // 包含今天
        LocalDate start = end.minusDays(30);
        List<ChartPoint> revenueTrend = buildDailyChart(
            orderRepository.dailyRevenue(start.atStartOfDay(), end.atTime(LocalTime.MAX)),
            start, end
        );

        // 3. 近 30 天新增订单趋势
        List<ChartPoint> orderTrend = buildDailyChart(
            orderRepository.dailyOrders(start.atStartOfDay(), end.atTime(LocalTime.MAX)),
            start, end
        );

        // 4. 评分分布
        List<RatingDist> ratingDistribution = new ArrayList<>();
        Map<Integer, Long> distMap = new HashMap<>();
        for (int i = 1; i <= 10; i++) distMap.put(i, 0L);
        for (Object[] row : reviewRepository.ratingDistribution()) {
            distMap.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        distMap.forEach((rating, count) -> 
            ratingDistribution.add(new RatingDist(rating, count))
        );
        ratingDistribution.sort(Comparator.comparingInt(RatingDist::getRating));

        // 5. 票房 Top 10
        List<Object[]> boxOfficeRaw = orderRepository.boxOfficeTop(PageRequest.of(0, 10));
        List<MovieBoxOffice> boxOfficeTop10 = boxOfficeRaw.stream()
            .map(row -> {
                Long movieId = ((Number) row[0]).longValue();
                double revenue = ((Number) row[1]).doubleValue();
                String title = movieRepository.findById(movieId)
                    .map(m -> m.getTitle()).orElse("未知");
                return new MovieBoxOffice(movieId, title, revenue);
            })
            .collect(Collectors.toList());

        // 6. 用户评分 Top 5
        List<Object[]> topRatedRaw = reviewRepository.topRatedByReviews(PageRequest.of(0, 5));
        List<MovieRating> topRated5 = topRatedRaw.stream()
            .map(row -> {
                Long movieId = ((Number) row[0]).longValue();
                double avg = ((Number) row[1]).doubleValue();
                long cnt = ((Number) row[2]).longValue();
                String title = movieRepository.findById(movieId)
                    .map(m -> m.getTitle()).orElse("未知");
                return new MovieRating(movieId, title, avg, cnt);
            })
            .collect(Collectors.toList());

        KpiDTO kpi = new KpiDTO(totalRevenue, totalOrders, totalUsers, avgRating);
        return new DashboardDTO(kpi, revenueTrend, orderTrend, ratingDistribution, boxOfficeTop10, topRated5);
    }

    private List<ChartPoint> buildDailyChart(List<Object[]> dbRows, LocalDate start, LocalDate end) {
        // 先填充完整日期序列（保证前端图表连续）
        Map<String, Double> map = new HashMap<>();
        for (Object[] row : dbRows) {
            String date = row[0] != null ? row[0].toString() : "";
            double val = ((Number) row[1]).doubleValue();
            map.put(date, val);
        }
        List<ChartPoint> result = new ArrayList<>();
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            String dateStr = cursor.toString();
            result.add(new ChartPoint(dateStr, map.getOrDefault(dateStr, 0.0)));
            cursor = cursor.plusDays(1);
        }
        return result;
    }
}
