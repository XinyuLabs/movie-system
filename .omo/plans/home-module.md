# 用户主页模块（模块4 — 电影浏览与搜索）

## TL;DR
> **Summary**: 实现用户端首页（带Banner轮播、分类筛选、电影卡片网格、分页）和电影详情页。后端已完成，剩余前端。
> **Deliverables**: ✅ 后端实体/API/数据导入/CSS变量 | ⬜ 前端电影列表 + Banner + 详情页
> **Effort**: Large
> **Parallel**: Wave 1-2 后端已完成。Wave 3-4 前端可串行推进。
> **Critical Path**: 后端 ✅ → 前端类型/API → BannerCarousel → MovieCard → Home/MovieDetail页面

---

## 一、决策记录

### 已确认的设计决策

| # | 决策 | 选项 | 理由 |
|---|------|------|------|
| 1 | 模块范围 | 完整模块4（含MovieDetail） | 体验连贯 |
| 2 | 实体创建 | 包含在本模块内 | 是全新模块，从零建表 |
| 3 | 数据来源 | 导入爬虫25条（爬虫直写SQLite） | 立即有真实数据展示 |
| 4 | 类型/分类 | 文本字段存 genres（逗号分隔） | 简单直接，避免ManyToMany复杂度 |
| 5 | 海报图片 | ⚠️ 当前使用豆瓣原图URL（posterUrl直存），后续可改为本地托管 |
| 5a | doubanId | ✅ 已从Movie实体移除（用户决定不需要） | 去重靠title+year |
| 6 | CSS主题 | 全局CSS变量，蓝色主色调 #409eff | 统一风格，方便后期改主题 |
| 7 | 首页布局 | Banner轮播(Top5) + 分类标签 + 5列卡片网格 + 分页 | 视觉丰富且信息清晰 |
| 8 | 卡片样式 | 简约卡：海报 + 片名 + ⭐评分 | 干净，信息密度适中 |
| 9 | 列表权限 | 公开（无需登录） | 首页是门面 |
| 10 | 详情权限 | 需登录 | 用户确认 |
| 11 | 测试策略 | 手动验证 + QA场景，自动化测试延后 | 先跑通功能 |

---

## 二、技术方案

### 2.1 海报文件处理

爬虫已下载 25 张海报到 `scraper/output/posters/{douban_id}.jpg`。开发时复制 20 张到 `frontend/public/posters/`，Vite 自动静态服务，前端通过 `/posters/1292052.jpg` 直接访问。后期海报统一管理方式由你决定。

### 2.2 Movie 实体设计

```
// 包路径: com.movie.system.entity.Movie
// 数据库表: movie

字段名           类型          说明                          爬虫映射
─────────────────────────────────────────────────────────────────────
id               Long (PK)    自增主键
douban_id        String       豆瓣ID, unique               douban_id
title            String       片名                         title
year             String       年份                         year
directors        String       JSON数组文本                  directors → JSON
actors           String       JSON数组文本                  actors → JSON
genres           String       逗号分隔: "剧情,犯罪"          genres → join(",")
region           String       制片地区/国家                 region
language         String       语言                         language
release_date     String       上映日期                      release_date
runtime          String       片长 "142分钟"                runtime
aka              String       又名                         aka
rating           Double       评分 0.0-10.0               rating
votes            Integer      评分人数                     votes
summary          String(Text) 剧情简介                      summary
poster_url       String       海报路径 /posters/1292052.jpg  本地文件，后端静态服务
detail_url       String       豆瓣详情页URL                 detail_url
status           String       SHOWING / COMING_SOON / OFF_LINE  默认 SHOWING
create_time      LocalDateTime
update_time      LocalDateTime
```

> **数组字段说明**: directors、actors 在 Java 中用 String 存 JSON 文本（如 `["弗兰克·德拉邦特"]`），前端获取后 JSON.parse 使用。genres 用逗号分隔（如 `"剧情,犯罪"`），便于 SQL LIKE 查询。

### 2.3 API 接口设计

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | `/api/movies` | 公开 | 分页列表，支持 genre/keyword 筛选 |
| GET | `/api/movies/{id}` | 需登录 | 电影详情 |

**GET /api/movies** 请求参数:
```
page:       int (默认1)
pageSize:   int (默认20)
genre:      string (可选，按类型筛选)
keyword:    string (可选，按标题搜索)
```

**GET /api/movies** 响应:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [ { MovieDTO... } ],
    "total": 20,
    "page": 1,
    "pageSize": 20
  }
}
```

**GET /api/movies/{id}** 响应:
```json
{
  "code": 200,
  "message": "success",
  "data": { MovieDTO (完整字段) }
}
```

### 2.4 前端组件树

```
UserLayout.vue
  └─ el-header (已有)
       ├─ Logo + 首页链接
       ├─ 搜索框 (绑定到首页搜索)
       └─ 登录/用户菜单
  └─ router-view
       ├─ Home.vue ★
       │    ├─ BannerCarousel.vue (Top5评分最高)
       │    ├─ 分类标签栏 (el-tag)
       │    ├─ MovieCard.vue × N (5列网格)
       │    └─ el-pagination
       └─ MovieDetail.vue ★
            ├─ 大图海报
            ├─ 电影信息区
            └─ 剧情简介
```

### 2.5 CSS 变量主题系统

在 `src/styles/global.scss` 中定义:

```scss
:root {
  // 主色系
  --color-primary: #409eff;
  --color-primary-light: #66b1ff;
  --color-primary-dark: #3a8ee6;

  // 背景
  --bg-body: #f5f7fa;
  --bg-card: #ffffff;
  --bg-header: #ffffff;

  // 文字
  --text-primary: #303133;
  --text-regular: #606266;
  --text-secondary: #909399;
  --text-placeholder: #c0c4cc;

  // 边框 & 圆角
  --border-color: #e4e7ed;
  --border-radius: 8px;
  --border-radius-sm: 4px;

  // 评分
  --color-rating: #f7b731;

  // 阴影
  --shadow-card: 0 2px 12px rgba(0, 0, 0, 0.06);
  --shadow-hover: 0 4px 20px rgba(0, 0, 0, 0.12);
}
```

---

## 三、执行计划

### 执行顺序与依赖

```
Wave 1 (Foundation)
  ├─ 1.1 CSS变量主题系统
  ├─ 1.2 Movie实体 + Repository
  └─ 1.3 前端 Movie 类型定义

Wave 2 (Backend API)
  ├─ 2.1 MovieService + MovieController
  ├─ 2.2 SecurityConfig 白名单配置
  └─ 2.3 DataInitializer 导入20条爬虫数据

Wave 3 (Frontend Components)
  ├─ 3.1 API模块 (api/movie.ts)
  ├─ 3.2 BannerCarousel.vue
  └─ 3.3 MovieCard.vue

Wave 4 (Frontend Pages)
  ├─ 4.1 Home.vue (完整实现)
  ├─ 4.2 MovieDetail.vue (完整实现)
  └─ 4.3 UserLayout.vue 搜索框联动

Wave 5 (Verification)
  └─ 5.1 全模块验证
```

---

### ✅ Wave 1 — 基础层（已完成）

---

#### ✅ 1.1 CSS 变量主题系统

**What to do**:
1. 打开 `src/styles/global.scss`
2. 在文件顶部 `:root {}` 里定义全套 CSS 变量（见 2.4 节）
3. 将 `.page-container` 中的 `max-width` 改为用变量控制
4. 确保 `.page-container` 的 padding 在移动端更小（响应式）
5. 导入 global.scss 到 `main.ts`（如尚未导入）

**Must NOT do**:
- 不要修改 Element Plus 的内部变量（它会自动用我们的颜色）
- 不要硬编码颜色值到组件里——全部用 CSS 变量引用

**Acceptance Criteria**:
- [ ] `global.scss` 中定义了全部 CSS 变量
- [ ] 运行 `pnpm dev` 后页面样式正常，无编译错误

**QA Scenarios**:
```
Scenario: CSS变量生效检查
  Tool: interactive_bash
  Steps: 1. pnpm dev 启动
         2. 浏览器打开首页
         3. 检查 .page-container 的背景色是否为 var(--bg-body) #f5f7fa
  Expected: 页面背景为浅灰色，导航栏为白色，蓝色按钮使用 #409eff
```

---

#### ✅ 1.2 Movie 实体 + Repository + DTO

**What to do**:
1. 创建 `entity/Movie.java`
   - 包: `com.movie.system.entity`
   - 所有字段按 2.1 节定义
   - `@Entity`, `@Table(name = "movie")`, `@Data`(Lombok)
   - `@PrePersist` / `@PreUpdate` 填充 createTime/updateTime
   - directors/actors 用 `@Column(columnDefinition = "TEXT")` 存 JSON
2. 创建 `repository/MovieRepository.java`
   - 继承 `JpaRepository<Movie, Long>`
   - 方法: `Page<Movie> findByTitleContaining(String keyword, Pageable pageable)` (搜索)
   - 方法: `Page<Movie> findByGenresContaining(String genre, Pageable pageable)` (按类型筛选)
   - 方法: `List<Movie> findTop5ByOrderByRatingDesc()` (Banner用Top5)
   - 方法: `long count()` (总记录数)
3. 创建 `dto/response/MovieDTO.java`
   - 包含所有需要返回给前端的字段（全部字段，除了 createTime/updateTime）
   - 用 `@Data` + `@AllArgsConstructor`

**Must NOT do**:
- 不要使用 `@ManyToOne` / `@OneToMany`（暂无关联实体）
- 不要创建额外的字段——严格按 2.1 节

**References**:
- User.java (`backend/src/main/java/com/movie/system/entity/User.java`) — JPA entity 样板
- UserRepository.java — JPA Repository 样板

**Acceptance Criteria**:
- [ ] `Movie.java` 编译通过，所有字段正确映射
- [ ] `MovieRepository.java` 编译通过
- [ ] `MovieDTO.java` 定义完整

**QA Scenarios**:
```
Scenario: 实体编译检查
  Tool: interactive_bash
  Steps: cd backend && mvn compile
  Expected: BUILD SUCCESS，无报错
```

---

#### ⬜ 1.3 前端 Movie 类型定义（待做）

**What to do**:
1. 创建 `src/types/movie.ts`
2. 定义 `Movie` 接口（匹配后端 MovieDTO 字段）
3. 导出默认

```typescript
export interface Movie {
  id: number
  doubanId: string
  title: string
  year: string
  directors: string    // JSON 数组
  actors: string       // JSON 数组
  genres: string       // 逗号分隔: "剧情,犯罪"
  region: string
  language: string
  releaseDate: string
  runtime: string
  aka: string
  rating: number
  votes: number
  summary: string
  posterUrl: string    // "/posters/1292052.jpg" 本地路径
  detailUrl: string
  status: string
}

export interface MovieQueryParams {
  page?: number
  pageSize?: number
  genre?: string
  keyword?: string
}
```

**Acceptance Criteria**:
- [ ] `types/movie.ts` 定义完成，无 TS 编译错误

---

### ✅ Wave 2 — 后端 API（已完成）

---

#### ✅ 2.1 MovieService + MovieController + DTO

**What to do**:

**MovieService.java** (`service/MovieService.java`):
- `PageResult<MovieDTO> listMovies(int page, int pageSize, String genre, String keyword)`
  - 如果 genre 不为空 → 调用 `findByGenresContaining(genre, pageable)`
  - 如果 keyword 不为空 → 调用 `findByTitleContaining(keyword, pageable)`
  - 如果都为空 → 调用 `findAll(pageable)`
  - 将 Movie 实体列表转换为 MovieDTO 列表
- `MovieDTO getMovieById(Long id)` 
  - 查不到抛异常或返回 null（Controller 处理 404）
- `List<MovieDTO> getTopRatedMovies(int limit)` → Banner Top5

**MovieController.java** (`controller/MovieController.java`):
```
GET /api/movies → listMovies(page, pageSize, genre, keyword)
GET /api/movies/{id} → getMovieById(id)
```
- 使用 `@RestController`, `@RequestMapping("/api/movies")`
- 返回 `Result<PageResult<MovieDTO>>` 和 `Result<MovieDTO>`

**SecurityConfig** (`config/SecurityConfig.java`):
- 在 `requestMatchers` 中加入 `.requestMatchers(HttpMethod.GET, "/api/movies").permitAll()`

**Must NOT do**:
- 不要添加 POST/PUT/DELETE 方法
- 不要在 MovieService 中处理认证逻辑（由 SecurityConfig 统一控制）

**References**:
- AuthService.java — Service 层样板
- AuthController.java — Controller 层样板
- PageResult.java — 分页响应体
- SecurityConfig.java — 权限配置

**Acceptance Criteria**:
- [ ] `mvn compile` 通过
- [ ] 启动后端后 `curl http://localhost:8080/api/movies` 返回 JSON（无需 token）
- [ ] `curl http://localhost:8080/api/movies/1` 返回 401（需 token）

**QA Scenarios**:
```
Scenario: 公开接口验证
  Tool: Bash
  Steps: 1. 启动: cd backend && mvn spring-boot:run (后台)
         2. curl -s http://localhost:8080/api/movies?pageSize=2
  Expected: 返回 code=200, data.list 有2条电影, data.total=20

Scenario: 详情页需要登录
  Tool: Bash
  Steps: curl -s http://localhost:8080/api/movies/1
  Expected: 返回 code=401, message="未登录或token无效"
```

---

#### ✅ 2.2 数据导入（scraper/import_movies.py 直写 SQLite）

**What to do**:
1. 创建 `config/DataInitializer.java`
   - 实现 `CommandLineRunner` 接口
   - `@Component` 注解
   - `run()` 方法:
     1. 检查 `movieRepository.count()` > 0 → 直接 return（已有数据不重复导入）
     2. 读取 `scraper/output/data/movies.json`（路径相对于项目根目录）
     3. 用 Jackson 的 `ObjectMapper` 或手动解析 JSON
     4. 取前 20 条（跳过索引 20-24）
     5. 将每条数据映射到 Movie 实体:
        - directors → `objectMapper.writeValueAsString(directors)`
        - actors → `objectMapper.writeValueAsString(actors)`
        - genres → `String.join(",", genres)`
        - rating → `Double.parseDouble(rating)`
        - votes → `Integer.parseInt(votes)`
        - **posterUrl → `/posters/{douban_id}.jpg`**（本地文件路径）
     6. 批量 `movieRepository.saveAll(movies)`
     7. 打印日志: "已导入 20 条电影数据"

2. 在 `pom.xml` 中添加 Jackson 依赖（如尚不存在）：
   ```xml
   <dependency>
       <groupId>com.fasterxml.jackson.core</groupId>
       <artifactId>jackson-databind</artifactId>
   </dependency>
   ```

**注意**: 项目根目录运行 `mvn spring-boot:run` 时，当前工作目录是项目根目录。路径 `scraper/output/data/movies.json` 是相对于工作目录的。

如果运行时工作目录不确定，加一个 fallback：先尝试 `scraper/output/data/movies.json`，再尝试 `../scraper/output/data/movies.json`。

2. 复制海报文件：将 `scraper/output/posters/` 里对应的 20 张 `{douban_id}.jpg` 复制到 `frontend/public/posters/`（Vite 静态资源目录）
   - 如果复制脚本不方便，手动复制一次即可

**Must NOT do**:
- 不要硬编码电影数据到 Java 代码里 — 从 JSON 文件读取
- 不要导入最后 5 条（保留给 Admin 管理功能测试）

**Acceptance Criteria**:
- [ ] 首次启动后端 → `movie` 表自动创建 → 自动导入 20 条电影
- [ ] 第二次启动 → 不再重复导入（count>0 跳过）
- [ ] 数据库中有 20 条电影记录

**QA Scenarios**:
```
Scenario: 首次启动自动导入
  Tool: Bash
  Steps: 1. 删除后端目录下的 movie-system.db
         2. 复制海报: Copy-Item "scraper/output/posters/1292052.jpg" "frontend/public/posters/" (仅测试用)
         3. 启动: cd backend && mvn spring-boot:run
         4. 观察控制台日志: 出现 "已导入 20 条电影数据"
         5. curl -s http://localhost:8080/api/movies | python -c "import sys,json; print(json.load(sys.stdin)['data']['total'])"
  Expected: 输出 20

Scenario: 重复启动不重复导入
  Tool: Bash
  Steps: 1. 再次启动后端
         2. 观察控制台日志
  Expected: 无 "已导入" 日志, curl 查询 total 仍然为 20
```

---

### Wave 3 — 前端组件

---

#### 3.1 API 模块 (api/movie.ts)

**What to do**:
1. 创建 `src/api/movie.ts`
2. 导入 `request` from `./request`
3. 导入 `ApiResponse`, `PageResult` from `@/types/api`
4. 导入 `Movie` from `@/types/movie`

```typescript
import request from './request'
import type { ApiResponse, PageResult } from '@/types/api'
import type { Movie, MovieQueryParams } from '@/types/movie'

// 获取电影列表（公开接口，不需要token）
export function getMovies(params: MovieQueryParams) {
  return request.get<ApiResponse<PageResult<Movie>>>('/movies', { params })
}

// 获取电影详情（需要登录）
export function getMovieDetail(id: number) {
  return request.get<ApiResponse<Movie>>(`/movies/${id}`)
}
```

**Acceptance Criteria**:
- [ ] `api/movie.ts` 定义并导出 `getMovies` 和 `getMovieDetail`
- [ ] TS 编译无错误

---

#### 3.2 BannerCarousel.vue

**What to do**:
1. 创建 `src/components/BannerCarousel.vue`
2. Props: `movies: Movie[]`（最多5部最高评分电影）
3. 使用 Element Plus `el-carousel` 组件
   - `height="420px"`
   - `indicator-position="outside"`
   - `interval="4000"`（4秒自动切换）
4. 每个 `el-carousel-item`:
   - 背景使用电影的 `posterUrl` 作为大图背景（`background-size: cover`）
   - 叠加半透明渐变遮罩（让文字可读）
   - 左下角显示电影标题、评分、年份
   - 整张 Banner 可点击，跳转到 `/movie/{id}`
5. 响应式：
   - 桌面端高度 420px
   - 移动端高度 240px

**Scoped CSS**:
- Banner 容器圆角 `var(--border-radius)`
- 标题文字白色大号，阴影增强可读性
- 评分用金色 `var(--color-rating)`

**Must NOT do**:
- 不要在组件内 fetch 数据——只通过 props 接收
- 不要引入额外的轮播库——直接用 Element Plus el-carousel

**Acceptance Criteria**:
- [ ] 组件接收 `movies` prop 并渲染 5 个轮播项
- [ ] 自动轮播每 4 秒切换
- [ ] 底部指示器显示当前位置
- [ ] 点击 Banner 跳转到电影详情页

---

#### 3.3 MovieCard.vue

**What to do**:
1. 创建 `src/components/MovieCard.vue`
2. Props: `movie: Movie`
3. 卡片结构:

```
┌─────────────┐
│             │
│   海报封面   │  ← posterUrl, 宽高比 3:4
│   (img)     │
│             │
├─────────────┤
│ 片名        │  ← 单行溢出省略号
│ ⭐ 9.7      │  ← 金色星星 + 评分
└─────────────┘
```

4. 交互:
   - 卡片 hover 时轻微上移 + 阴影加深 (`--shadow-hover`)
   - transition 0.3s
   - 整张卡片可点击 → `router.push(/movie/${movie.id})`
5. 海报加载失败时显示占位图（灰色背景 + 🎬 图标）

**Scoped CSS**:
- 卡片宽 100%（父容器 grid 控制宽度）
- 背景 `var(--bg-card)`
- 圆角 `var(--border-radius)`
- 阴影 `var(--shadow-card)`
- 片名用 `var(--text-primary)`，溢出省略（text-overflow: ellipsis）
- 评分用 `var(--color-rating)`

**Must NOT do**:
- 不要固定卡片宽度——由父容器 grid 控制

**Acceptance Criteria**:
- [ ] 卡片展示海报、片名、评分
- [ ] hover 时有上移动画和阴影变化
- [ ] 点击卡片跳转到 `/movie/{id}`
- [ ] 海报加载失败时显示占位图

---

### Wave 4 — 前端页面

---

#### 4.1 Home.vue 完整实现

**What to do**:
1. 替换 `views/user/Home.vue` 的占位内容

**页面结构**:
```
.page-container
  ├─ BannerCarousel (Top5 评分最高)
  │
  ├─ .genre-bar
  │   ├─ el-tag "全部" :type="activeGenre === '' ? 'primary' : 'info'"
  │   └─ el-tag × N  :type="activeGenre === genre ? 'primary' : 'info'"
  │     每个 genre（从电影数据中动态提取去重）
  │
  ├─ .movie-grid (display: grid, 5列, gap: 20px)
  │   └─ MovieCard × N
  │
  └─ .pagination-wrapper (居中)
      └─ el-pagination
          :current-page / :page-size / :total
          @current-change 重新加载
```

**Script 逻辑**:
```typescript
// 状态
const movieList = ref<Movie[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)
const activeGenre = ref('')
const keyword = ref('')  // 从路由 query 读取

// 从路由获取 keyword 参数
const route = useRoute()
watch(() => route.query.keyword, (val) => {
  keyword.value = (val as string) || ''
  currentPage.value = 1
  fetchMovies()
})

// 计算全部 genre 列表（从已加载数据中提取）
const allGenres = computed(() => {
  const set = new Set<string>()
  movieList.value.forEach(m => {
    m.genres.split(',').forEach(g => {
      if (g.trim()) set.add(g.trim())
    })
  })
  return Array.from(set)
})

// 筛选
function filterByGenre(genre: string) {
  activeGenre.value = genre
  currentPage.value = 1
  fetchMovies()
}

// 获取数据
async function fetchMovies() {
  const params: MovieQueryParams = {
    page: currentPage.value,
    pageSize: pageSize.value,
  }
  if (activeGenre.value) params.genre = activeGenre.value
  if (keyword.value) params.keyword = keyword.value
  const res = await getMovies(params)
  movieList.value = res.data.data.list
  total.value = res.data.data.total
}
```

**CSS Grid 布局**:
```scss
.movie-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 20px;
  margin-top: 20px;

  @media (max-width: 1200px) {
    grid-template-columns: repeat(4, 1fr);
  }
  @media (max-width: 768px) {
    grid-template-columns: repeat(2, 1fr);
  }
}
```

**未找到时的空状态**: 显示 "未找到相关电影" 提示

**Must NOT do**:
- 不要在 Home.vue 中管理搜索输入（搜索框在 UserLayout 中）
- 不要在组件内直接定义 Top5 逻辑（从 API 获取全部数据后在前端排序取前5给Banner）

**Acceptance Criteria**:
- [ ] 页面显示 Banner 轮播（Top5 评分最高电影）
- [ ] 下方显示 5 列电影卡片网格
- [ ] 分类标签点击后筛选电影
- [ ] 搜索关键词通过 URL 参数传递并生效
- [ ] 分页正常切换
- [ ] 空状态显示提示
- [ ] 响应式布局 5列→4列→2列

---

#### 4.2 MovieDetail.vue 完整实现

**What to do**:
1. 替换 `views/user/MovieDetail.vue` 的占位内容
2. 从 URL 参数 `:id` 获取电影 ID
3. 调用 `getMovieDetail(id)` 获取数据
4. 页面布局:

```
.page-container
  ├─ .back-btn (el-button, 返回首页)
  │
  └─ .detail-layout (flex row)
      ├─ .poster-section (左, 宽 300px)
      │   └─ img (posterUrl, 圆角)
      │
      └─ .info-section (右, flex: 1)
          ├─ h1.title (片名)
          ├─ .rating-bar
          │   ├─ ⭐ rating 大字
          │   └─ votes 评分人数
          ├─ .meta-grid (2列网格)
          │   ├─ 年份: {{ year }}
          │   ├─ 地区: {{ region }}
          │   ├─ 语言: {{ language }}
          │   ├─ 片长: {{ runtime }}
          │   └─ 又名: {{ aka }}
          ├─ .genre-tags
          │   └─ el-tag × N (genres 拆分)
          ├─ .directors-actors
          │   ├─ 导演: 名称列表 (JSON.parse)
          │   └─ 演员: 名称列表
          ├─ .summary
          │   └─ {{ summary }}
          └─ .douban-link
              └─ a (href=detailUrl, target=_blank) 豆瓣详情
```

**Loading 状态**: 数据加载中显示 `el-skeleton` 骨架屏
**Error 状态**: 如果 id 不存在或请求失败，显示 "电影不存在" 提示

**Must NOT do**:
- 不要在这里实现选座、场次、评论（那是后续模块）
- 不要在后端返回 HTML 格式的 summary——直接展示文本

**Acceptance Criteria**:
- [ ] 已登录用户可访问 `/movie/1` 看到完整电影详情
- [ ] 未登录用户访问 `/movie/1` 被重定向到登录页
- [ ] 显示海报、片名、评分、元信息、类型标签、导演演员、简介
- [ ] 加载中显示骨架屏
- [ ] 无效 ID 显示错误提示
- [ ] 响应式布局（移动端海报在上方，信息在下方）

---

#### 4.3 UserLayout.vue 搜索框联动

**What to do**:
1. 修改 `layouts/UserLayout.vue`
2. 给 `el-input` 绑定 `v-model="searchKeyword"`
3. 监听 `keydown.enter` 事件 → 跳转到首页并带上搜索参数
4. 如果当前已经在首页，直接在当前页触发搜索

```typescript
const router = useRouter()
const route = useRoute()
const searchKeyword = ref('')

function handleSearch() {
  if (!searchKeyword.value.trim()) return
  router.push({
    path: '/',
    query: { keyword: searchKeyword.value.trim() }
  })
}
```

5. 输入框添加 `clearable` 属性，清空时回到首页无搜索状态

**Must NOT do**:
- 不要在 UserLayout 中执行 API 调用（只负责导航）
- 搜索框 placeholder 改为 "搜索电影名称"

**Acceptance Criteria**:
- [ ] 在搜索框输入文字 → 按 Enter → 跳转到首页并展示搜索结果
- [ ] 搜索框可以清空 → 回到全部电影列表
- [ ] 搜索框有合适的 placeholder 提示

---

### Wave 5 — 全模块验证

---

#### 5.1 完整验证

**What to do**:
1. 确认后端正常启动，20条数据已导入
2. 确认前端正常启动，Banner/卡片/分页都正常
3. 完整走一遍用户流程

**Verification Checklist**:
- [ ] 打开 `http://localhost:5173` → 看到带 Top5 Banner 的首页
- [ ] Banner 自动轮播，每 4 秒切换
- [ ] 点击 Banner 上的电影 → 跳转到登录页（因详情页要求登录）
- [ ] 登录（user/123456）→ 回到首页
- [ ] 点击电影卡片 → 进入电影详情页，信息完整
- [ ] 点击分类标签（如"剧情"）→ 只显示剧情类电影
- [ ] 在搜索框输入"肖申克"→ Enter → 首页显示搜索结果
- [ ] 翻页正常，每页 20 条
- [ ] 未登录时直接访问 `/movie/1` → 被重定向到登录页
- [ ] 响应式：缩小浏览器宽度 → 卡片列数减少

---

## 四、文件清单

### 新建文件

| 文件路径 | 说明 |
|---------|------|
| `backend/src/main/java/com/movie/system/entity/Movie.java` | Movie 实体 |
| `backend/src/main/java/com/movie/system/repository/MovieRepository.java` | Movie 数据访问 |
| `backend/src/main/java/com/movie/system/dto/response/MovieDTO.java` | Movie 响应 DTO |
| `backend/src/main/java/com/movie/system/service/MovieService.java` | Movie 业务逻辑 |
| `backend/src/main/java/com/movie/system/controller/MovieController.java` | Movie API 接口 |
| `backend/src/main/java/com/movie/system/config/DataInitializer.java` | 启动时导入爬虫数据 |
| `frontend/src/types/movie.ts` | Movie 前端类型定义 |
| `frontend/src/api/movie.ts` | 电影 API 模块 |
| `frontend/src/components/BannerCarousel.vue` | Banner 轮播组件 |
| `frontend/src/components/MovieCard.vue` | 电影卡片组件 |

### 修改文件

| 文件路径 | 变更内容 |
|---------|---------|
| `frontend/src/styles/global.scss` | 添加 CSS 变量主题系统 |
| `frontend/src/views/user/Home.vue` | 从占位符替换为完整首页 |
| `frontend/src/views/user/MovieDetail.vue` | 从占位符替换为完整详情页 |
| `frontend/src/layouts/UserLayout.vue` | 搜索框绑定导航 |
| `backend/src/main/java/com/movie/system/config/SecurityConfig.java` | 添加 `/api/movies` GET 白名单 |

---

## 五、执行进度

### ✅ 已完成（后端）
```
✅ 1.1 CSS变量主题系统
✅ 1.2 Movie实体 + Repository + DTO + toDTO()
✅ 2.1 MovieService + MovieController + SecurityConfig
✅ 2.2 数据导入 (scraper/import_movies.py → SQLite, 25条)
✅ 后端API验证通过 (分页/Top5/详情权限)
```

### ✅ 待完成（前端—已完成）
```
✅ 1.3 前端 Movie 类型定义 (types/movie.ts)
✅ 3.1 API模块 (api/movie.ts)
✅ 3.2 BannerCarousel.vue (模糊背景+居中海报)
✅ 3.3 MovieCard.vue (信息叠加海报遮罩)
✅ 4.1 Home.vue (Banner+搜索+分类+5列网格+分页)
✅ 4.2 MovieDetail.vue (海报+信息+简介+购票按钮)
✅ 4.3 UserLayout.vue (搜索结果联动，个人中心下拉修复)
✅ 4.4 海报本地化 (static/posters/ + 安全配置 + vite代理)
✅ 5.1 全模块验证通过
```

---

## 六、注意事项

1. **海报文件复制**: `frontend/public/` 是 Vite 的静态资源目录，放入其中的文件在开发时可直接通过 `/文件名` 访问。复制命令参考: `Copy-Item -Path "scraper/output/posters/*.jpg" -Destination "frontend/public/posters/"`。注意只复制前 20 条对应的海报（douban_id 与导入数据匹配）。
2. **genres 查询性能**: 当前用 `findByGenresContaining` 做 LIKE 查询，数据量小没问题。后续数据量大时可加 genres 字段的索引或改用独立表。
3. **Banner Top5 逻辑**: 当前在 Home.vue 中从 API 获取全部数据后取前5。如果数据量大，可在后端加 `/api/movies/top` 接口。
4. **详情页权限**: 因为 `SecurityConfig` 里只白名单了精确路径 `/api/movies`，`/api/movies/{id}` 会走 `.anyRequest().authenticated()` → 需要登录。这符合需求。
