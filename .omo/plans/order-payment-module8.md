# 模块 8 — 订单与支付 详细执行计划

> 本文档是模块 8 的 step-by-step 执行计划。
> 参照 `.omo/handoffs/handoff-2026-06-18-plan.md` 的全景上下文。
> 当前状态：seat/payment 前端后端已修复（未提交），Orders.vue / OrderManage.vue / Dashboard.vue 为占位符。

---

## TL;DR

| 项目 | 内容 |
|------|------|
| **目标** | 用户选座后 → 创建订单 → 模拟支付 → 订单列表 |
| **新增文件** | 后端 7 个，前端 3 个 |
| **修改文件** | 后端 4 个，前端 3 个 |
| **Waves** | 4 个（实体→服务→前端→安全验证） |
| **依赖** | 模块 7 完成（SeatMap/SeatDialog/锁座/释放/支付前置API） |
| **并行点** | Wave 2 中 OrderService 和 OrderController 可串行，PaymentController 修改可并行做 |

---

## 一、数据模型设计

### 1.1 Order 实体

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | Long | PK, 自增 | 主键 |
| orderNo | String(32) | NOT NULL, UNIQUE | 订单号格式：MS + yyyyMMdd + 6位序列 |
| userId | Long | NOT NULL | 关联 User 表 |
| showtimeId | Long | NOT NULL | 关联 Showtime 表 |
| totalPrice | Double | NOT NULL | 总价（所有座位票价之和） |
| status | String(20) | NOT NULL, default 'PENDING' | PENDING / PAID / CANCELLED / REFUNDED |
| paidAt | LocalDateTime | nullable | 支付完成时间 |
| createdAt | LocalDateTime | | 自动 |
| updatedAt | LocalDateTime | | 自动 |

**状态机**：
```
PENDING ──pay──→ PAID ──refund──→ REFUNDED
    │                               
    └──cancel──→ CANCELLED          
```

### 1.2 OrderItem 实体

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | Long | PK, 自增 | |
| orderId | Long | NOT NULL | 关联 Order 表 |
| showSeatId | Long | NOT NULL, UNIQUE | 关联 ShowSeat 表（唯一约束防重复） |
| price | Double | NOT NULL | 此座位的票价 |

### 1.3 状态联动设计

```
时序图：

用户操作            ShowSeat              Order
──────────────────────────────────────────────
选座 → 锁定      AVAILABLE → LOCKED
确认下单                        → PENDING   (Order 创建，座位保持 LOCKED)
支付确认          LOCKED → SOLD  → PAID     (OrderItem 记录座位)
取消订单          LOCKED → AVAILABLE → CANCELLED
超时释放          LOCKED → AVAILABLE → CANCELLED (定时任务)
管理员退款        SOLD → AVAILABLE → REFUNDED
```

**关键约束**：
- 一个 ShowSeat 最多关联一个 OrderItem（UNIQUE 约束）
- 只有 PENDING 状态的订单可取消
- 只有 PAID 状态的订单可退款
- 订单创建时不改变 ShowSeat 状态（保持 LOCKED），支付时才改为 SOLD

---

## 二、执行波次

### Wave 1: 后端实体 + Repository

| # | 任务 | 文件 | 细节 |
|---|------|------|------|
| 1.1 | Order 实体 | `entity/Order.java` | JPA Entity，字段见 1.1 |
| 1.2 | OrderItem 实体 | `entity/OrderItem.java` | JPA Entity，字段见 1.2，showSeatId 加 unique = true |
| 1.3 | OrderRepository | `repository/OrderRepository.java` | 按 userId 查、按状态查、按时间倒序 |
| 1.4 | OrderItemRepository | `repository/OrderItemRepository.java` | 按 orderId 查、按 showSeatId 查 |

**Repository 方法**：
```java
// OrderRepository
List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
Optional<Order> findByIdAndUserId(Long id, Long userId);
List<Order> findByStatusAndCreatedAtBefore(String status, LocalDateTime time); // 用于超时扫描
Page<Order> findAllByOrderByCreatedAtDesc(Pageable pageable); // 管理员用

// OrderItemRepository
List<OrderItem> findByOrderId(Long orderId);
boolean existsByShowSeatId(Long showSeatId); // 重复支付防护
```

---

### Wave 2: 后端 Service + Controller + 修改现有模块

| # | 任务 | 文件 | 细节 |
|---|------|------|------|
| 2.1 | OrderService | `service/OrderService.java` | 核心业务逻辑 |
| 2.2 | OrderController | `controller/OrderController.java` | REST 端点 |
| 2.3 | 修改 PaymentController | `controller/PaymentController.java` | 接入订单流程 |
| 2.4 | 修改 PaymentService | `service/PaymentService.java` | confirmPayment 原子更新 Order + ShowSeat |
| 2.5 | 修改 SeatLockCleanupTask | `task/SeatLockCleanupTask.java` | 超时同步取消 PENDING 订单 |

#### OrderService 核心方法设计

```java
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ShowSeatRepository showSeatRepository;
    private final ShowtimeRepository showtimeRepository;

    /**
     * 创建订单（前置条件：座位已被当前用户锁定）
     * 1. 校验所有座位 LOCKED + lockedBy = userId
     * 2. 校验无重复下单（orderItemRepository.existsByShowSeatId）
     * 3. 计算总价
     * 4. 生成订单号
     * 5. 保存 Order + OrderItems
     */
    @Transactional
    public OrderDTO createOrder(Long userId, Long showtimeId, List<Long> seatIds) {
        // 校验座位状态
        List<ShowSeat> seats = showSeatRepository.findByShowtimeIdAndSeatIdIn(showtimeId, seatIds);
        if (seats.size() != seatIds.size()) {
            throw new IllegalArgumentException("部分座位不存在");
        }
        for (ShowSeat s : seats) {
            if (!"LOCKED".equals(s.getStatus()) || !userId.equals(s.getLockedBy())) {
                throw new IllegalArgumentException("座位状态已变更，请重新选择");
            }
            if (orderItemRepository.existsByShowSeatId(s.getId())) {
                throw new IllegalArgumentException("座位已被他人下单");
            }
        }
        
        // 计算总价
        Showtime showtime = showtimeRepository.findById(showtimeId)
            .orElseThrow(() -> new IllegalArgumentException("场次不存在"));
        double totalPrice = showtime.getPrice() * seatIds.size();
        
        // 创建订单
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setShowtimeId(showtimeId);
        order.setTotalPrice(totalPrice);
        order.setStatus("PENDING");
        order.setCreatedAt(LocalDateTime.now());
        order = orderRepository.save(order);
        
        // 创建订单项
        List<OrderItem> items = seats.stream().map(s -> {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setShowSeatId(s.getId());
            item.setPrice(showtime.getPrice());
            return item;
        }).collect(Collectors.toList());
        orderItemRepository.saveAll(items);
        
        return toDTO(order);
    }

    /**
     * 支付订单（原子操作）
     * 1. 校验 Order 为 PENDING
     * 2. 调 mockPay（在事务外）
     * 3. 原子更新 ShowSeat → SOLD + Order → PAID
     */
    public OrderDTO payOrder(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new IllegalArgumentException("订单不存在"));
        if (!order.getUserId().equals(userId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new IllegalArgumentException("订单状态不允许支付");
        }
        
        // 模拟支付（事务外）
        mockPay(order.getTotalPrice());
        
        // 原子确认（事务内）
        confirmPayment(order.getId());
        
        return toDTO(orderRepository.findById(orderId).get());
    }

    // 其他方法...
}
```

#### OrderController REST 接口

```
POST /api/orders/create
  Body: { showtimeId, seatIds }
  Return: { code: 200, data: { id, orderNo, totalPrice, status, ... } }
  Error 400: "座位状态已变更" / "座位已被他人下单"

GET /api/orders/my
  Return: { code: 200, data: [OrderDTO, ...] }
  按 createdAt 倒序

GET /api/orders/{id}
  Return: { code: 200, data: OrderDetailDTO (含 OrderItems + 座位标签 + 电影信息) }
  Error 400: "订单不存在"

POST /api/orders/{id}/pay
  Return: { code: 200, data: OrderDTO (status=PAID) }
  Error 400: "订单状态不允许支付"

DELETE /api/orders/{id}/cancel
  Return: { code: 200, data: OrderDTO (status=CANCELLED) }
  约束: 只有 PENDING 可取消
  动作: Order → CANCELLED + ShowSeat → AVAILABLE + lockedBy/lockedAt → null

GET /api/admin/orders
  Query: status? (可选筛选)
  Return: { code: 200, data: PageResult<OrderDTO> }
  管理员可见所有订单
```

#### PaymentController 修改

当前 `pay()` 方法需调整为：
1. 前端调 `POST /api/orders/create` 创建订单（新端点）
2. 前端调 `POST /api/orders/{id}/pay` 完成支付（新端点）
3. 旧 `POST /api/pay` 端点可以保留向后兼容，或直接移除

**推荐**：保留旧端点但改为调 OrderService.createOrder + payOrder 的内部流程，或者直接废弃。

#### SeatLockCleanupTask 修改

当前只释放 LOCKED 超时的 ShowSeat。新增：
1. 查询超时（lockedAt > 10min）的 LOCKED ShowSeat 列表
2. 对每个超时的 LOCKED → AVAILABLE
3. 同时将关联的 PENDING Order → CANCELLED
4. 关联的 OrderItem 记录的 ShowSeat 被释放

```java
@Scheduled(fixedRate = 30000)
@Transactional
public void cleanup() {
    LocalDateTime deadline = LocalDateTime.now().minusMinutes(10);
    
    // 1. 释放超时锁
    int released = showSeatRepository.batchReleaseExpired(deadline);
    
    // 2. 取消对应的 PENDING 订单（通过 LOCKED 超时的 ShowSeat 找到 OrderItem → Order）
    List<ShowSeat> expiredSeats = showSeatRepository.findExpiredLocked(deadline);
    Set<Long> orderIds = orderItemRepository.findOrderIdsByShowSeatIds(
        expiredSeats.stream().map(ShowSeat::getId).collect(Collectors.toList())
    );
    if (!orderIds.isEmpty()) {
        orderRepository.cancelOrdersByIds(orderIds, "CANCELLED", LocalDateTime.now());
    }
    
    if (released > 0) {
        log.info("已清理 {} 个过期锁定，取消 {} 个订单", released, orderIds.size());
    }
}
```

---

### Wave 3: 前端 Order API + 页面

| # | 任务 | 文件 | 细节 |
|---|------|------|------|
| 3.1 | order.ts API | `api/order.ts` | 封装 5 个 API 函数 |
| 3.2 | Orders.vue | `views/user/Orders.vue` | 用户订单列表 + 详情展开 + 取消/支付操作 |
| 3.3 | OrderManage.vue | `views/admin/OrderManage.vue` | 管理员订单列表 + 状态筛选 |
| 3.4 | 修改 SeatDialog.vue | `components/SeatDialog.vue` | 确认选座 → 创建订单 → 支付（两步流程） |

#### 3.1 order.ts API

```typescript
export interface OrderDTO {
  id: number
  orderNo: string
  userId: number
  showtimeId: number
  totalPrice: number
  status: 'PENDING' | 'PAID' | 'CANCELLED' | 'REFUNDED'
  paidAt: string | null
  createdAt: string
  // 关联信息
  movieTitle?: string
  hallName?: string
  showDate?: string
  showTime?: string
}

export const createOrder = (showtimeId: number, seatIds: number[]) =>
  request.post<OrderDTO>('/orders/create', { showtimeId, seatIds })

export const getMyOrders = () =>
  request.get<OrderDTO[]>('/orders/my')

export const getOrderDetail = (id: number) =>
  request.get<OrderDTO>(`/orders/${id}`)

export const payOrder = (id: number) =>
  request.post<OrderDTO>(`/orders/${id}/pay`)

export const cancelOrder = (id: number) =>
  request.delete<OrderDTO>(`/orders/${id}/cancel`)

// 管理员
export const getAdminOrders = (params?: { status?: string; page?: number }) =>
  request.get<PageResult<OrderDTO>>('/admin/orders', { params })
```

#### 3.2 Orders.vue 页面设计

```
订单列表页面：
┌─────────────────────────────────────────────┐
│  我的订单                                      │
│  ┌─────────────────────────────────────────┐ │
│  │ 订单号: MS202606180001 │ 2026-06-18     │ │
│  │ 电影: 肖申克的救赎 │ 1号厅 │ 19:30      │ │
│  │ 座位: A3, A4 │ 总价: 90.00 元          │ │
│  │ 状态: [待支付]  [支付] [取消]           │ │
│  ├─────────────────────────────────────────┤ │
│  │ 订单号: MS202606180002 │ 2026-06-17     │ │
│  │ 电影: 霸王别姬 │ 2号厅 │ 14:00         │ │
│  │ 座位: B5, B6 │ 总价: 70.00 元          │ │
│  │ 状态: [已支付]                           │ │
│  ├─────────────────────────────────────────┤ │
│  │ ...                                      │ │
│  └─────────────────────────────────────────┘ │
└─────────────────────────────────────────────┘
```

**交互**：
- PENDING 状态：显示「支付」按钮（灰底蓝字）和「取消」按钮（文字链接）
- PAID 状态：显示「已支付」绿色标签，无操作
- CANCELLED 状态：显示「已取消」灰色标签
- REFUNDED 状态：显示「已退款」橙色标签
- 点击行展开显示订单详情（座位信息 + 场次信息）

**状态标签颜色**：
| 状态 | el-tag type | 文字 |
|------|-------------|------|
| PENDING | warning | 待支付 |
| PAID | success | 已支付 |
| CANCELLED | info | 已取消 |
| REFUNDED | — | 已退款 |

#### 3.3 OrderManage.vue 页面设计

```
管理员订单管理：
┌─────────────────────────────────────────────┐
│  订单管理    [状态筛选: ▼全部▼]              │
│  ┌────┬────────┬────────┬──────┬──────┬───┐ │
│  │ ID │ 订单号  │ 用户   │ 金额  │ 状态  │操作│ │
│  ├────┼────────┼────────┼──────┼──────┼───┤ │
│  │ 1  │ MS...  │ admin  │ 90   │ 待支付│详情│ │
│  │ 2  │ MS...  │ user1  │ 70   │ 已支付│详情│ │
│  └────┴────────┴────────┴──────┴──────┴───┘ │
│  [上一页] 1 2 3 ... [下一页]                  │
└─────────────────────────────────────────────┘
```

管理员可：
- 按状态筛选（全部/待支付/已支付/已取消/已退款）
- 查看订单详情（弹窗）
- （视后续需求）对 PAID 订单执行退款

#### 3.4 SeatDialog.vue 流程修改

**当前流程**（模块 7）：
```
选座 → 锁定 → 确认 → POST /api/pay → 完成
```

**新流程**（模块 8）：
```
选座 → 锁定 → 确认下单 → POST /api/orders/create 
                         → 显示订单信息 + 「去支付」按钮
                         → POST /api/orders/{id}/pay
                         → 显示支付成功
```

具体改动点：
1. 「确认选座」按钮改为「确认下单」
2. 调 createOrder 成功后显示订单摘要（订单号、金额、座位）
3. 新增「去支付」按钮
4. 调 payOrder → 成功显示「支付成功」
5. 保留「取消」按钮 → 调 cancelOrder / releaseSeats

```
SeatDialog 状态扩展：
  selecting   → 选座中（当前状态）
  locking     → 锁定中（loading）
  locked      → 已锁定，显示倒计时（当前有）
  ordering    → 下单中（新增）
  ordered     → 已下单待支付（新增）
  paying      → 支付中（loading，新增）
  paid        → 已支付成功（新增）
  cancelled   → 已取消
  error       → 错误状态
```

---

### Wave 4: 安全 + 验证

| # | 任务 | 细节 |
|---|------|------|
| 4.1 | SecurityConfig | 添加 `/api/orders/**` 需认证 |
| 4.2 | 验证流程 | 完整走通：选座→下单→支付→查看→取消 |

SecurityConfig 修改：
```java
// 在 authorizeHttpRequests 链中添加
.requestMatchers("/api/orders/**").authenticated()
```

---

## 三、关键 API 数据流（完整购票流程）

```
用户操作                       前端调用                        后端处理
──────────────────────────────────────────────────────────────────────
1. 打开电影详情页              GET /api/movies/{id}
                                                    → MovieService.getById()
2. 点击「选座购票」            GET /api/movies/{id}/showtimes
                                                    → ShowtimeService.getByMovieId()
3. 选择场次                    GET /api/showtimes/{id}/seats
                                                    → SeatService.getSeatMap()
4. 选择座位（点击座位）        前端 toggle selectedIds
5. 点击「确认选座」            POST /api/seats/lock
                                      { showtimeId, seatIds }
                                                    → SeatService.lockSeats()
                                                    → 原子 batchLockAvailable
                                                    → 返回 void (固定600s倒计时)
6. 点击「确认下单」            POST /api/orders/create
                                      { showtimeId, seatIds }
                                                    → OrderService.createOrder()
                                                    → 校验 LOCKED + lockedBy
                                                    → 生成订单号
                                                    → 保存 Order + OrderItems
                                                    → 返回 OrderDTO
7. 点击「去支付」              POST /api/orders/{id}/pay
                                                    → OrderService.payOrder()
                                                    → mockPay(2s 耗时)
                                                    → confirmPayment()
                                                    → ShowSeat: LOCKED→SOLD
                                                    → Order: PENDING→PAID
                                                    → 返回 OrderDTO(status=PAID)
8. 支付成功                   显示成功页面
9. 查看订单列表                GET /api/orders/my
                                                    → OrderService.getMyOrders()
```

---

## 四、极端情况处理

| 场景 | 防护机制 |
|------|----------|
| 锁座后用户关闭浏览器 | 30s 定时任务释放 LOCKED 超时座位 |
| 锁座后下单前他人抢座 | LOCKED 状态防护（batchLockAvailable 原子操作） |
| 重复下单同一座位 | OrderItem.showSeatId UNIQUE 约束 |
| 支付超时（mockPay 耗时 2s） | mockPay 在事务外，order 保持 PENDING，可重试支付 |
| 支付确认原子失败 | @Transactional 整体回滚，Order 保持 PENDING |
| 已支付但座位 markSold 部分失败 | @Transactional 回滚，Order 仍 PENDING |
| 用户取消 PENDING 订单 | Order → CANCELLED + ShowSeat → AVAILABLE |
| 管理员退款 PAID 订单 | Order → REFUNDED + ShowSeat → AVAILABLE（后续实现） |
| SQLite 单连接 | HikariCP max-pool-size=1 天然串行化，无并发竞态 |

---

## 五、文件清单总表

### 新增文件（10 个）

| # | 路径 | 说明 |
|---|------|------|
| 1 | `backend/.../entity/Order.java` | 订单实体 |
| 2 | `backend/.../entity/OrderItem.java` | 订单项实体 |
| 3 | `backend/.../repository/OrderRepository.java` | 订单 Repository |
| 4 | `backend/.../repository/OrderItemRepository.java` | 订单项 Repository |
| 5 | `backend/.../service/OrderService.java` | 订单业务逻辑 |
| 6 | `backend/.../controller/OrderController.java` | 订单 REST 端点 |
| 7 | `backend/.../dto/response/OrderDTO.java` | 订单响应 DTO |
| 8 | `frontend/src/api/order.ts` | 前端订单 API |
| 9 | `frontend/src/api/admin/order.ts` (可选) | 管理员订单 API |
| 10 | `frontend/src/api/types/order.ts` (可选) | 订单类型定义 |

### 修改文件（7 个）

| # | 路径 | 改动 |
|---|------|------|
| 1 | `backend/.../controller/PaymentController.java` | 接入订单流程或废弃 |
| 2 | `backend/.../service/PaymentService.java` | confirmPayment 联动 Order |
| 3 | `backend/.../task/SeatLockCleanupTask.java` | 超时取消 PENDING 订单 |
| 4 | `backend/.../config/SecurityConfig.java` | 添加 `/api/orders/**` 规则 |
| 5 | `frontend/src/components/SeatDialog.vue` | 两步流程：下单→支付 |
| 6 | `frontend/src/views/user/Orders.vue` | 从占位符重写为完整页面 |
| 7 | `frontend/src/views/admin/OrderManage.vue` | 从占位符重写为完整页面 |

---

## 六、验收标准

### 功能验收

- [ ] 用户选座锁定后可创建订单（PENDING）
- [ ] 用户可对 PENDING 订单执行支付（→PAID）
- [ ] 用户可取消 PENDING 订单（→CANCELLED + 座位释放）
- [ ] 用户订单列表显示所有历史订单
- [ ] 订单详情显示座位/场次/电影信息
- [ ] 管理员订单列表可按状态筛选
- [ ] 锁座超时后自动释放座位 + 取消 PENDING 订单

### 异常流程

- [ ] 重复下单同一座位 → 400 错误提示
- [ ] 支付时座位已被释放 → 400 错误提示
- [ ] 超时后订单自动取消 → 座位释放
- [ ] 已支付订单不可取消 → 需走退款（状态等待后续）

### 权限

- [ ] 未登录访问 `/api/orders/**` → 401
- [ ] 普通用户只能看自己的订单
- [ ] 管理员可见所有订单

---

## 七、Commit 策略

```
Wave 1 完成后 → 暂不提交（依赖 Wave 2）
Wave 2 完成后 → feat(module8): add Order entity, service, controller + seat-payment integration
Wave 3 完成后 → feat(module8): implement order frontend pages (Orders, OrderManage, SeatDialog flow)
Wave 4 完成后 → 不单独提交，合入上一次
```

---

## 八、依赖图

```
前提条件:
  - ShowSeatRepository.batchLockAvailable / releaseLocked / markSold / batchReleaseExpired 已存在
  - PaymentService.mockPay / confirmPayment 已存在
  - SeatDialog.vue 已实现锁座/释放/倒计时
  - SecurityConfig 已配置 JWT Filter

执行顺序:
  Wave 1 (实体+Repo) ──→ Wave 2 (Service+Controller+改写现有模块)
                              ├──→ Wave 3 (前端 API + 页面 + 对话框流程修改)
                              └──→ Wave 4 (安全配置 + 验收)
```

## 九、下一步讨论点

开始实施前需确认：

1. **订单号生成策略**：`MS + yyyyMMdd + 6位序列` 是否 OK？序列号用 DB 自增表还是简单随机？
2. **是否保留旧 POST /api/pay**：废弃还是保留为 OrderService 的内部调用？
3. **前端流程**：SeatDialog 确认后直接展示支付按钮，还是跳转到独立支付页面？
4. **PAID 订单退款**：模块 8 是否实现退款功能，还是只做状态标记？
5. **Orders.vue 打开方式**：从首页导航进入，还是购票成功后自动跳转？
6. **订单详情 DTO**：是否需要在 OrderDTO 中嵌入 movieTitle/hallName/showDate/showTime 等展示信息？（推荐嵌入，减少前端额外请求）
