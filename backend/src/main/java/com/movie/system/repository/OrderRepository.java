package com.movie.system.repository;

import com.movie.system.entity.Order;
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
}
