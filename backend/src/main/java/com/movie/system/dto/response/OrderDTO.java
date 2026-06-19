package com.movie.system.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDTO {

    private Long id;
    private String orderNo;
    private Long userId;
    private Long showtimeId;
    private Long movieId;
    private Double totalPrice;
    private String status;      // PENDING / PAID / CANCELLED
    private LocalDateTime paidAt;
    private String remark;
    private LocalDateTime createTime;

    // 展示信息（Service 层填充）
    private String movieTitle;
    private String hallName;
    private String showDate;
    private String showTime;
    private List<String> seats; // 座位标签 ["A3", "A4"]

    /** PENDING 订单的剩余支付秒数（0 表示已过期） */
    private int remainingSeconds;
}
