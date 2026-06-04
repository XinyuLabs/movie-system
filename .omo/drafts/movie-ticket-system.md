# Draft: 在线电影购票系统

## Requirements (confirmed)

### 技术栈
- **前端**: Vue 3 + TypeScript + Element Plus + Vite
- **后端**: Java Spring Boot (推荐 3.x)
- **数据库**: 开发阶段 SQLite，后续可切换 MySQL（使用标准 SQL，避免 MySQL 特有语法）
- **认证**: JWT Token 方案
- **前后端通信**: RESTful API
- **构建工具**: Maven/Gradle (后端), Vite (前端)

### 系统模块
- **公共 API**: 电影列表查询、电影详情等公开接口
- **用户系统**: 注册/登录/浏览/购票/订单/评论等
- **管理员系统**: 电影/场次/订单/用户/影厅/统计管理

### 用户端功能模块
1. **用户注册/登录/登出** — JWT 无状态认证
2. **电影浏览/搜索** — 列表、分类筛选、关键词搜索
3. **电影详情页** — 预告片、演员、简介、评分
4. **选座购票** — 可视化座位图，选择场次和座位
5. **订单管理** — 我的订单、订单详情、取消订单
6. **个人中心** — 个人信息修改、观影历史
7. **电影评论/评分** — 用户对电影发表评论和评分

### 管理员端功能模块
1. **电影管理** — 上架/下架电影，管理电影信息、海报
2. **场次管理** — 排片，设置放映时间、影厅、价格
3. **订单管理** — 查看所有订单，处理退款
4. **用户管理** — 管理用户账户，封禁/解封
5. **数据统计** — 票房统计，用户活跃度报表
6. **影厅管理** — 管理影厅座位布局

## Technical Decisions

- **前端状态管理**: Pinia (Vue3 官方推荐)
- **前端路由**: Vue Router 4
- **HTTP 客户端**: Axios
- **API 风格**: RESTful
- **ORM**: Spring Data JPA + Hibernate 6（方便切换数据库）
- **构建工具**: Maven (后端)
- **文件上传**: 电影海报等资源上传
- **数据库迁移**: Hibernate ddl-auto=update（开发阶段），正式切换 MySQL 时引入 Flyway
- **API 文档**: SpringDoc OpenAPI (Swagger UI)
- **认证方案**: JWT (JJWT 库)
- **密码加密**: BCrypt (Spring Security)
- **支付方案**: 开发阶段模拟支付
- **部署方案**: 本地直接运行（后端 jar + 前端 dev server）

## Research Findings

### Spring Boot + SQLite 关键配置
- **依赖**: `spring-boot-starter-data-jpa` + `hibernate-community-dialects` (Hibernate 6+ SQLite 方言移到了社区包) + `sqlite-jdbc`
- **关键配置**:
  - `spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect`
  - `spring.datasource.hikari.maximum-pool-size=1` — SQLite 只支持单连接
  - `spring.jpa.open-in-view=false` — 对 SQLite 必须禁用，否则连接不释放导致锁表
  - `spring.datasource.hikari.auto-commit=false` — 手动控制事务
- **SQL 兼容**: 使用标准 JPA/Hibernate 注解可平滑切换 MySQL

### Vue 3 + Element Plus 后台模板参考
- `v3-admin-vite` (6.9k stars) — 最成熟的 Vue3 admin 模板
- `vue3-element-template` (youlaitech) — 配套 Java 后端，结构清晰
- **标准项目结构**:
  ```
  src/
   ├── api/          # API 接口层
   ├── assets/       # 静态资源
   ├── components/   # 通用组件
   ├── layout/       # 布局组件
   ├── router/       # 路由配置
   ├── store/        # Pinia 状态管理
   ├── styles/       # 全局样式
   ├── utils/        # 工具函数（axios 封装、token 管理等）
   ├── views/        # 页面组件
   └── types/        # TypeScript 类型
  ```

### 电影购票系统参考架构
- **GitHub 参考项目**: `sumitverma77/book-it-now`, `lakshay1341/CineTicket`, `yizhishiliu/MovieTicketingSystem`
- **通用数据表**: movie, theater/hall, showtime, seat, order, ticket, payment, user, review
- **典型 API 端点**: `/api/v1/movies`, `/api/v1/showtimes`, `/api/v1/seats/{showtimeId}`, `/api/v1/reservations`
- **选座逻辑**: 10分钟座位锁定超时，并发用悲观锁或 Redis Lua 脚本

## Open Questions (ALL CLOSED)

- [x] 技术栈？ → Vue 3 + Spring Boot + SQLite/MySQL
- [x] 功能范围？ → 已确认用户端7项 + 管理员端6项
- [x] UI框架？ → Element Plus
- [x] 选座组件方案？ → 自行实现 Canvas/Div 可视化选座
- [x] 支付集成？ → 模拟支付，开发阶段无需真实支付
- [x] 部署方式？ → 本地直接运行（不 Docker）
- [x] API 文档？ → SpringDoc OpenAPI (Swagger)
- [x] 测试策略？ → 测试后补 + Agent QA
- [x] 构建工具？ → Maven
- [x] 包名？ → com.movie.system
- [x] 认证方式？ → JWT

## Scope Boundaries

- INCLUDE: 全套前后端分离的在线电影购票系统
- INCLUDE: Vue3 前端 + Spring Boot 后端 + SQLite 数据库
- INCLUDE: 用户端 (7 个核心模块)
- INCLUDE: 管理员端 (6 个核心模块)
- INCLUDE: 公共 API 层
- INCLUDE: JWT 认证
- INCLUDE: 可视化选座
- INCLUDE: 电影评论/评分
- EXCLUDE: 真实支付对接（开发阶段用模拟支付）
- EXCLUDE: 在线视频播放/流媒体
- EXCLUDE: 第三方登录
- EXCLUDE: Docker 容器化部署（如有需要后续补充）
