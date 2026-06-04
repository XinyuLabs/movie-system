# 在线电影购票系统 — 项目全貌

> 本文档是项目的"宪法"级参考，所有模块开发时请遵守此处定义的规范。

---

## 一、项目定位

| 项目名 | Movie Ticket System |
|--------|-------------------|
| 目标 | 完整的在线电影购票平台（用户端 + 管理员端） |
| 亮点 | 🪑 Canvas 可视化选座 + 📊 ECharts 管理大屏 |

---

## 二、技术栈全览

### 后端

| 技术 | 版本 | 用途 |
|------|------|------|
| Java | 17+ | 主力语言 |
| Spring Boot | 3.x | 框架 |
| Spring Security | 6.x | 认证授权 |
| Spring Data JPA (Hibernate 6) | - | ORM，操作数据库 |
| SQLite | - | 开发用数据库 |
| sqlite-jdbc | 3.46+ | SQLite 驱动 |
| hibernate-community-dialects | 6.x | SQLite 方言支持 |
| JJWT | 0.12+ | JWT Token 生成/校验 |
| Lombok | - | 简化 Java 代码 |
| SpringDoc OpenAPI | 2.x | Swagger API 文档 |
| Maven | - | 构建工具 |
| 包名 | `com.movie.system` | - |

### 前端

| 技术 | 版本 | 用途 |
|------|------|------|
| Vue | 3.x (Composition API + `<script setup>`) | 前端框架 |
| TypeScript | 5.x | 类型安全 |
| Vite | 5/6.x | 构建工具 |
| Element Plus | 最新 | UI 组件库 |
| Pinia | 最新 | 状态管理 |
| Vue Router | 4.x | 路由 |
| Axios | 最新 | HTTP 请求 |
| ECharts | 5.x | 数据大屏（简历亮点） |
| SCSS/Sass | - | 样式预处理 |

---

## 三、模块清单（全栈式学习路径）

每个模块 = **后端 API + 前端页面 + 数据表** 的完整全栈交付。

```
 模块 1  🔧 脚手架搭建
        ↓
 模块 2  🗄️ 数据库设计与实体
        ↓
 模块 3  🔐 用户认证
        ↓
 模块 4  🎬 公共 API + 电影浏览
        ↓
 模块 5  🎞️ 管理后台：电影管理
        ↓
 模块 6  🏢 影厅管理与排片
        ↓
 模块 7  🪑 可视化选座  ← 简历亮点①
        ↓
 模块 8  📦 订单 + 支付
        ↓
 模块 9  ⭐ 评论评分
        ↓
 模块10  📊 数据大屏   ← 简历亮点②
        ↓
 模块11  👤 个人中心
        ↓
 模块12  ✨ 收尾增强（暗黑/二维码/优化）
```

### 模块详情

<details>
<summary><b>模块 1 — 脚手架搭建</b></summary>

**学习目标**：熟悉 Spring Boot 和 Vue 项目的创建过程，跑通 Hello World

**任务**：
- [ ] 用 Spring Initializr 创建 Spring Boot 项目（选 Spring Web, Spring Data JPA, Spring Security, Lombok）
- [ ] 手动添加 SQLite 依赖（hibernate-community-dialects, sqlite-jdbc）
- [ ] 配置 `application.properties`（SQLite 专用配置：单连接池、禁用 open-in-view）
- [ ] 创建 Vue 3 + Vite + TypeScript 项目
- [ ] 安装 Element Plus, Pinia, Vue Router, Axios
- [ ] 配置 Axios 拦截器、Element Plus 按需引入
- [ ] 验证：后端启动 → 前端启动 → 页面能打开
</details>

<details>
<summary><b>模块 2 — 数据库设计与实体</b></summary>

**学习目标**：理解 ORM、实体关系、JPA 注解

**数据表**：
```
users          - 用户表
movies         - 电影表
categories     - 分类表
halls          - 影厅表
seats          - 座位表（定义座位布局）
showtimes      - 场次表
show_seats     - 场次座位表（映射座位+场次+状态）
orders         - 订单表
order_items    - 订单明细（每张票一条）
reviews        - 评论表
```

**任务**：
- [ ] 定义所有 JPA 实体类（@Entity, @Table）
- [ ] 定义实体关系（@OneToMany, @ManyToOne, @ManyToMany）
- [ ] 创建 Repository 接口（继承 JpaRepository）
- [ ] 配置 `ddl-auto=update` 自动建表
</details>

<details>
<summary><b>模块 3 — 用户认证</b></summary>

**学习目标**：JWT 认证流程、Spring Security 配置、密码加密

**学习要点**：
- BCrypt 密码加密
- JWT 生成/校验（Access Token + Refresh Token）
- Spring Security Filter 链
- 角色区分（ROLE_USER / ROLE_ADMIN）
- Axios 请求拦截器自动带 Token

**接口**：
```
POST /api/auth/register    - 注册
POST /api/auth/login       - 登录 → 返回 JWT
POST /api/auth/refresh     - 刷新 Token
GET  /api/auth/me          - 获取当前用户信息
```
</details>

<details>
<summary><b>模块 4 — 公共 API + 电影浏览</b></summary>

**学习目标**：RESTful API 设计、分页查询、文件上传、前端列表页

**亮点**：理解 DTO 模式（实体不直接暴露给前端）

**接口**：
```
GET    /api/movies              - 电影列表（分页+筛选）
GET    /api/movies/{id}         - 电影详情
GET    /api/movies/{id}/reviews - 电影评论列表
GET    /api/categories          - 分类列表
```

**前端**：
- 电影列表页（海报卡片网格 + 分页）
- 电影详情页（海报、简介、演员信息）
- 搜索栏 + 分类筛选
</details>

<details>
<summary><b>模块 5 — 管理后台：电影管理</b></summary>

**学习目标**：管理后台 CRUD、权限控制、El-Table/E-Form 使用

**亮点**：前后端角色权限校验

**接口**：
```
POST   /api/admin/movies          - 添加电影
PUT    /api/admin/movies/{id}     - 修改电影
DELETE /api/admin/movies/{id}     - 删除/下架电影
POST   /api/admin/upload/poster   - 上传海报
```

**前端**：
- 管理后台布局（侧边栏 + 顶部栏）
- 电影管理页（表格 CRUD + 弹窗表单）
- 海报上传组件
</details>

<details>
<summary><b>模块 6 — 影厅管理与排片</b></summary>

**学习目标**：复杂表单设计、座位布局数据结构、时间冲突校验

**关键概念**：
- 座位布局数据设计（JSON 矩阵或行列表）
- 排片的时间冲突检测

**接口**：
```
POST   /api/admin/halls              - 创建影厅（含座位布局）
GET    /api/admin/halls              - 影厅列表
PUT    /api/admin/halls/{id}         - 编辑影厅
POST   /api/admin/showtimes          - 添加场次
GET    /api/admin/showtimes          - 场次列表（按电影/影厅）
```

**前端**：
- 影厅管理（座位布局编辑 - 点选座位定义行/列）
- 排片管理（选择电影+影厅+时间+价格）
</details>

<details>
<summary><b>模块 7 — 可视化选座  ⭐ 简历亮点</b></summary>

**学习目标**：Canvas/Div 绘图、座位状态管理、并发控制

**技术深度**：
- Canvas 绘制座位图（或纯 Div + CSS Grid）
- 座位三种状态：可选(绿)、已选(黄)、已售(灰)
- 选中后 10 分钟锁定倒计时
- 后端悲观锁或乐观锁防止超卖

**接口**：
```
GET    /api/showtimes/{id}/seats     - 获取场次座位状态
POST   /api/orders/lock-seats        - 锁定座位（10分钟有效期）
POST   /api/orders/create            - 创建订单
DELETE /api/orders/{id}/cancel       - 取消订单（释放座位）
```

**前端**：
- 选座页：顶部电影信息 → 座位图 → 右侧已选列表 + 总价
- 座位缩放/拖动（加分项）
- 倒计时提示（10分钟内需提交）
</details>

<details>
<summary><b>模块 8 — 订单 + 支付</b></summary>

**学习目标**：订单状态机、模拟支付回调、PDF/二维码生成

**订单状态**：
```
PENDING (待支付) → PAID (已支付) → COMPLETED (已完成)
                                        ↓
CANCELLED (已取消)                    REFUNDED (已退款)
```

**接口**：
```
GET    /api/orders/my            - 我的订单列表
GET    /api/orders/{id}          - 订单详情
POST   /api/orders/{id}/pay      - 模拟支付
POST   /api/admin/orders         - 管理员查看所有订单
```

**前端**：
- 订单列表页 + 倒计时状态
- 支付模拟页（弹窗"确认支付"）
- 购买成功页（含二维码电子票）
</details>

<details>
<summary><b>模块 9 — 评论评分</b></summary>

**学习目标**：关联查询、评分聚合计算

**接口**：
```
POST   /api/movies/{id}/reviews    - 发表评论（登录）
GET    /api/movies/{id}/reviews    - 评论列表（含分页）
DELETE /api/reviews/{id}           - 删除自己的评论
```

**前端**：
- 电影详情页下方的评论区
- 评分星星组件（Element Plus Rate）
</details>

<details>
<summary><b>模块 10 — 数据大屏  ⭐ 简历亮点</b></summary>

**学习目标**：ECharts 集成、数据聚合查询（SQL GROUP BY）、大屏布局

**图表**：
- 📈 每日票房趋势折线图
- 🎬 热门电影 TOP10 柱状图
- 🏆 分类票房占比饼图
- 👥 每日注册用户数

**接口**：
```
GET /api/admin/statistics/revenue     - 票房统计
GET /api/admin/statistics/movies/top  - 热门电影
GET /api/admin/statistics/users       - 用户统计
```

**前端**：
- 全屏大屏布局（暗色背景）
- 4-6 个图表联动
- 定时刷新数据
</details>

<details>
<summary><b>模块 11 — 个人中心</b></summary>

**接口**：
```
PUT  /api/users/profile    - 修改个人信息
GET  /api/users/history    - 观影历史
PUT  /api/users/password   - 修改密码
```
</details>

<details>
<summary><b>模块 12 — 收尾增强</b></summary>

**可选增强**：
- 🌙 暗黑模式 / 主题切换（CSS Variables）
- 🎫 二维码电子票（qrcode.js 生成 + 下载）
- 📱 响应式适配
- 📄 简历项目描述文案撰写
</details>

---

## 四、项目目录结构

### 后端 `movie-system/backend/`

```
backend/
├── pom.xml
├── src/main/java/com/movie/system/
│   ├── MovieSystemApplication.java          # 启动类
│   ├── config/                              # 配置类
│   │   ├── SecurityConfig.java              # Spring Security 配置
│   │   ├── CorsConfig.java                  # 跨域配置
│   │   └── OpenApiConfig.java               # Swagger 配置
│   ├── security/                            # 安全层
│   │   ├── JwtTokenProvider.java            # JWT 生成/校验
│   │   ├── JwtAuthenticationFilter.java     # JWT 过滤器
│   │   └── UserDetailsServiceImpl.java      # 用户认证加载
│   ├── entity/                              # 实体类（JPA）
│   │   ├── User.java
│   │   ├── Movie.java
│   │   ├── Category.java
│   │   ├── Hall.java
│   │   ├── Seat.java
│   │   ├── Showtime.java
│   │   ├── ShowSeat.java
│   │   ├── Order.java
│   │   ├── OrderItem.java
│   │   └── Review.java
│   ├── repository/                          # 数据访问层
│   │   ├── UserRepository.java
│   │   ├── MovieRepository.java
│   │   └── ...
│   ├── dto/                                 # 数据传输对象
│   │   ├── request/                         # 请求 DTO
│   │   │   ├── LoginRequest.java
│   │   │   ├── RegisterRequest.java
│   │   │   └── ...
│   │   └── response/                        # 响应 DTO
│   │       ├── MovieDTO.java
│   │       ├── OrderDTO.java
│   │       └── ...
│   ├── service/                             # 业务逻辑层
│   │   ├── AuthService.java
│   │   ├── MovieService.java
│   │   ├── OrderService.java
│   │   └── ...
│   ├── controller/                          # API 控制器
│   │   ├── AuthController.java
│   │   ├── MovieController.java
│   │   ├── OrderController.java
│   │   ├── admin/                           # 管理员接口
│   │   │   ├── AdminMovieController.java
│   │   │   ├── AdminHallController.java
│   │   │   ├── AdminShowtimeController.java
│   │   │   ├── AdminOrderController.java
│   │   │   └── AdminStatisticsController.java
│   │   └── ...
│   ├── exception/                           # 异常处理
│   │   ├── GlobalExceptionHandler.java
│   │   └── BusinessException.java
│   └── common/                              # 通用
│       ├── Result.java                      # 统一响应体
│       └── PageResult.java                  # 分页响应体
├── src/main/resources/
│   ├── application.properties               # 主配置
│   ├── application-dev.properties           # 开发环境
│   └── data.sql                             # 初始数据（可选）
└── src/test/java/com/movie/system/
    └── ...
```

### 前端 `movie-system/frontend/`

```
frontend/
├── package.json
├── vite.config.ts
├── tsconfig.json
├── index.html
├── public/
│   └── favicon.ico
└── src/
    ├── main.ts                              # 入口文件
    ├── App.vue                              # 根组件
    ├── api/                                 # API 接口封装
    │   ├── request.ts                       # Axios 实例 + 拦截器
    │   ├── auth.ts                          # 认证相关 API
    │   ├── movie.ts                         # 电影 API
    │   ├── order.ts                         # 订单 API
    │   └── admin/                           # 管理员 API
    │       ├── movie.ts
    │       ├── hall.ts
    │       ├── showtime.ts
    │       └── statistics.ts
    ├── router/                              # 路由配置
    │   ├── index.ts                         # 路由实例
    │   └── routes.ts                        # 路由定义
    ├── stores/                              # Pinia 状态
    │   ├── auth.ts                          # 认证状态
    │   └── app.ts                           # 全局状态
    ├── layouts/                             # 布局组件
    │   ├── UserLayout.vue                   # 用户端布局
    │   └── AdminLayout.vue                  # 管理端布局
    ├── views/                               # 页面
    │   ├── user/                            # 用户端页面
    │   │   ├── Home.vue                     # 首页（电影列表）
    │   │   ├── MovieDetail.vue              # 电影详情
    │   │   ├── SeatSelection.vue            # 选座页 ⭐
    │   │   ├── Checkout.vue                 # 确认订单
    │   │   ├── PaymentSuccess.vue           # 支付成功
    │   │   ├── Orders.vue                   # 我的订单
    │   │   └── Profile.vue                  # 个人中心
    │   ├── admin/                           # 管理端页面
    │   │   ├── Dashboard.vue                # 数据大屏 ⭐
    │   │   ├── MovieManage.vue              # 电影管理
    │   │   ├── HallManage.vue               # 影厅管理
    │   │   ├── ShowtimeManage.vue           # 排片管理
    │   │   ├── OrderManage.vue              # 订单管理
    │   │   └── UserManage.vue               # 用户管理
    │   └── auth/                            # 认证页面
    │       ├── Login.vue
    │       └── Register.vue
    ├── types/                               # TypeScript 类型
    │   ├── api.ts                           # API 响应类型
    │   ├── movie.ts
    │   ├── order.ts
    │   └── user.ts
    ├── components/                          # 通用组件
    │   ├── SeatMap.vue                      # 座位图组件 ⭐
    │   ├── MovieCard.vue                    # 电影卡片
    │   └── AppHeader.vue
    ├── utils/                               # 工具
    │   ├── token.ts                         # Token 存取
    │   └── format.ts                        # 格式化
    └── styles/                              # 全局样式
        ├── variables.scss                   # SCSS 变量
        └── global.scss                      # 全局样式
```

---

## 五、代码规范与命名约定

### 5.1 后端 (Java)

| 类别 | 规范 | 示例 |
|------|------|------|
| **包名** | 全小写，点分 | `com.movie.system.service` |
| **类名** | 大驼峰 PascalCase | `MovieService`, `OrderController` |
| **方法名** | 小驼峰 camelCase | `findAll()`, `createOrder()` |
| **变量名** | 小驼峰 | `movieList`, `totalPrice` |
| **常量** | 全大写下划线 | `MAX_SEAT_LOCK_MINUTES` |
| **枚举** | 类名大驼峰，值全大写 | `OrderStatus.PAID` |

**Controller 命名**：`XxxController`
- 用户端：`MovieController`, `OrderController`
- 管理员端：`AdminMovieController`, `AdminOrderController`

**Service 命名**：`XxxService` + `XxxServiceImpl`
- 接口：`MovieService`
- 实现：`MovieServiceImpl`

**DTO 命名**：
- 请求：`XxxRequest` — `LoginRequest`, `CreateOrderRequest`
- 响应：`XxxDTO` — `MovieDTO`, `OrderDTO`

**Repository 命名**：`XxxRepository` — `MovieRepository`

### 5.2 前端 (Vue/TypeScript)

| 类别 | 规范 | 示例 |
|------|------|------|
| **组件名** | 大驼峰，多单词 | `SeatMap.vue`, `MovieCard.vue` |
| **文件名 (.vue)** | 大驼峰 | `MovieDetail.vue` |
| **文件名 (.ts)** | 小驼峰 | `movie.ts`, `request.ts` |
| **变量/函数** | 小驼峰 | `movieList`, `fetchMovies()` |
| **类型/接口** | 大驼峰 | `MovieDTO`, `OrderStatus` |
| **Pinia Store** | useXxxStore | `useAuthStore`, `useAppStore` |
| **常量** | 全大写下划线 | `MAX_SEAT_COUNT` |
| **路由 path** | 全小写 kebab-case | `/movie-detail/:id` |
| **API 函数** | 动词开头 | `getMovieList()`, `createOrder()` |

### 5.3 API 规范 (RESTful)

```
GET    /api/movies              # 列表
GET    /api/movies/{id}         # 详情
POST   /api/movies              # 新增（管理员）
PUT    /api/movies/{id}         # 修改
DELETE /api/movies/{id}         # 删除

特殊操作用动词子资源：
POST   /api/orders/{id}/pay     # 支付（非标准的REST，但清晰）
POST   /api/auth/login          # 登录
```

**路径前缀**：
- 公共 API：`/api/`（无需登录）
- 用户 API：`/api/`（需登录，根据角色过滤）
- 管理 API：`/api/admin/`（需 ADMIN 角色）

### 5.4 数据库命名

| 类别 | 规范 | 示例 |
|------|------|------|
| **表名** | 小写下划线，复数 | `movies`, `show_times`, `order_items` |
| **字段** | 小写下划线 | `movie_name`, `created_at`, `total_price` |
| **主键** | id | `id` |
| **外键** | 表名_id | `movie_id`, `user_id` |
| **时间** | xxx_at | `created_at`, `updated_at` |

**时间字段约定**：所有表统一包含
```sql
created_at  DATETIME  DEFAULT CURRENT_TIMESTAMP
updated_at  DATETIME  DEFAULT CURRENT_TIMESTAMP
```

### 5.5 Git 提交规范

```
格式: type(scope): description

类型:
  feat    - 新功能
  fix     - 修复
  docs    - 文档
  style   - 代码格式
  refactor- 重构
  test    - 测试
  chore   - 构建/配置

示例:
  feat(auth): add JWT login and register
  feat(movie): add movie list with pagination
  feat(seat): implement canvas seat map
  fix(order): fix concurrent seat locking issue
  docs: add project overview document
```

### 5.6 统一响应格式

所有 API 返回格式一致：

```json
// 成功
{
  "code": 200,
  "message": "success",
  "data": { ... }
}

// 列表分页
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [...],
    "total": 100,
    "page": 1,
    "pageSize": 10
  }
}

// 失败
{
  "code": 400,
  "message": "参数错误：座位已被锁定",
  "data": null
}
```

HTTP 状态码统一为 200，业务错误通过 `code` 区分：
- `200` — 成功
- `400` — 业务错误（参数错误、座位已锁等）
- `401` — 未登录/Token 过期
- `403` — 无权限
- `404` — 资源不存在
- `500` — 服务器错误

---

## 六、模块启动顺序（依赖关系图）

```
模块1 (脚手架)
    ↓
模块2 (数据库)  ← 模块1完成后就可以并行熟悉
    ↓
模块3 (认证)    ← 之后所有模块都依赖认证
    ↓
    ├──── 模块4 (电影浏览 - 公共)
    │         ↓
    │    模块5 (电影管理 - 管理员)
    │         ↓
    │    模块6 (影厅排片)  ← 前后端都需要
    │         ↓
    │    模块7 (选座购票)  ⭐ 核心复杂模块
    │         ↓
    │    模块8 (订单支付)
    │         ↓
    ├──── 模块9 (评论评分) ← 依赖电影 + 认证
    │
    ├──── 模块10 (数据大屏) ⭐ 依赖订单数据
    │
    ├──── 模块11 (个人中心)
    │
    └──── 模块12 (收尾增强) ← 独立美化
```

**推荐学**：模块1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 11 → 10 → 12

其中 **模块 4 和 5** 可以穿插学（先查再管），**模块 7（选座）** 是这个项目提升难度的关键。

---

## 七、简历价值对照

| 学完模块 | 简历上能写什么 |
|---------|--------------|
| 模块1-3 | Spring Boot + JWT 认证 + Vue3 + Element Plus 基础 |
| 模块1-5 | CRUD 全栈、文件上传、管理员权限分离 |
| **模块1-7** | **⬆️ + 复杂交互（Canvas 选座）、并发座位锁定** |
| 模块1-8 | ⬆️ + 订单状态机、支付流程 |
| **模块1-10** | **⬆️ + 数据大屏、ECharts 可视化、复杂 SQL 聚合** |
| 模块1-12 | ⬆️ + 全栈完整项目、暗黑模式、二维码 |

> **建议**：至少做完模块7（选座），选座是面试官最感兴趣的部分，能聊的技术点非常多。

---

## 八、开发环境要求

| 工具 | 版本要求 | 安装方式 |
|------|---------|---------|
| JDK | 17+ | 官网下载 / SDKMAN |
| Node.js | 18+ (推荐 20+) | 官网 / nvm |
| pnpm | 8+ | `npm i -g pnpm` |
| Maven | 3.8+ | 内置 wrapper |
| IDE | VS Code / IntelliJ IDEA | - |
| Git | 任意 | - |

---

> 本文档会随着开发过程持续更新。
> 准备开始第一个模块时告诉我，我生成该模块的详细执行计划。
