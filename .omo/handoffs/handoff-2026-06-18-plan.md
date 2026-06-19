HANDOFF CONTEXT
===============
日期: 2026-06-18
生成方式: 完整项目回顾（codegraph + git + 历史 handoff + 源码扫描）

USER REQUESTS (AS-IS)
---------------------
- 回顾项目，handoff和plan
- 当前会话背景：上次完成 seat/payment 模块修复（Issue 1-7），正在讨论 Issue 8（订单模块设计）

GOAL
----
生成完整的项目全景图 + 模块 8（订单+支付）执行计划，为后续开发提供清晰的上下文。

---

一、项目概览
===========

1.1 项目定位
------------
电影票在线购票系统（类猫眼/淘票票），包含：
- 用户端：首页浏览、电影详情、选座购票、订单管理
- 管理端：电影 CRUD、影厅管理、排片管理、订单管理、用户管理
- 爬虫：从豆瓣抓取电影数据
- 测试：Playwright E2E 自动化测试

1.2 技术栈
----------
| 层 | 技术 | 版本 |
|---|------|------|
| 后端框架 | Spring Boot | 3.5.14 |
| 语言 | Java | 17 |
| ORM | Spring Data JPA / Hibernate | 6.x |
| 安全 | Spring Security + JWT (jjwt) | - |
| 数据库 | SQLite (借助社区方言) | - |
| 连接池 | HikariCP (max-pool-size=1) | - |
| DDL | spring.jpa.hibernate.ddl-auto=update | - |
| 前端框架 | Vue 3 + TypeScript + Vite | 8.x |
| UI 库 | Element Plus | 2.14 |
| 状态管理 | Pinia | 3.x |
| 路由 | vue-router | 4.2 |
| 图表 | ECharts | 6.1 |
| HTTP | Axios (含拦截器自动注入 Token) | - |
| 爬虫 | Python + Playwright | - |
| 测试 | Python + pytest + Playwright | - |

1.3 目录结构
------------
```
movie-system/
├── backend/                     # Spring Boot 后端
│   └── src/main/java/com/movie/system/
│       ├── MovieSystemApplication.java    # 启动类 (@EnableScheduling)
│       ├── common/                        # Result, PageResult 统一响应
│       ├── config/                        # SecurityConfig (CORS/JWT/Session)
│       ├── controller/                    # MovieController, SeatController, PaymentController
│       │   └── admin/                     # AdminMovieController, HallController, ShowtimeController
│       ├── dto/
│       │   ├── request/                   # LoginRequest, RegisterRequest, HallRequest, ShowtimeRequest
│       │   └── response/                  # MovieDTO, SeatDTO, ShowtimeDTO, HallDTO, UserDTO, OrderDTO
│       ├── entity/                        # User, Movie, Hall, Showtime, Seat, ShowSeat (Order, OrderItem, Review 预定义)
│       ├── exception/                     # GlobalExceptionHandler, JwtAuthenticationEntryPoint
│       ├── repository/                    # JPA Repository 接口
│       ├── security/                      # JwtUtil, JwtAuthFilter
│       ├── service/                       # MovieService, SeatService, PaymentService, ShowtimeService, HallService, AuthService
│       └── task/                          # SeatLockCleanupTask (@Scheduled 30s)
├── frontend/                    # Vue 3 前端
│   └── src/
│       ├── api/                           # seat.ts, movie.ts, auth.ts, pay.ts, order.ts
│       │   └── admin/                     # hall.ts, showtime.ts, movie.ts
│       ├── components/                    # SeatMap.vue, SeatDialog.vue, MovieCard.vue, BannerCarousel.vue
│       ├── layouts/                       # UserLayout.vue, AdminLayout.vue
│       ├── router/                        # index.ts (所有路由定义 + 守卫)
│       ├── stores/                        # auth.ts (Pinia)
│       ├── types/                         # movie.ts, hall.ts, etc.
│       ├── utils/                         # request.ts (Axios 实例 + 拦截器)
│       └── views/
│           ├── auth/                      # Login.vue, Register.vue
│           ├── user/                      # Home.vue, MovieDetail.vue, Orders.vue, Profile.vue
│           └── admin/                     # Dashboard.vue, MovieManage.vue, HallManage.vue, ShowtimeManage.vue, OrderManage.vue, UserManage.vue
├── scraper/                     # Python Playwright 爬虫
│   ├── main.py                  # 入口 + 爬取主流程 (断点续爬)
│   ├── spider.py                # Playwright 浏览器管理 + 页面获取 + 海报下载
│   ├── parser.py                # HTML 解析 (BeautifulSoup)
│   ├── config.py                # 目标URL、请求延迟等配置
│   ├── utils.py                 # JSON 文件读写工具
│   └── import.py                # 从 JSON 导入到后端 API
├── tests/                       # Playwright E2E 测试
│   ├── conftest.py              # 共享 fixture (前端页面对象)
│   ├── test_admin_login.py      # 管理员登录测试
│   ├── test_hall_manage.py      # 影厅 CRUD 测试
│   └── test_showtime_manage.py  # 排片 CRUD 测试
└── .omo/                        # 工作流管理
    ├── handoffs/                # 10 份历史 handoff 文件
    ├── plans/                   # 7 份执行计划
    └── module7-retrospective.md # 模块 7 开发回顾
```

---

二、完成进度（模块 1-7 ✅）
=========================

| 模块 | 内容 | 状态 | 说明 |
|------|------|------|------|
| 1 | 脚手架 | ✅ | 前后端可启动，API 代理调通，SQLite 数据库生成 |
| 2 | 数据库设计 | ✅ | 所有实体定义，JPA Repository 接口 |
| 3 | JWT 认证 | ✅ | 注册/登录/Token/JWT Filter/路由守卫/Axios 拦截器 |
| 4 | 电影浏览 | ✅ | 电影列表/详情/搜索/分页/分类筛选 |
| 5 | 管理员电影 CRUD | ✅ | 增删改查 + 海报上传 |
| 6 | 影厅 + 排片管理 | ✅ | 影厅 CRUD（自动生成座位）、排片 CRUD（含冲突检测）、E2E 测试 |
| 7 | 可视化选座 | ✅ | SeatMap 网格 + SeatDialog 弹窗 + 锁座/释放 + 10分钟倒计时 + 30s 定时清理 |
| 8 | 订单 + 模拟支付 | 🔲 待开始 | 本次重点目标 |
| 9 | 电影评论评分 | 🔲 | 依赖模块 8 |
| 10 | 数据统计大屏 | 🔲 | 依赖模块 8 的订单数据 |
| 11 | 个人中心 | 🔲 | |
| 12 | 收尾增强 | 🔲 | 暗黑模式/二维码/响应式/简历 |

---

三、当前最新状态
==============

3.1 Git 状态
------------
最新 commit: `6247834` — "module7: 可视化选座前端 SeatMap + SeatDialog + 弹窗式选座流程"
14 个 commits 从初始搭建至今。

当前工作区有 **9 modified + 4 untracked** => **上次会话的 seat/payment 修复未提交**：

modified:
- SeatController.java — releaseSeats 增加 JWT 校验
- ShowSeat.java — 移除 expiresAt 冗余字段
- ShowSeatRepository.java — 新增 batchLockAvailable, markSold, batchReleaseExpired, deleteByShowtimeId
- SeatService.java — lockSeats 改为批量原子 UPDATE，移除懒清理
- ShowtimeService.java — delete 级联清理 show_seat
- seat.ts — pay API 封装
- SeatDialog.vue — 动态票价 + 固定 600s 倒计时
- SeatMap.vue — 微调
- MovieDetail.vue — 选座时传递票价

untracked:
- PaymentController.java (新文件)
- PaymentService.java (新文件)
- pay.ts (新文件)
- movie-system.db (前端目录下，应该是运行产生的)

3.2 数据库
----------
数据库 SQLite，JPA `ddl-auto=update`（自动建表/加列）。
ShowSeat 表的 `expiresAt` 字段已被移除（上次决定冗余移除）。
HikariCP max-pool-size=1（SQLite 不支持并发写）。

3.3 API 端点总览
----------------
```
公开（无需登录）:
  GET  /api/movies?page=&pageSize=&genre=&keyword=   → 电影分页列表
  GET  /api/movies/top                                → Top5 评分最高
  GET  /posters/**                                     → 海报静态文件

认证相关:
  POST /api/auth/register                             → 注册
  POST /api/auth/login                                → 登录
  GET  /api/auth/me                                   → 当前用户信息

需登录:
  GET  /api/movies/{id}                               → 电影详情
  GET  /api/movies/{movieId}/showtimes                → 某电影的所有场次
  GET  /api/showtimes/{showtimeId}/seats              → 场次座位图
  POST /api/seats/lock    {showtimeId, seatIds}        → 锁定座位
  POST /api/seats/release {showtimeId, seatIds}        → 释放座位
  POST /api/pay          {showtimeId, seatIds, amount} → 支付

管理员 (需要 ADMIN 角色):
  GET/POST/PUT/DELETE /api/admin/movies/*             → 电影 CRUD
  GET/POST/PUT/DELETE /api/admin/halls/*              → 影厅 CRUD
  GET/POST/PUT/DELETE /api/admin/showtimes/*          → 排片 CRUD
  GET /api/admin/orders/*                             → 订单管理（占位）
  POST /api/admin/upload                              → 海报上传

尚未实现（计划中）:
  POST /api/orders/create                             → 创建订单
  GET  /api/orders/my                                 → 用户订单列表
  GET  /api/orders/{id}                               → 订单详情
  PUT  /api/orders/{id}/pay                           → 支付订单
  DELETE /api/orders/{id}/cancel                      → 取消订单
  GET  /api/movies/{id}/reviews                       → 评论列表
  POST /api/movies/{id}/reviews                       → 发表评论
  GET  /api/admin/statistics/*                        → 数据统计
  GET/PUT /api/users/profile                          → 个人中心
```

3.4 前端路由
------------
```
/login            → Login.vue      （公开）
/register         → Register.vue   （公开）
/                 → Home.vue       （UserLayout，需登录）
/movie/:id        → MovieDetail.vue（需登录）
/orders           → Orders.vue     （占位，将在模块8实现）
/profile          → Profile.vue    （占位，将在模块11实现）
/admin            → Dashboard.vue  （AdminLayout，需ADMIN角色）
/admin/movies     → MovieManage.vue
/admin/halls      → HallManage.vue
/admin/showtimes  → ShowtimeManage.vue
/admin/orders     → OrderManage.vue（占位，将在模块8实现）
/admin/users      → UserManage.vue
```

3.5 关键架构决策
----------------
1. **座位锁定三防机制**：1) 前端主动释放（弹窗关闭/取消）2) 每次锁座前清理过期 3) @Scheduled 30s 定时任务兜底
2. **前端倒计时纯 UI 提示**：固定 600 秒本地计数器，不用客户端时钟，后端是唯一时间权威
3. **错误处理**：Service 抛 IllegalArgumentException → GlobalExceptionHandler 统一返回 400 + 中文消息
4. **Long vs long**：全 Service 层使用 Long + Objects.requireNonNull()（阿里规范、JPA 一致性）
5. **外键策略**：不设 JPA 外键约束（SQLite 兼容性），Service 层手动关联查询
6. **支付**：mockPay（sleep 2s 模拟网关）不在 @Transactional 内，confirmPayment 单独 @Transactional
7. **批量锁座**：batchLockAvailable 用 IN 子句原子 UPDATE，配合 affectedRows 判断

---

四、当前架构数据流
================

```
用户视角操作链（完整购票流程）：

首页 Home.vue
  ├── 顶部轮播 BannerCarousel（Top5 电影）
  ├── 分类筛选 + 搜索
  ├── 电影卡片网格 MovieCard（点击进入详情）
  └── 分页

电影详情 MovieDetail.vue
  ├── 海报 + 基本信息
  ├── 🎫 选座购票按钮
  │     └── 弹窗①: 场次列表（日期/时间/影厅/票价）
  │           └── 选场次 → 弹窗②: SeatDialog
  │                 ├── SeatMap 渲染座位网格
  │                 ├── 选座 → POST /api/seats/lock
  │                 ├── 10分钟倒计时（固定600s本地计数器）
  │                 ├── 确认 → POST /api/pay → 应该创建订单（模块8）
  │                 └── 取消/关闭 → POST /api/seats/release
  └── 评论区（预留，模块9）

订单列表 Orders.vue（模块8实现）
个人中心 Profile.vue（模块11实现）

管理员视角：
Dashboard.vue → Movie/Hall/Showtime/Order/User 管理
  ├── MovieManage: el-table + el-dialog CRUD + 海报上传
  ├── HallManage: el-table + el-dialog CRUD（新建自动生成座位）
  ├── ShowtimeManage: el-table + el-dialog CRUD（含时间冲突检测）
  ├── OrderManage: 列表查看（模块8实现完整功能）
  └── UserManage: 列表查看
```

---

五、历史遗留问题总结
==================

以下是从历史 handoff 和会话中提取的未解决/需关注的问题：

| # | 问题 | 模块 | 优先级 |
|---|------|------|--------|
| 1 | Order entity 与 ShowSeat 的状态机联动设计 | 8 | 🔴 最高 |
| 2 | 高并发下单座位超卖防护 | 8 | 🔴 最高 |
| 3 | 部分支付成功补偿（座位部分 markSold 失败） | 8 | 🟠 高 |
| 4 | 订单超时与座位自动释放协作策略 | 8 | 🟠 高 |
| 5 | 订单号生成策略 | 8 | 🟡 中 |
| 6 | 管理员 OrderManage.vue 目前是空占位符 | 8 | 🟡 中 |
| 7 | Orders.vue 前端用户订单页是空占位符 | 8 | 🟡 中 |
| 8 | 数据统计依赖订单数据（模块10依赖模块8） | 10 | 🟢 低 |
| 9 | 没有 DevTools，后端改动后需手动重启 | - | 🟢 低 |

---

六、模块 8 执行计划（订单 + 模拟支付）
===================================

6.1 设计概览
------------

```
状态机：座位状态 ↔ 订单状态联动

用户选座锁座:
  ShowSeat: AVAILABLE → LOCKED (lockedBy=userId, lockedAt=now)
  
用户确认下单:
  Order: PENDING → 创建订单
  ShowSeat: LOCKED → SOLD (确认后不可取消)

支付:
  Order: PENDING → PAID
  ShowSeat: SOLD (不动)

用户取消(锁定期内):
  Order: CANCELLED
  ShowSeat: SOLD → AVAILABLE（释放）

超时（锁定期10分钟到）:
  Order: CANCELLED
  ShowSeat: LOCKED → AVAILABLE（定时任务清理）

管理员取消已支付:
  Order: PAID → REFUNDED
  ShowSeat: SOLD → AVAILABLE
```

6.2 新建实体
------------
```
Order:
  id            Long (PK)
  orderNo       String(32) — 订单号，如 "MS202606180001"
  userId        Long — 关联 User
  showtimeId    Long — 关联 Showtime
  totalPrice    Double — 总价
  status        String — PENDING / PAID / CANCELLED / REFUNDED
  paidAt        LocalDateTime — 支付时间（可为 null）
  createdAt     LocalDateTime
  updatedAt     LocalDateTime

OrderItem:
  id            Long (PK)
  orderId       Long — 关联 Order
  showSeatId    Long — 关联 ShowSeat（唯一约束避免重复支付）
  price         Double — 此座位的票价
```

6.3 后端新增/修改文件
---------------------
```
新文件:
  entity/Order.java           — 订单实体
  entity/OrderItem.java       — 订单项实体
  repository/OrderRepository.java
  repository/OrderItemRepository.java
  service/OrderService.java   — 创建订单、支付确认、取消
  controller/OrderController.java — 订单 REST API
  dto/request/CreateOrderRequest.java
  dto/response/OrderDTO.java
  dto/response/OrderItemDTO.java

修改文件:
  controller/PaymentController.java — 接入订单：pay → 创建Order → 支付 → 更新Order状态
  service/PaymentService.java       — confirmPayment 改为同时更新 Order + ShowSeat
  security/SecurityConfig.java      — 添加 /api/orders/** 需登录
  task/SeatLockCleanupTask.java     — 清理时同步取消关联的 PENDING 订单
```

6.4 API 接口设计
-----------------
```
POST /api/orders/create
  Body: { showtimeId, seatIds }
  流程: 检查座位仍LOCKED且lockedBy=当前用户 → 创建Order(PENDING) + OrderItems → 返回orderId
  注意: 此时座位保持LOCKED，支付后改为SOLD

GET /api/orders/my
  当前用户的订单列表（按时间倒序）

GET /api/orders/{id}
  订单详情（含 OrderItems + 座位/电影/场次信息）

POST /api/orders/{id}/pay
  流程: 检查订单为PENDING → mockPay → 更新Order为PAID + paidAt=now → ShowSeat改为SOLD
  注意: 需要对所有 ShowSeat 原子更新（已在前次会话实现了 markSold）
  失败处理: 部分座位 markSold 失败 → 整体回滚（@Transactional），返回错误

DELETE /api/orders/{id}/cancel
  流程: 检查订单为PENDING → 更新Order为CANCELLED → ShowSeat释放为AVAILABLE
  注意: 只有PENDING状态可取消，PAID需走退款

（管理员）
GET /api/admin/orders
  所有订单列表（支持状态筛选、日期范围）
```

6.5 前端修改文件
-----------------
```
修改/新建文件:
  api/order.ts                  — 新建：createOrder, getMyOrders, getOrderDetail, payOrder, cancelOrder
  views/user/Orders.vue         — 重写：订单列表 + 订单详情展开（el-table + el-tag 状态标签）
  views/admin/OrderManage.vue   — 重写：管理员订单列表（el-table 全部订单 + 状态筛选）
  components/PaymentDialog.vue  — 新建（可选）：支付确认弹窗（原 SeatDialog 确认后弹出）
  --- 或直接在 SeatDialog 中嵌入选座确认 → 下单 → 支付的流程

修改已有文件:
  components/SeatDialog.vue     — 确认选座后改为调 createOrder（不再直接走 pay）
                                流程: 锁座 → 确认下单 → 弹支付确认 → 调 payOrder
  views/user/MovieDetail.vue    — 无需改动（SeatDialog 内部流程变更）
```

6.6 执行波次
-------------
```
Wave 1: 后端实体 + Repository
  - 创建 Order.java、OrderItem.java 实体
  - 创建 OrderRepository、OrderItemRepository

Wave 2: 后端 Service + Controller
  - OrderService（createOrder / payOrder / cancelOrder / getMyOrders / getOrderDetail）
  - OrderController（5个 REST 端点）
  - 修改 PaymentController 接入订单流程
  - 修改 SeatLockCleanupTask 联动取消 PENDING 订单

Wave 3: 前端 API + 页面
  - api/order.ts
  - Orders.vue（用户订单页面）
  - OrderManage.vue（管理员订单页面）
  - SeatDialog.vue 接入下单流程

Wave 4: 安全配置 + 验证
  - SecurityConfig 添加 /api/orders/**
  - 端到端流程验证：选座 → 下单 → 支付 → 查看订单 → 取消订单
```

6.7 极端情况处理策略
-------------------
```
Case 1: 锁座后用户关闭浏览器
  → 30s 定时任务释放 LOCKED 超过10分钟的座位
  → 没有 Order 创建，无需额外处理

Case 2: 用户锁座后下单，没支付就关闭
  → Order 状态为 PENDING，座位 LOCKED
  → 定时任务发现 PENDING 订单关联的 LOCKED 座位超时：
    方案 A: 定时任务也扫描超时 PENDING 订单，自动取消+释放
    方案 B: 前端订单页显示 "待支付"，用户可主动取消
  → 推荐: 两者都要（方案A兜底 + 方案B用户体验）

Case 3: 用户支付成功但后端 markSold 部分失败
  → @Transactional 整体回滚，Order 仍为 PENDING
  → 用户重试支付，或者系统自动重试 markSold
  → 需要记录重试次数，3次失败后转人工

Case 4: 并发下单同一座位
  → 座位在锁座阶段已通过 LOCKED 状态防护
  → 下单阶段检查 seatIds 是否仍全部 LOCKED by 当前用户
  → markSold 使用原子 UPDATE ... WHERE seat_id IN (...) AND status='LOCKED' AND locked_by=?
  → 如果 affected rows < seatIds.size()，回滚事务

Case 5: 管理员取消已支付订单
  → Order 从 PAID → REFUNDED（资金原路退回，模拟）
  → ShowSeat 从 SOLD → AVAILABLE
  → 需要新增 REFUNDED 状态
```

---

七、模块 8 执行顺序依赖图
=========================

```
前提: 模块 7 已完成（SeatMap/SeatDialog/锁座/释放/支付前置API）

Wave 1: Order + OrderItem 实体 + Repository
  └── 无外部依赖
    
Wave 2: OrderService + OrderController
  └── 依赖 Wave 1
  └── 需对接 ShowSeatRepository (batchLockAvailable 已存在)
  └── 需修改 PaymentController / PaymentService
  └── 需修改 SeatLockCleanupTask
    
Wave 3: 前端订单页面
  └── 依赖 Wave 2（后端 API 就绪）
  └── 需修改 SeatDialog.vue 流程
    
Wave 4: 安全 + 验证
  └── 依赖 Wave 2 + Wave 3
    
推荐顺序: Wave 1 → Wave 2 → Wave 3 → Wave 4
```

---

八、关键注意事项
===============

1. **数据库 DDL**：SQLite + `ddl-auto=update`，新增 Order/OrderItem 实体后 JPA 会自动建表，无需手动 SQL
2. **HikariCP max-pool-size=1**：SQLite 不支持并发写，所有 DB 操作实际串行化，天然避免并发竞态
3. **事务边界**：支付流程中 mockPay（sleep 2s）必须在 @Transactional 之外，只有最后的写操作在事务内
4. **订单号生成**：建议用 `MS` + `yyyyMMdd` + `6位自增序列`（如 MS20260618000001），可用 Redis 或 DB 表维护序列号
5. **前端 SeatDialog 流程变更**：当前确认后直接调 POST /api/pay，需改为两步：先 createOrder → 再 payOrder
6. **用户 Orders.vue** 当前是空占位符（显示"模块8实现"），OrderManage.vue 也是空占位符
7. **无 DevTools**：每次后端改动需手动重启 Java 进程生效

---

九、参考文件清单
===============

关键源文件：
- `backend/.../entity/ShowSeat.java` — 座位状态字段（status/lockedBy/lockedAt），核心状态机
- `backend/.../repository/ShowSeatRepository.java` — 所有原子 DB 操作（batchLockAvailable/markSold/batchReleaseExpired）
- `backend/.../service/SeatService.java` — 锁座/释放/获取座位图核心逻辑
- `backend/.../service/PaymentService.java` — mockPay + confirmPayment(@Transactional)
- `backend/.../controller/PaymentController.java` — 预校验→支付→确认的完整流程
- `backend/.../task/SeatLockCleanupTask.java` — 30s 定时清理过期锁
- `backend/.../config/SecurityConfig.java` — 所有安全规则
- `frontend/src/components/SeatDialog.vue` — 前端选座弹窗（锁座→倒计时→下单/释放）
- `frontend/src/components/SeatMap.vue` — 座位网格渲染组件
- `frontend/src/api/seat.ts` — 座位 API 封装
- `frontend/src/api/pay.ts` — 支付 API 封装（上次新增）
- `frontend/src/views/user/MovieDetail.vue` — 集成了场次选择+选座弹窗
- `frontend/src/views/user/Orders.vue` — 待实现的用户订单页
- `frontend/src/views/admin/OrderManage.vue` — 待实现的管理员订单页

历史 handoff 参考：
- `.omo/handoffs/handoff-2026-06-18-seat-payment.md` — 上次完整会话上下文（seat/payment 修复）
- `.omo/handoffs/handoff-2026-06-17-full.md` — 模块 7 完成后的全景 handoff
- `.omo/handoffs/handoff-2026-06-16-module7.md` — 模块 7 后端完成后的 handoff
- `.omo/module7-retrospective-2026-06-16.md` — 模块 7 开发回顾（含 10 个 Q&A）
- `.omo/plans/module-plans.md` — 全 12 个模块的完整执行计划

学习文档：
- `C:\Users\ASUS\Documents\Markdown\movie-system.md` — 2990行，含 24 个 mermaid 图
