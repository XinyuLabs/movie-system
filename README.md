# 🎬 在线电影购票系统

基于 **Vue 3 + Spring Boot 3.5 + SQLite** 的全栈在线电影购票平台，支持用户端浏览购票和管理端运营管理。

## 技术栈

| 层级 | 技术 |
|------|------|
| **前端** | Vue 3 + TypeScript + Vite 8 + Element Plus + Pinia + Vue Router 4 |
| **后端** | Spring Boot 3.5 + Spring Security + JPA / Hibernate + SQLite |
| **爬虫** | Python 3.13 + Playwright + BeautifulSoup（豆瓣 Top 250） |
| **测试** | pytest + Playwright（E2E） |

## 功能概览

### 用户端
- 电影浏览（分页、分类筛选、关键词搜索）
- 电影详情（评分、简介、演员阵容）
- 高评分 Top 5 轮播 Banner
- 场次查看 + 交互式座位选座
- 订单创建 / 模拟支付 / 退款申请
- 电影评论（评分 + 文字，需购票后才可评论）
- 个人资料编辑、密码修改

### 管理端
- 仪表盘（ECharts 数据可视化：KPI、收入趋势、评分分布、票房排行）
- 电影管理（CRUD + 海报上传）
- 影厅管理（自动生成座位布局）
- 场次管理（关联电影 + 影厅）
- 订单管理（查看、退款审核）
- 评论管理（查看、删除）
- 用户管理（列表、重置密码）

## 快速启动

### 前置要求

- **Java 17+**
- **Node.js 20+**
- **pnpm**（`npm install -g pnpm`）
- **Maven**（或用 IDE 打开自动构建）

### 1. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端启动在 `http://localhost:8080`，首次启动会自动创建 SQLite 数据库并初始化测试数据。

### 2. 启动前端

```bash
cd frontend
pnpm install
pnpm dev
```

前端启动在 `http://localhost:5173`，开发模式下自动代理 `/api` 请求到后端。

### 3. 访问

打开浏览器访问 `http://localhost:5173`

## 默认测试账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | `admin` | `123456` |
| 普通用户 | `user` | `123456` |

> ⚠️ 这是开发环境默认账号，生产环境请务必修改密码并更换 JWT 密钥。

## 项目结构

```
movie-system/
├── frontend/                  # Vue 3 前端
│   ├── src/
│   │   ├── api/               # API 接口模块
│   │   ├── components/        # 通用组件（MovieCard、SeatMap、ReviewList 等）
│   │   ├── layouts/           # 用户/管理员布局
│   │   ├── router/            # 路由配置 + 守卫
│   │   ├── stores/            # Pinia 状态管理
│   │   ├── types/             # TypeScript 类型定义
│   │   ├── utils/             # 工具函数
│   │   └── views/             # 页面视图
│   │       ├── auth/          # 登录/注册
│   │       ├── user/          # 用户端页面
│   │       └── admin/         # 管理端页面
│   └── vite.config.ts
├── backend/                   # Spring Boot 后端
│   ├── src/main/java/com/movie/system/
│   │   ├── common/            # 统一响应（Result、PageResult）
│   │   ├── config/            # Security、Web 配置
│   │   ├── controller/        # REST 控制器
│   │   ├── dto/               # 请求/响应 DTO
│   │   ├── entity/            # JPA 实体（9 张表）
│   │   ├── exception/         # 全局异常处理
│   │   ├── repository/        # 数据仓库
│   │   ├── security/          # JWT 认证
│   │   ├── service/           # 业务逻辑层
│   │   └── task/              # 定时任务（过期锁座清理）
│   └── src/main/resources/
│       ├── application.properties
│       └── data.sql           # 开发环境测试数据
├── scraper/                   # 豆瓣电影爬虫
│   ├── config.py
│   ├── main.py                # 爬虫入口
│   ├── spider.py              # Playwright 浏览器控制
│   ├── parser.py              # HTML 解析
│   └── import_movies.py       # 数据导入脚本
└── tests/                     # E2E 测试
    ├── conftest.py
    ├── test_admin_login.py
    ├── test_hall_manage.py
    └── test_showtime_manage.py
```

## API 概览

### 公开接口
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/auth/login` | 用户登录 |
| POST | `/api/auth/register` | 用户注册 |
| GET | `/api/movies` | 电影列表（分页/筛选/搜索） |
| GET | `/api/movies/top` | Top5 评分最高电影 |
| GET | `/api/movies/{id}` | 电影详情 |
| GET | `/api/movies/{id}/showtimes` | 电影场次 |

### 管理接口（需 ADMIN 角色）
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/dashboard` | 仪表盘数据 |
| GET/POST/PUT/DELETE | `/api/admin/movies` | 电影 CRUD |
| GET/POST/PUT/DELETE | `/api/admin/halls` | 影厅 CRUD |
| GET/POST/PUT/DELETE | `/api/admin/showtimes` | 场次 CRUD |
| GET | `/api/admin/orders` | 订单管理 |
| GET | `/api/admin/users` | 用户管理 |
| POST | `/api/admin/posters/upload` | 海报上传 |

完整 API 文档启动后可访问 Swagger UI：`http://localhost:8080/swagger-ui.html`

## 环境变量

在 `backend/` 下创建 `.env` 文件（参考 `.env.example`）：

```properties
JWT_SECRET=your-strong-secret-key
APP_COOKIE_SECURE=false
SERVER_PORT=8080
```

## 数据库

使用 SQLite，启动后自动在 `backend/` 目录生成 `movie-system.db` 文件。JPA 设置为 `ddl-auto=update`，表结构自动创建。

## 爬虫使用

```bash
cd scraper
pip install playwright beautifulsoup4 lxml
python -m playwright install msedge
python main.py                    # 抓取豆瓣 Top 250
python import_movies.py           # 导入数据到数据库
```

## 运行测试

```bash
cd tests
pip install -r requirements.txt
python -m playwright install msedge
pytest -v
```

测试使用真实浏览器，需确保后端 (`:8080`) 和前端 (`:5173`) 均已启动。
