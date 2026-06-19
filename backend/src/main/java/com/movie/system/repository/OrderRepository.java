package com.movie.system.repository;

import com.movie.system.entity.Order;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

       List<Order> findByUserIdOrderByCreateTimeDesc(Long userId);

       Optional<Order> findByIdAndUserId(Long id, Long userId);

       long countByUserIdAndStatus(Long userId, String status);

    List<Order> findByStatus(String status);

    List<Order> findByUserIdAndStatus(Long userId, String status);

    /** 查询超时未支付的订单（辅助定时任务） */
    @Query("SELECT o FROM Order o WHERE o.status = 'PENDING' AND o.createTime < :deadline")
    List<Order> findPendingBefore(@Param("deadline") LocalDateTime deadline);

       /**
        * 通过 OrderItem 关联的 showSeatId 集合找出所有 PENDING 订单，
        * 一次性原子变更为 CANCELLED。
        */
       @Modifying
       @Query("UPDATE Order o SET o.status = 'CANCELLED', o.remark = :remark, o.updateTime = :now " +
                     "WHERE o.id IN (SELECT oi.orderId FROM OrderItem oi WHERE oi.showSeatId IN :showSeatIds) " +
                     "AND o.status = 'PENDING'")
       int cancelByShowSeatIds(@Param("showSeatIds") List<Long> showSeatIds,
                     @Param("remark") String remark,
                     @Param("now") LocalDateTime now);

       /** 原子支付确认：只在 PENDING 状态时更新为 PAID */
       @Modifying
       @Query("UPDATE Order o SET o.status = 'PAID', o.paidAt = :paidAt, o.updateTime = :now " +
                     "WHERE o.id = :id AND o.status = 'PENDING'")
       int markPaid(@Param("id") Long id, @Param("paidAt") LocalDateTime paidAt,
                     @Param("now") LocalDateTime now);

       /** 原子取消：只在 PENDING 状态时取消 */
       @Modifying
       @Query("UPDATE Order o SET o.status = 'CANCELLED', o.remark = :remark, o.updateTime = :now " +
                     "WHERE o.id = :id AND o.status = 'PENDING'")
       int cancelPending(@Param("id") Long id, @Param("remark") String remark,
                     @Param("now") LocalDateTime now);

       /** 管理员退款：在 PAID 或 REFUNDING 状态时取消 */
       @Modifying
       @Query("UPDATE Order o SET o.status = 'CANCELLED', o.remark = :remark, o.updateTime = :now " +
                     "WHERE o.id = :id AND o.status IN ('PAID', 'REFUNDING')")
       int cancelPaid(@Param("id") Long id, @Param("remark") String remark,
                     @Param("now") LocalDateTime now);

       /** 用户申请退款：PAID → REFUNDING */
       @Modifying
       @Query("UPDATE Order o SET o.status = 'REFUNDING', o.remark = :remark, o.updateTime = :now " +
                     "WHERE o.id = :id AND o.status = 'PAID'")
       int markRefunding(@Param("id") Long id, @Param("remark") String remark,
                     @Param("now") LocalDateTime now);

    /** 管理员拒绝退款：REFUNDING → PAID */
    @Modifying
    @Query("UPDATE Order o SET o.status = 'PAID', o.remark = NULL, o.updateTime = :now " +
           "WHERE o.id = :id AND o.status = 'REFUNDING'")
    int rejectRefund(@Param("id") Long id, @Param("now") LocalDateTime now);

    /** 场次结束后自动完成：PAID → COMPLETED */
    @Modifying
    @Query("UPDATE Order o SET o.status = 'COMPLETED', o.updateTime = :now " +
           "WHERE o.id = :id AND o.status = 'PAID'")
    int markCompleted(@Param("id") Long id, @Param("now") LocalDateTime now);

        List<Order> findAllByOrderByCreateTimeDesc();

    /** 总收入（PAID + COMPLETED 订单） */
    @Query("SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o WHERE o.status IN ('PAID', 'COMPLETED')")
    Double totalRevenue();

    /** 按状态统计订单数 */
    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> countByStatus();

    /** 每日票房（指定日期范围，按 paidAt 聚合） */
    @Query("SELECT FUNCTION('DATE', o.paidAt), COALESCE(SUM(o.totalPrice), 0) FROM Order o WHERE o.status IN ('PAID', 'COMPLETED') AND o.paidAt BETWEEN :start AND :end GROUP BY FUNCTION('DATE', o.paidAt) ORDER BY FUNCTION('DATE', o.paidAt)")
    List<Object[]> dailyRevenue(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** COMPLETED 订单总数 */
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = 'COMPLETED'")
    long countCompleted();

    /** 每日新增 COMPLETED 订单数（按 createTime 聚合） */
    @Query("SELECT FUNCTION('DATE', o.createTime), COUNT(o) FROM Order o WHERE o.status = 'COMPLETED' AND o.createTime BETWEEN :start AND :end GROUP BY FUNCTION('DATE', o.createTime) ORDER BY FUNCTION('DATE', o.createTime)")
    List<Object[]> dailyOrders(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** 票房 Top 10（通过场次关联到电影） */
    @Query("SELECT s.movieId, SUM(o.totalPrice) FROM Order o JOIN Showtime s ON o.showtimeId = s.id WHERE o.status IN ('PAID', 'COMPLETED') GROUP BY s.movieId ORDER BY SUM(o.totalPrice) DESC")
    List<Object[]> boxOfficeTop(Pageable pageable);
}
