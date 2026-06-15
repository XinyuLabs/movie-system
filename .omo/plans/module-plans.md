# 模块详细执行计划

> 本文档包含每个模块的 Step-by-Step 执行计划。
> 当你准备开始某个模块时，照着对应的计划一步步做即可。

---

## 模块 1 — 脚手架搭建与验证

**目标**：确保前后端都能正常启动，Hello World 跑通

### 步骤

```
1. 后端验证
   └─ 配置 Maven (如未装) → 运行 mvn spring-boot:run
   └─ 确认 http://localhost:8080 可访问
   └─ 确认 movie-system.db 数据库文件已创建

2. 前端验证
   └─ 运行 pnpm dev
   └─ 确认 http://localhost:5173 打开看到页面
   └─ 测试路由：/login, /register, /admin 均正常跳转

3. 连通测试
   └─ 后端写一个测试接口 HelloController
   └─ 前端调 /api/hello 确认代理转发正常
```

### 产出
- [x] 后端启动无报错
- [x] 前端启动无报错
- [x] API 代理调通
- [x] SQLite 数据库文件生成

> **状态：✅ 已完成**

---

## 模块 2 — 数据库设计与实体创建

**目标**：定义所有数据表，JPA 实体，Repository

### 要创建的文件

```
后端：
  entity/User.java
  entity/Movie.java
  entity/Category.java
  entity/Hall.java
  entity/Seat.java
  entity/Showtime.java
  entity/ShowSeat.java
  entity/Order.java
  entity/OrderItem.java
  entity/Review.java
  repository/ 下对应每个实体的 Repository 接口
  resources/data.sql（可选初始数据）
```

### ER 关系

```
Category ──1:N──> Movie
Movie ────1:N──> Review ──N:1── User
Movie ────1:N──> Showtime ──N:1── Hall
Hall ─────1:N──> Seat
Showtime ─1:N──> ShowSeat ──N:1── Seat
User ─────1:N──> Order
Order ────1:N──> OrderItem ──N:1── ShowSeat
```

### 关键字段

**User**: id, username, password, nickname, email, avatar, role(USER/ADMIN), status, created_at, updated_at
**Movie**: id, title, poster_url, description, duration(min), release_date, language, category_id, rating, status
**Category**: id, name
**Hall**: id, name, rows, cols
**Seat**: id, hall_id, row_label, col_label, type(standard/vip)
**Showtime**: id, movie_id, hall_id, start_time, end_time, price, date
**ShowSeat**: id, showtime_id, seat_id, status(AVAILABLE/LOCKED/SOLD), locked_at, locked_by
**Order**: id, user_id, order_no, status, total_price, paid_at, created_at
**OrderItem**: id, order_id, show_seat_id, price
**Review**: id, user_id, movie_id, rating, content, created_at

### 学习要点
- @Entity, @Table, @Id, @GeneratedValue
- @ManyToOne, @OneToMany, @JoinColumn
- JpaRepository 基本用法
- LocalDateTime 日期类型处理

> **状态：✅ 已完成（User, Movie, Hall, Showtime 实体；Seat, ShowSeat, Order, OrderItem, Review 待后续按需创建）**

---

## 模块 3 — 用户认证 (JWT)

**目标**：注册、登录、JWT 发放、Spring Security 集成

### 要创建的文件

```
后端：
  security/JwtTokenProvider.java
  security/JwtAuthenticationFilter.java
  security/UserDetailsServiceImpl.java
  config/SecurityConfig.java
  controller/AuthController.java
  service/AuthService.java, UserService.java
  dto/request/LoginRequest.java, RegisterRequest.java
  dto/response/LoginResponse.java, UserDTO.java
  exception/GlobalExceptionHandler.java
  exception/BusinessException.java

前端：
  api/auth.ts
  更新 views/auth/Login.vue
  更新 views/auth/Register.vue
  更新 router/index.ts（添加路由守卫）
```

### API 接口

```
POST /api/auth/register  → {username, password, nickname} → {token, user}
POST /api/auth/login     → {username, password} → {token, user}
GET  /api/auth/me        → (Header: Authorization) → user info
```

### 学习要点
- BCryptPasswordEncoder
- JWT 生成 (JJWT) 和校验
- Spring Security FilterChain
- @PreAuthorize 角色控制
- 前端路由守卫 beforeResolve
- Axios 拦截器注入 Token

> **状态：✅ 已完成（JWT 登录/注册、Spring Security 配置、路由守卫、Axios 拦截器）**

---

## 模块 4 — 电影浏览与搜索

**目标**：公共 API + 前端电影列表/详情

### 要创建的文件

```
后端：
  controller/MovieController.java
  service/MovieService.java
  dto/response/MovieDTO.java, MovieDetailDTO.java

前端：
  api/movie.ts
  types/movie.ts
  更新 views/user/Home.vue（电影卡片网格）
  更新 views/user/MovieDetail.vue
```

### API 接口

```
GET /api/movies?page=1&pageSize=10&categoryId=&keyword=  → 分页列表
GET /api/movies/{id}  → 电影详细信息（含场次）
GET /api/categories   → 分类列表
```

### 学习要点
- Spring Data JPA 分页 (Pageable, Page)
- Specification 动态查询
- DTO 设计模式（不暴露实体）
- Vue 列表渲染 + Element Plus 分页组件
- 图片懒加载
- 搜索防抖

> **状态：✅ 已完成（电影列表/详情/搜索 API、Home.vue 首页、MovieDetail.vue 详情页、豆瓣数据导入）**

---

## 模块 5 — 管理员：电影管理 CRUD

**目标**：管理员对电影增删改查，含海报上传

### 要创建的文件

```
后端：
  controller/admin/AdminMovieController.java
  service/AdminMovieService.java

前端：
  api/admin/movie.ts
  更新 views/admin/MovieManage.vue
```

### API 接口

```
GET    /api/admin/movies  → 电影列表（含搜索）
POST   /api/admin/movies  → 新增电影
PUT    /api/admin/movies/{id} → 修改
DELETE /api/admin/movies/{id} → 删除
POST   /api/admin/upload   → 上传海报图片
```

### 学习要点
- el-table 表格 + el-form 表单 + el-dialog 弹窗
- 文件上传组件 (el-upload)
- @PreAuthorize("hasRole('ADMIN')") 权限控制
- MultipartFile 处理

> **状态：✅ 已完成（MovieManage.vue 电影 CRUD、海报上传）**

---

## 模块 6 — 影厅管理与排片

**目标**：影厅座位布局设计、场次排片

### 要创建的文件

```
后端：
  controller/admin/AdminHallController.java
  controller/admin/AdminShowtimeController.java
  service/HallService.java, ShowtimeService.java
  dto/request/CreateHallRequest.java
  dto/response/HallDTO.java

前端：
  api/admin/hall.ts, api/admin/showtime.ts
  更新 views/admin/HallManage.vue
  更新 views/admin/ShowtimeManage.vue
```

### API 接口

```
影厅：
  GET    /api/admin/halls
  POST   /api/admin/halls          → {name, rows, cols, seats: [...]}
  PUT    /api/admin/halls/{id}
  DELETE /api/admin/halls/{id}

排片：
  GET    /api/admin/showtimes
  POST   /api/admin/showtimes      → {movieId, hallId, startTime, price}
  PUT    /api/admin/showtimes/{id}
  DELETE /api/admin/showtimes/{id}
```

### 学习要点
- 座位布局 JSON 设计（二维数组或平铺列表）
- 排片时间冲突检测 SQL
- 级联创建（创建影厅时批量生成座位）
- 前端座位布局可视化编辑（点选行列快速生成）

> **状态：✅ 已完成（Hall + Showtime 完整 CRUD，前端 el-table/el-dialog/el-select/el-date-picker/el-time-picker）**
>
> **实际实现 vs 计划差异**：
> - 管理端路径 `/api/admin/halls` 和 `/api/admin/showtimes`（而非 `AdminHallController`）
> - 不设 JPA 外键关联，手动 Service 层 `attachNames` 填充 movieTitle/hallName
> - E2E 测试通过 JS evaluate 操作 Vue 组件，绕过 Element Plus 面板交互
> - `seatMap` JSON 预留，当前阶段允许 null，使用 rows/cols 数字生成规格化座位网格

---

## 模块 7 — 可视化选座 ⭐ 亮点

**目标**：Canvas/Div 绘制座位图，锁定+购买流程

### 要创建的文件

```
后端：
  service/SeatService.java        → 座位状态查询、锁定
  service/OrderService.java       → 创建订单
  controller/SeatController.java  → 选座相关接口
  controller/OrderController.java → 订单接口

前端：
  components/SeatMap.vue          → 核心组件 ⭐
  更新 views/user/SeatSelection.vue
  更新 views/user/Checkout.vue（确认订单页）
```

### API 接口

```
GET   /api/showtimes/{id}/seats       → 场次所有座位状态
POST  /api/orders/lock-seats          → {showtimeId, seatIds} → 锁定10分钟
POST  /api/orders/create              → {showtimeId, seatIds} → 创建订单
```

### 选座组件实现方案 (两种选一种)

**方案 A：纯 Div + CSS Grid（推荐新手）**
- 每行一个 div，display: grid
- 座位颜色：绿=可选，黄=选中，灰=已售，红=锁定
- 点击切换状态

**方案 B：Canvas 绘制（面试更加分）**
- 用 canvas drawRect/drawCircle
- 支持缩放 zoom、拖拽 pan
- 性能更好，适合大厅

### 座位锁定防超卖逻辑

```
用户选中座位 → POST /lock-seats
  └─ 后端用 @Transactional + synchronized 或悲观锁
  └─ 设置 ShowSeat.status = LOCKED, locked_at = now, locked_by = userId
  └─ 定时任务：每1分钟扫描过期锁定（超过10分钟自动释放）
创建订单 → ShowSeat.status = SOLD
取消订单 → ShowSeat.status = AVAILABLE
```

### 学习要点
- 并发控制（悲观锁 @Lock(PESSIMISTIC_WRITE)）
- 定时任务 @Scheduled
- Canvas 绘制交互
- 组件通信（props + emit）
- 倒计时组件（Element Plus el-progress circle）

---

## 模块 8 — 订单与模拟支付

**目标**：订单列表、支付流程、二维码电子票

### 要创建的文件

```
后端：
  service/OrderService.java（扩展）
  controller/OrderController.java（扩展）
  controller/admin/AdminOrderController.java
  dto/response/OrderDTO.java

前端：
  api/order.ts
  更新 views/user/Orders.vue
  创建 views/user/PaymentSuccess.vue
  更新 views/admin/OrderManage.vue
```

### API 接口

```
GET    /api/orders/my              → 当前用户的订单列表
GET    /api/orders/{id}            → 订单详情
POST   /api/orders/{id}/pay        → 模拟支付（状态改为 PAID）
DELETE /api/orders/{id}/cancel     → 取消订单（释放座位）
GET    /api/admin/orders           → 管理员查看所有订单
```

### 学习要点
- 枚举订单状态机
- @Transactional 事务管理
- 模拟支付回调
- element-plus 步骤条 (el-steps)
- 二维码生成（qrcode.js）

---

## 模块 9 — 电影评论与评分

**目标**：用户发表评论/评分，前端展示

### 要创建的文件

```
后端：
  service/ReviewService.java
  controller/ReviewController.java
  dto/request/CreateReviewRequest.java

前端：
  api/review.ts
  更新 views/user/MovieDetail.vue（评论区）
  组件 views/user/ReviewList.vue
```

### API 接口

```
GET    /api/movies/{id}/reviews?page=1&pageSize=10  → 评论列表
POST   /api/movies/{id}/reviews   → 发表评论（需登录）
DELETE /api/reviews/{id}          → 删除自己的评论
GET    /api/movies/{id}/rating    → 获取平均评分
```

### 学习要点
- @ManyToOne 关联查询
- AVG(rating) SQL 聚合函数
- Element Plus Rate 评分组件
- 无限滚动加载评论

---

## 模块 10 — 数据统计大屏 ⭐ 亮点

**目标**：ECharts 图表 + 管理员统计接口

### 要创建的文件

```
后端：
  service/StatisticsService.java
  controller/admin/AdminStatisticsController.java
  dto/response/StatisticsDTO.java

前端：
  api/admin/statistics.ts
  更新 views/admin/Dashboard.vue（大屏布局）
  组件：
    components/RevenueChart.vue       → 票房趋势折线图
    components/TopMoviesChart.vue     → 热门电影柱状图
    components/CategoryPieChart.vue   → 分类占比饼图
    components/DailyUsersChart.vue    → 注册用户折线图
```

### API 接口

```
GET /api/admin/statistics/revenue?start=&end=    → 每日票房 {date, amount}[]
GET /api/admin/statistics/movies/top?limit=10    → Top 电影 {title, revenue}[]
GET /api/admin/statistics/categories             → 分类占比 {name, count}[]
GET /api/admin/statistics/users?start=&end=       → 每日注册 {date, count}[]
GET /api/admin/statistics/summary                 → 总览卡片
```

### 大屏布局

```
┌───────────────────────────────────────────────┐
│                   总览卡片                      │
│  (总票房)  (总订单)  (总用户)  (总电影)         │
├──────────────────┬────────────────────────────┤
│                  │                            │
│  票房趋势折线图   │    热门电影 TOP10 柱状图    │
│                  │                            │
├──────────────────┼────────────────────────────┤
│                  │                            │
│  分类占比饼图     │    每日注册用户折线图        │
│                  │                            │
└──────────────────┴────────────────────────────┘
```

### 学习要点
- ECharts 配置（xAxis, series, tooltip）
- vue-echarts 封装组件
- SQL GROUP BY 日期聚合
- 响应式大屏布局（flex/grid）
- 定时刷新（setInterval 30s）

---

## 模块 11 — 个人中心

**目标**：个人信息修改、观影历史

### 要创建的文件

```
后端：
  controller/UserController.java
  dto/request/UpdateProfileRequest.java

前端：
  api/user.ts
  更新 views/user/Profile.vue
```

### API 接口

```
GET  /api/users/profile    → 获取个人信息
PUT  /api/users/profile    → 修改昵称/头像/邮箱
PUT  /api/users/password   → 修改密码（旧密码+新密码）
GET  /api/users/history    → 观影历史（已完成的订单）
```

### 学习要点
- 表单校验（el-form rules）
- 密码修改的安全校验
- 头像上传
- Tab 切换（el-tabs）

---

## 模块 12 — 收尾增强

**目标**：项目美化 + 简历文案

### 可选任务

**暗黑模式**
- CSS Variables 定义主题色
- Element Plus 暗黑模式 (`document.documentElement.classList.add('dark')`)
- Pinia 存储主题偏好

**二维码电子票**
- 安装 `qrcode` 包
- 订单完成后生成二维码（订单号）
- 可下载/打印

**响应式适配**
- 电影列表移动端适配
- 管理员后台移动端隐藏侧边栏

**简历撰写**
- 项目描述
- 技术亮点说明
- 个人职责总结

### 学习要点
- CSS Variables 动态切换
- 媒体查询响应式布局
- QRCode 库集成
- canvas 转图片下载

---

## 执行顺序依赖图

```
模块1 (脚手架) ──→ 模块2 (实体) ──→ 模块3 (认证)          ←── ✅ 已完成
                                      │
                                      ├──→ 模块4 (电影浏览) ──→ 模块5 (电影管理)
                                      │                              ←── ✅ 已完成
                                      ├──→ 模块6 (影厅排片)          ←── ✅ 已完成
                                      │         │
                                      │         └──→ 模块7 (选座) ──→ 模块8 (订单)
                                      │               ⬆ 下一步
                                      ├──→ 模块9 (评论)
                                      │
                                      ├──→ 模块11 (个人中心)
                                      │
                                      └──→ 模块10 (数据大屏) ←── 依赖模块8的订单数据
                                                       
模块12 (收尾) ←── 独立，最后做
```

**推荐路线**（逐步推进，每个模块都有产出感）：
```
✅1 → ✅2 → ✅3 → ✅4 → ✅5 → ✅6 → 7 → 8 → 9 → 11 → 10 → 12
                                      ⬆ 下一个
```

---

> 开始一个模块时告诉我编号，我展开成具体的执行计划 + 验收标准。
