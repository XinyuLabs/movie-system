package com.movie.system.service;

import com.movie.system.dto.response.OrderDTO;
import com.movie.system.entity.*;
import com.movie.system.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final int LOCK_DURATION_MINUTES = 10;
    /** 校验时额外给的缓冲秒数，防止前端倒计时与后端时钟偏差导致误判过期 */
    private static final int EXPIRY_BUFFER_SECONDS = 5;
    /** 场次结束后额外等待分钟数，再标记 COMPLETED */
    private static final int BUFFER_MINUTES = 10;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ShowSeatRepository showSeatRepository;
    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;
    private final HallRepository hallRepository;
    private final SeatRepository seatRepository;
    private final PaymentService paymentService;

    /** 自注入：解决 @Transactional 内部调用不生效的问题 */
    @Lazy
    @Autowired
    private OrderService self;

    // ==================== 创建订单（锁座 + 下单 原子操作） ====================

    /**
     * 创建订单：原子地锁定座位 + 创建 PENDING 订单。
     * 调用方确保 userId 已通过 JWT 校验。
     */
    @Transactional
    public OrderDTO createOrder(Long userId, Long showtimeId, List<Long> seatIds) {
        Objects.requireNonNull(userId, "用户ID不能为空");
        Objects.requireNonNull(showtimeId, "场次ID不能为空");
        Objects.requireNonNull(seatIds, "座位ID列表不能为空");

        // Step 1: 原子锁定座位（AVAILABLE → LOCKED）
        LocalDateTime now = LocalDateTime.now();
        int locked = showSeatRepository.batchLockAvailable(showtimeId, seatIds, now, userId);
        if (locked != seatIds.size()) {
            throw new IllegalArgumentException("部分座位已被锁定，请刷新重试");
        }

        // Step 2: 查场次信息，算总价
        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("场次不存在"));
        double totalPrice = showtime.getPrice() * seatIds.size();

        // Step 3: 查 seatId 对应的 ShowSeat（需要 ShowSeat.id 写入 OrderItem）
        List<ShowSeat> showSeats = showSeatRepository
                .findByShowtimeIdAndSeatIdIn(showtimeId, seatIds);

        // Step 4: 创建订单
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setShowtimeId(showtimeId);
        order.setTotalPrice(totalPrice);
        order.setStatus("PENDING");
        order = orderRepository.save(order);

        // Step 5: 创建订单项
        Long finalOrderId = order.getId();
        List<OrderItem> items = showSeats.stream().map(ss -> {
            OrderItem item = new OrderItem();
            item.setOrderId(finalOrderId);
            item.setShowSeatId(ss.getId());
            item.setPrice(showtime.getPrice());
            return item;
        }).collect(Collectors.toList());
        orderItemRepository.saveAll(Objects.requireNonNull(items, "订单项列表不能为空"));

        return toDTO(order);
    }

    // ==================== 支付 ====================

    /**
     * 支付订单：外部编排方法，事务外校验 + mockPay + 事务内确认。
     */
    public PayResult payOrder(Long userId, Long orderId) {
        Objects.requireNonNull(userId, "用户ID不能为空");
        Objects.requireNonNull(orderId, "订单ID不能为空");

        // Phase 1: 校验订单
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));
        if (!"PENDING".equals(order.getStatus())) {
            return PayResult.failure("订单状态不允许支付");
        }

        // Phase 2: 校验座位是否仍被当前用户锁定且未过期
        List<OrderItem> items = Objects.requireNonNull(
                orderItemRepository.findByOrderId(orderId), "订单项数据异常");
        List<Long> showSeatIds = items.stream().map(OrderItem::getShowSeatId).toList();
        List<ShowSeat> seats = showSeatRepository.findAllById(
                Objects.requireNonNull(showSeatIds, "座位ID列表不能为空"));

        for (ShowSeat seat : seats) {
            if (!"LOCKED".equals(seat.getStatus()) || !userId.equals(seat.getLockedBy())) {
                return PayResult.failure("座位状态已变更，请重新选座");
            }
            // 在到期前 N 秒截止支付，防止和定时任务（lockedAt + 10min 清理）冲突
            // 注：此时座位锁定并未释放，纯属支付窗口关闭
            LocalDateTime deadline = seat.getLockedAt()
                    .plusMinutes(LOCK_DURATION_MINUTES)
                    .minusSeconds(EXPIRY_BUFFER_SECONDS);
            if (deadline.isBefore(LocalDateTime.now())) {
                return PayResult.failure("支付已超时，请重新选座");
            }
        }

        // Phase 3: 模拟支付（事务外，sleep 2s）
        paymentService.mockPay(order.getTotalPrice().longValue());

        // Phase 4: 原子确认（事务内，通过代理调用使 @Transactional 生效）
        List<Long> seatIds = seats.stream().map(ShowSeat::getSeatId).toList();
        Long showtimeId = order.getShowtimeId();
        return self.confirmPayment(orderId, userId, showtimeId, seatIds);
    }

    /**
     * 确认支付：原子操作，事务内执行。
     * 1) 标记座位为 SOLD
     * 2) 成功 → 更新订单为 PAID
     * 3) 失败 → 取消订单 + 触发自动退款
     */
    @Transactional
    public PayResult confirmPayment(Long orderId, Long userId, Long showtimeId, List<Long> seatIds) {
        Objects.requireNonNull(orderId, "订单ID不能为空");
        Objects.requireNonNull(userId, "用户ID不能为空");
        Objects.requireNonNull(showtimeId, "场次ID不能为空");
        Objects.requireNonNull(seatIds, "座位ID列表不能为空");
        LocalDateTime now = LocalDateTime.now();

        // 原子标记座位：LOCKED → SOLD
        int seatUpdated = showSeatRepository.batchMarkSold(showtimeId, seatIds, userId);

        if (seatUpdated != seatIds.size()) {
            // 座位已被释放 / 不归此用户所有 → 取消订单 + 自动退款
            String remark = "支付成功但座位已失效，自动退款";
            orderRepository.cancelPending(orderId, remark, now);
            log.warn("自动退款触发：订单 {} 支付成功但座位已释放", orderId);
            return PayResult.refundInitiated(remark);
        }

        // 座位全部标记成功 → 原子改订单为 PAID
        int orderUpdated = orderRepository.markPaid(orderId, now, now);
        if (orderUpdated == 0) {
            // 极罕见：sleep 2s 期间订单被取消 → 释放刚标记的座位
            showSeatRepository.batchReleaseSold(showtimeId, seatIds);
            String remark = "已支付但订单已取消，自动退款";
            log.warn("自动退款触发：订单 {} 座位已标记但订单已被取消", orderId);
            return PayResult.refundInitiated(remark);
        }

        log.info("订单 {} 支付成功", orderId);
        return PayResult.success();
    }

    // ==================== 取消订单（用户主动） ====================

    /**
     * 用户取消 PENDING 订单：释放座位 + 取消订单（原子）。
     */
    @Transactional
    public OrderDTO cancelOrder(Long userId, Long orderId) {
        Objects.requireNonNull(userId, "用户ID不能为空");
        Objects.requireNonNull(orderId, "订单ID不能为空");

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));
        if (!"PENDING".equals(order.getStatus())) {
            throw new IllegalArgumentException("只有待支付订单可以取消");
        }

        // 获取关联的 ShowSeat
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        List<Long> showSeats = items.stream().map(OrderItem::getShowSeatId).toList();
        List<ShowSeat> seats = showSeatRepository.findAllById(
                Objects.requireNonNull(showSeats, "座位ID列表不能为空"));

        // 释放座位（LOCKED → AVAILABLE）
        for (ShowSeat seat : seats) {
            showSeatRepository.releaseLocked(
                    order.getShowtimeId(), seat.getSeatId(), userId);
        }

        // 删除订单项（释放 show_seat_id 唯一约束，允许该座位被重新下单）
        orderItemRepository.deleteByOrderId(orderId);

        // 取消订单
        orderRepository.cancelPending(orderId, "用户取消", LocalDateTime.now());
        log.info("订单 {} 已取消（用户主动）", orderId);

        return toDTO(orderRepository.findById(orderId).orElse(order));
    }

    // ==================== 用户申请退款 ====================

    /**
     * 用户申请退款：PAID → REFUNDING。
     * 座位保持 SOLD，等待管理员审核。
     */
    @Transactional
    public OrderDTO requestRefund(Long userId, Long orderId) {
        Objects.requireNonNull(userId, "用户ID不能为空");
        Objects.requireNonNull(orderId, "订单ID不能为空");

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));
        if (!"PAID".equals(order.getStatus())) {
            throw new IllegalArgumentException("只有已支付订单可以申请退款");
        }

        int updated = orderRepository.markRefunding(orderId, "用户申请退款", LocalDateTime.now());
        if (updated == 0) {
            throw new IllegalArgumentException("退款申请失败，请刷新后重试");
        }

        log.info("订单 {} 用户申请退款", orderId);
        return toDTO(orderRepository.findById(orderId).orElse(order));
    }

    // ==================== 管理员退款 ====================

    /**
     * 管理员退款：取消 PAID / REFUNDING 订单 + 释放 SOLD 座位。
     * 用户申请退款后，管理端同意退款时调用。
     */
    @Transactional
    public OrderDTO adminRefund(Long orderId) {
        Objects.requireNonNull(orderId, "订单ID不能为空");

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));
        if (!"PAID".equals(order.getStatus()) && !"REFUNDING".equals(order.getStatus())) {
            throw new IllegalArgumentException("只有已支付或退款中的订单可以退款");
        }

        // 释放座位（SOLD → AVAILABLE）
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        List<Long> showSeatIds = items.stream().map(OrderItem::getShowSeatId).toList();
        List<ShowSeat> seats = showSeatRepository.findAllById(
                Objects.requireNonNull(showSeatIds, "座位ID列表不能为空"));
        List<Long> seatIds = seats.stream().map(ShowSeat::getSeatId).toList();
        showSeatRepository.batchReleaseSold(order.getShowtimeId(), seatIds);

        // 删除订单项（释放 show_seat_id 唯一约束）
        orderItemRepository.deleteByOrderId(orderId);

        // 取消订单
        String reason = "REFUNDING".equals(order.getStatus()) ? "管理员同意退款" : "管理员退款";
        orderRepository.cancelPaid(orderId, reason, LocalDateTime.now());
        log.info("订单 {} 退款完成", orderId);

        return toDTO(orderRepository.findById(orderId).orElse(order));
    }

    // ==================== 管理员拒绝退款 ====================

    /**
     * 管理员拒绝退款：REFUNDING → PAID。
     * 座位保持 SOLD，订单恢复正常。
     */
    @Transactional
    public OrderDTO rejectRefund(Long orderId) {
        Objects.requireNonNull(orderId, "订单ID不能为空");

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));
        if (!"REFUNDING".equals(order.getStatus())) {
            throw new IllegalArgumentException("只有退款中的订单可以拒绝退款");
        }

        int updated = orderRepository.rejectRefund(orderId, LocalDateTime.now());
        if (updated == 0) {
            throw new IllegalArgumentException("拒绝退款失败，请刷新后重试");
        }

        log.info("订单 {} 管理员拒绝退款", orderId);
        return toDTO(orderRepository.findById(orderId).orElse(order));
    }

    // ==================== 查询 ====================

    public List<OrderDTO> getMyOrders(Long userId) {
        Objects.requireNonNull(userId, "用户ID不能为空");
        return orderRepository.findByUserIdOrderByCreateTimeDesc(userId)
                .stream().map(this::toDTO).toList();
    }

    public OrderDTO getOrderDetail(Long userId, Long orderId) {
        Objects.requireNonNull(userId, "用户ID不能为空");
        Objects.requireNonNull(orderId, "订单ID不能为空");
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));
        return toDTO(order);
    }

    public List<OrderDTO> getAdminOrders() {
        return orderRepository.findAllByOrderByCreateTimeDesc()
                .stream().map(this::toDTO).toList();
    }

    // ==================== 定时任务 ====================

    /**
     * 定时任务：标记已结束的 PAID 订单为 COMPLETED。
     * 判定条件：开场时间 + 片长 + 10 分钟缓冲 < 当前时间。
     */
    @Transactional
    public int completeExpiredOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Order> paidOrders = orderRepository.findByStatus("PAID");
        int completed = 0;

        for (Order order : paidOrders) {
            Long showtimeId = Objects.requireNonNull(order.getShowtimeId(), "订单场次ID不能为空");
            Showtime showtime = showtimeRepository.findById(showtimeId).orElse(null);
            if (showtime == null)
                continue;

            // 开场时间：showDate = "2026-06-19", showTime = "14:30"
            LocalDateTime showStart = LocalDateTime.parse(
                    showtime.getShowDate() + "T" + showtime.getShowTime());

            // 获取电影片长（如 "120分钟" → 120）
            Long movieId = showtime.getMovieId();
            if (movieId == null) {
                log.warn("场次 {} 缺少电影ID，跳过订单 {}", showtimeId, order.getOrderNo());
                continue;
            }
            int runtimeMinutes = movieRepository.findById(movieId)
                    .map(Movie::getRuntime)
                    .map(r -> {
                        // 提取数字部分，如 "120分钟" → 120
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+").matcher(r);
                        return m.find() ? Integer.parseInt(m.group()) : 0;
                    })
                    .orElse(0);

            // 结束时间 = 开场 + 片长 + 10 分钟缓冲
            LocalDateTime showEnd = showStart.plusMinutes(runtimeMinutes + BUFFER_MINUTES);

            if (showEnd.isBefore(now)) {
                int updated = orderRepository.markCompleted(order.getId(), now);
                if (updated > 0) {
                    completed++;
                    log.info("订单 {} 场次已结束，标记为 COMPLETED（结束时间 {}）",
                            order.getOrderNo(), showEnd);
                }
            }
        }
        return completed;
    }

    /**
     * 定时任务：取消超时 PENDING 订单 + 释放对应的 LOCKED 座位。
     * 从超时 ShowSeat 出发，通过 OrderItem 查找关联订单。
     */
    @Transactional
    public int cancelExpiredOrders() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(LOCK_DURATION_MINUTES);
        LocalDateTime now = LocalDateTime.now();

        // 1. 查出所有过期的 ShowSeat ID
        List<Long> expiredShowSeatIds = showSeatRepository.findExpiredShowSeatIds(threshold);
        if (expiredShowSeatIds.isEmpty()) {
            return 0;
        }

        // 2. 释放座位（LOCKED → AVAILABLE）
        int released = showSeatRepository.batchReleaseExpired(threshold);

        // 3. 取消关联的 PENDING 订单
        int cancelled = orderRepository.cancelByShowSeatIds(
                expiredShowSeatIds, "支付超时系统取消", now);

        // 4. 删除已取消订单的订单项（释放 show_seat_id 唯一约束）
        if (cancelled > 0) {
            orderItemRepository.deleteByShowSeatIdIn(expiredShowSeatIds);
        }

        if (released > 0 || cancelled > 0) {
            log.info("定时清理：释放 {} 个过期座位，取消 {} 个超时订单", released, cancelled);
        }
        return cancelled;
    }

    // ==================== DTO 组装 ====================

    private OrderDTO toDTO(Order order) {
        OrderDTO dto = new OrderDTO();
        dto.setId(order.getId());
        dto.setOrderNo(order.getOrderNo());
        dto.setUserId(order.getUserId());
        dto.setShowtimeId(order.getShowtimeId());
        dto.setTotalPrice(order.getTotalPrice());
        dto.setStatus(order.getStatus());
        dto.setPaidAt(order.getPaidAt());
        dto.setRemark(order.getRemark());
        dto.setCreateTime(order.getCreateTime());

        // PENDING 订单：计算剩余支付秒数（以 order.createTime + 10min 近似座位锁定到期时间）
        if ("PENDING".equals(order.getStatus()) && order.getCreateTime() != null) {
            long remaining = Duration.between(LocalDateTime.now(),
                    order.getCreateTime().plusMinutes(LOCK_DURATION_MINUTES)).getSeconds();
            dto.setRemainingSeconds((int) Math.max(0, remaining));
        }

        // 填充展示信息
        Long orderShowtimeId = Objects.requireNonNull(order.getShowtimeId(), "订单场次ID不能为空");
        Showtime showtime = showtimeRepository.findById(orderShowtimeId).orElse(null);
        if (showtime != null) {
            dto.setShowDate(showtime.getShowDate());
            dto.setShowTime(showtime.getShowTime());
            Long movieId = Objects.requireNonNull(showtime.getMovieId(), "电影ID不能为空");
            dto.setMovieId(movieId);
            movieRepository.findById(movieId)
                    .ifPresent(m -> dto.setMovieTitle(m.getTitle()));
            Long hallId = Objects.requireNonNull(showtime.getHallId(), "影厅ID不能为空");
            hallRepository.findById(hallId)
                    .ifPresent(h -> dto.setHallName(h.getName()));
        }

        // 填充座位标签（批量查询消除 N+1）
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        List<Long> showSeatIds = items.stream().map(OrderItem::getShowSeatId).toList();
        Map<Long, ShowSeat> showSeatMap = showSeatRepository.findAllById(
                Objects.requireNonNull(showSeatIds, "座位ID列表不能为空")).stream()
                .collect(Collectors.toMap(ShowSeat::getId, Function.identity()));
        List<Long> seatIds = showSeatMap.values().stream().map(ShowSeat::getSeatId).toList();
        Map<Long, Seat> seatMap = seatRepository.findAllById(
                Objects.requireNonNull(seatIds, "座位ID列表不能为空")).stream()
                .collect(Collectors.toMap(Seat::getId, Function.identity()));
        List<String> seatLabels = items.stream()
                .map(item -> showSeatMap.get(item.getShowSeatId()))
                .filter(Objects::nonNull)
                .map(ss -> seatMap.get(ss.getSeatId()))
                .filter(Objects::nonNull)
                .map(seat -> seat.getRowLabel() + seat.getColLabel())
                .toList();
        dto.setSeats(seatLabels);

        return dto;
    }

    // ==================== 工具方法 ====================

    /** 生成订单号：MS + yyyyMMddHHmmss + 3位随机数 */
    private String generateOrderNo() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String rand = String.format("%03d", (int) (Math.random() * 1000));
        return "MS" + ts + rand;
    }

    // ==================== 内部类 ====================

    /** 支付结果封装 */
    public record PayResult(String status, String message) {
        public static PayResult success() {
            return new PayResult("SUCCESS", "支付成功");
        }

        public static PayResult failure(String message) {
            return new PayResult("FAILURE", message);
        }

        public static PayResult refundInitiated(String message) {
            return new PayResult("REFUND_INITIATED", message);
        }

        public boolean isSuccess() {
            return "SUCCESS".equals(status);
        }
    }
}
