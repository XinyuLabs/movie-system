HANDOFF CONTEXT
===============

USER REQUESTS (AS-IS)
---------------------
- 为电影订票系统添加 COMPLETED 订单状态、修正支付截止逻辑以消除定时任务竞态、优化管理端退款按钮显示逻辑
- 和其他文件保持一致（null safety 风格统一）
- 接下来应该怎么完成管理员的电影管理功能
- AdminMovieController 命名直接为 MovieController
- 为什么没有 OrderController（管理端）
- 海报url我希望是直接上传图片，然后后端保存到poster目录
- 前端海报要有输入框+选择图片
- 要有提示支持 JPG/PNG，不超过 5MB
- 怎么回事，前端首页的海报加载怎么全都失败了
- git并handoff保存

GOAL
----
完成订单 COMPLETED 状态、消除支付竞态、管理员电影 CRUD、海报上传、管理端 OrderController 分离，统一代码风格。

WORK COMPLETED
--------------

### Wave 1: COMPLETED 状态 + 支付竞态修复
- **OrderRepository.java**：新增 `findByStatus(String)` + `markCompleted(Long, LocalDateTime)` 原子更新
- **OrderService.java**：
  - 新增 `completeExpiredOrders()` — 遍历 PAID 订单，场次时间已过则标记 COMPLETED
  - `payOrder()` Phase 2 截止时间从 `plusSeconds` 改为 `minusSeconds`（提前 5s 截止），消除与定时任务的竞态
  - 错误消息从「座位已过期」改为「支付已超时，请重新选座」
  - 统一新增 `Objects.requireNonNull`：
    - `createOrder` — 补了 `seatIds`
    - `payOrder` — `Items` 来自 `findByOrderId`
    - `confirmPayment` — 全部 4 个参数
    - `toDTO` — `orderShowtimeId`, `movieId`, `hallId`
    - `completeExpiredOrders` — `showtimeId`
  - 所有 `findAllById` 参数包 `Objects.requireNonNull`
  - 所有 `saveAll` 参数包 `Objects.requireNonNull`
  - 消除所有 Eclipse null type safety 警告（`Iterable<Long>` 变量声明 + `Objects.requireNonNull`）
- **SeatLockCleanupTask.java**：新增第 3 步 — `completeExpiredOrders()`

### Wave 2: 管理员电影管理 CRUD
- **MovieRequest.java**（新建）：请求 DTO，含 `@NotBlank` 验证注解
- **MovieService.java**：新增 `listAll()`, `create()`, `update()`, `delete()` 四个 CRUD 方法
- **MovieRepository.java**：新增 `findAllByOrderByCreateTimeDesc()`
- **MovieController.java**（原 AdminMovieController → 重命名）：`/api/admin/movies` CRUD 控制器
- **admin/movie.ts**（前端新建）：MovieData 接口 + CRUD API 函数
- **MovieManage.vue**：完整 CRUD 页面（表格 + 弹窗表单 + 状态标签 + 海报上传）
- Bean 名称冲突修复：`@RestController("adminMovieController")` / `@RestController("adminOrderController")`

### Wave 3: 管理端 OrderController 分离
- **admin/OrderController.java**（新建）：三个管理端端点从主 OrderController 抽出
  - `GET /api/admin/orders` — 订单列表
  - `POST /api/admin/orders/{id}/refund` — 退款
  - `POST /api/admin/orders/{id}/reject-refund` — 拒绝退款
- **OrderController.java**（主）：移除管理端端点，只保留用户端

### Wave 4: 海报上传
- **WebConfig.java**（新建）：`/posters/**` → `file:./posters/` + `classpath:/static/posters/`
- **PosterController.java**（新建）：`POST /api/admin/posters/upload` — UUID 重命名保存
- **application.properties**：新增 `multipart.max-file-size=10MB` / `max-request-size=10MB`
- **MovieManage.vue**：海报字段改为输入框 + el-upload 上传按钮，placeholder 显示提示
- 修复：WebConfig 最初只配了 `file:./posters/`，导致原有 `static/posters/` 的海报无法访问，改为双 locations

### Wave 5: 前端 COMPLETED 状态展示
- **Orders.vue**：COMPLETED 显示「已完成」标签 +「查看详情」按钮
- **Profile.vue**：同上
- **PaymentPage.vue**：COMPLETED 显示「已完成」标签
- **OrderManage.vue**：COMPLETED 显示「已完成」标签；移除 PAID 直接退款按钮，仅 REFUNDING 显示「同意退款」+「拒绝」

CURRENT STATE
-------------
- 后端：所有 OrderService CRUD、MovieService CRUD、海报上传完成，Bean 名称无冲突
- 前端：管理员电影管理页面完整，海报上传支持路径输入/文件选择双模式
- 首页海报已恢复（WebConfig 双 locations）
- 所有修改为未提交状态

PENDING TASKS
-------------
- 重启后端验证：电影 CRUD、海报上传、COMPLETED 状态、支付超时逻辑
- 评论/评价模块（Profile.vue 的「我的评论」标签页是占位符）
- 电影数据仅来自爬虫，管理员新增后需在首页可见
- `posters/` 目录已建，上传后重启验证海报访问

KEY FILES
---------
- backend/.../service/OrderService.java：核心业务逻辑 + 统一 requireNonNull
- backend/.../service/MovieService.java：CRUD 方法
- backend/.../controller/admin/MovieController.java：管理员电影 CRUD
- backend/.../controller/admin/OrderController.java：管理员订单管理
- backend/.../controller/admin/PosterController.java：海报上传
- backend/.../config/WebConfig.java：静态资源映射
- backend/.../dto/request/MovieRequest.java：电影请求 DTO
- backend/.../repository/MovieRepository.java：新增查询方法
- frontend/src/views/admin/MovieManage.vue：电影管理 CRUD 页面
- frontend/src/api/admin/movie.ts：电影管理 API
- frontend/src/views/admin/OrderManage.vue：订单管理（COMPLETED + 退款按钮优化）
- frontend/src/views/user/Orders.vue / Profile.vue / PaymentPage.vue：COMPLETED 状态

IMPORTANT DECISIONS
-------------------
- **COMPLETED 状态**：PAID 订单场次结束后自动标记，用于评论权限校验，不触发任何定时任务清理
- **支付截止点**：`lockedAt + 10min - 5s`，早于定时任务 `lockedAt + 10min` 清理，消除竞态
- **NOT NULL 守卫统一**：所有 public 方法参数、`findAllById`/`findById`/`saveAll` 参数统一 `Objects.requireNonNull`
- **海报存储**：外部目录 `./posters/`（上传）+ classpath `static/posters/`（爬虫原文件），前者优先
- **Bean 命名**：admin 包控制器与主包相同类名时，用 `@RestController("adminXxxController")` 显式命名防止冲突
- **管理端控制器**：与用户端分属不同包（`controller.admin`），保持 `HallController`/`ShowtimeController` 的统一命名模式

EXPLICIT CONSTRAINTS
--------------------
- 开发使用 SQLite，生产为 MySQL+Redis。HikariCP pool=1，无 Redis，无 MQ
- 后端是时间唯一权威，前端倒计时仅 UI 提示
- EXPIRY_BUFFER_SECONDS = 5，LOCK_DURATION_MINUTES = 10
- COMPLETED 是最终态，PAID → COMPLETED 单向流转

CONTEXT FOR CONTINUATION
------------------------
- 项目位于 D:\Code\Projects\movie-system
- 后端 Spring Boot，前端 Vue 3 + TypeScript + Element Plus，Python 爬虫模块
- 订单/支付/退款全流程 + 电影管理 CRUD + 海报上传已实现
- 下次继续建议：重启后端验证海报上传 + 电影 CRUD + COMPLETED 状态全流程
