# 管理员模块：影厅管理 + 排片管理

## TL;DR
> **Summary**: 实现管理员端影厅 CRUD 和排片 CRUD，后端 Spring Boot + 前端 Vue 3/Element Plus。
> **Deliverables**: Hall 实体/Repository/Service/Controller | HallManage.vue 表格+弹窗 | Showtime 实体/Repository/Service/Controller | ShowtimeManage.vue 表格+弹窗 | 管理员权限控制
> **Effort**: Medium
> **Parallel**: YES — Wave 1 Hall 后端 + Wave 2 Hall 前端 | Wave 3 Showtime 后端 + Wave 4 Showtime 前端
> **Critical Path**: Hall 实体 → Hall 后端 API → Hall 前端页面 → Showtime 实体（依赖 Hall+Movie）→ Showtime 后端 API → Showtime 前端页面

---

## 一、决策记录

| # | 决策 | 选项 | 理由 |
|---|------|------|------|
| 1 | API 路径 | `/api/admin/halls`, `/api/admin/showtimes` | 与公开 API 隔离，方便权限控制 |
| 2 | 管理员权限 | `SecurityConfig` 加 `.requestMatchers("/api/admin/**").hasRole("ADMIN")` | JWT 已携带角色信息（ROLE_ADMIN），直接利用 Spring Security |
| 3 | 座位图存储 | Hall 的 seatMap 存 JSON 字符串，格式 `{"rows":8,"cols":10,"seats":[[...]]}` | 灵活，后期选座直接读取 |
| 4 | Showtime 展示 | 后端 DTO 直接包含 movieTitle 和 hallName（关联查询），前端不用自己拼 | 减少前端复杂度 |
| 5 | 前端 CRUD 模式 | el-table + el-dialog（弹窗新增/编辑）+ el-form | 全站统一，MovieManage 也打算用这个模式 |
| 6 | 排序 | Hall 按 id 升序，Showtime 按 showDate + showTime 降序（最新排片在前） | 管理员使用习惯 |

---

## 二、技术方案

### 2.1 Hall 实体设计

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long (PK, 自增) | 主键 |
| name | String(50), NOT NULL | 影厅名称，如 "1号厅"、"IMAX厅" |
| rows | Integer, NOT NULL | 座位行数 |
| cols | Integer, NOT NULL | 座位列数 |
| seatMap | TEXT | 座位图 JSON（预留，可选） |
| status | String(20), default "ENABLED" | ENABLED / DISABLED |
| createTime | LocalDateTime | 自动 |
| updateTime | LocalDateTime | 自动 |

### 2.2 Showtime 实体设计

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long (PK, 自增) | 主键 |
| movieId | Long, NOT NULL | 关联 movie 表 |
| hallId | Long, NOT NULL | 关联 hall 表 |
| showDate | String(20), NOT NULL | 放映日期，如 "2026-06-15" |
| showTime | String(10), NOT NULL | 放映时间，如 "19:30" |
| price | Double, NOT NULL | 票价，如 45.00 |
| status | String(20), default "SHOWING" | SHOWING / ENDED / CANCELLED |
| createTime | LocalDateTime | 自动 |
| updateTime | LocalDateTime | 自动 |

> Showtime 不需要 JPA ManyToOne 关联，直接用 movieId + hallId 存外键。查询时手动 Join 获取 movie.title 和 hall.name。

### 2.3 管理员权限

在 `SecurityConfig.java` 添加：
```java
.requestMatchers("/api/admin/**").hasRole("ADMIN")
```

### 2.4 前端 CRUD 模式

每个管理页面通用结构：
```
<template>
  <!-- 顶部：标题 + 新增按钮 -->
  <div class="page-header">
    <h2>影厅管理</h2>
    <el-button type="primary" @click="openDialog()">新增影厅</el-button>
  </div>

  <!-- 表格 -->
  <el-table :data="list" border>
    <el-table-column prop="name" label="名称" />
    <el-table-column prop="rows" label="行数" />
    ...
    <el-table-column label="操作">
      <el-button @click="openDialog(row)">编辑</el-button>
      <el-button @click="handleDelete(row.id)">删除</el-button>
    </el-table-column>
  </el-table>

  <!-- 弹窗 -->
  <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑' : '新增'">
    <el-form :model="form">
      ...
    </el-form>
    <el-button @click="handleSave">保存</el-button>
  </el-dialog>
</template>
```

---

## 三、执行波次

### Wave 1: Hall 后端

| # | 任务 | 文件 | 说明 |
|---|------|------|------|
| 1.1 | Hall 实体 | `entity/Hall.java` | JPA Entity + @PrePersist/@PreUpdate |
| 1.2 | Hall DTO | `dto/request/HallRequest.java` + `dto/response/HallDTO.java` | 请求/响应分离 |
| 1.3 | Hall Repository | `repository/HallRepository.java` | JPA 基础 CRUD |
| 1.4 | Hall Service | `service/HallService.java` | listAll / getById / create / update / delete |
| 1.5 | Hall Controller | `controller/admin/HallController.java` | REST: GET/POST/PUT/DELETE `/api/admin/halls` |
| 1.6 | SecurityConfig 更新 | `config/SecurityConfig.java` | 加管理员权限拦截 |

### Wave 2: Hall 前端

| # | 任务 | 文件 | 说明 |
|---|------|------|------|
| 2.1 | Hall API 模块 | `api/admin/hall.ts` | 封装 CRUD 请求 |
| 2.2 | HallManage.vue | `views/admin/HallManage.vue` | 表格+弹窗完整实现 |

### Wave 3: Showtime 后端

| # | 任务 | 文件 | 说明 |
|---|------|------|------|
| 3.1 | Showtime 实体 | `entity/Showtime.java` | JPA Entity |
| 3.2 | Showtime DTO | `dto/request/ShowtimeRequest.java` + `dto/response/ShowtimeDTO.java` | 返回含 movieTitle + hallName |
| 3.3 | Showtime Repository | `repository/ShowtimeRepository.java` | 按日期/电影查询 |
| 3.4 | Showtime Service | `service/ShowtimeService.java` | CRUD + 关联查询 |
| 3.5 | Showtime Controller | `controller/admin/ShowtimeController.java` | REST: GET/POST/PUT/DELETE `/api/admin/showtimes` |

### Wave 4: Showtime 前端

| # | 任务 | 文件 | 说明 |
|---|------|------|------|
| 4.1 | Showtime API 模块 | `api/admin/showtime.ts` | 封装 CRUD 请求 |
| 4.2 | ShowtimeManage.vue | `views/admin/ShowtimeManage.vue` | 表格+弹窗（含电影/影厅下拉选择） |

### Wave 5: 验证

| # | 任务 | 说明 |
|---|------|------|
| 5.1 | 影厅 CRUD 验证 | 新增/编辑/删除/列表 |
| 5.2 | 排片 CRUD 验证 | 新增/编辑/删除/列表/按日期筛选 |
| 5.3 | 权限验证 | 普通用户访问 /api/admin/* 返回 403 |

---

## 四、TODOs

### Wave 1: Hall 后端

---

- [ ] 1.1 创建 Hall 实体

  **What to do**: 在 `entity/Hall.java` 创建 JPA Entity，字段见 2.1 节。实现 `@PrePersist` / `@PreUpdate` 自动填充时间。
  **Must NOT do**: 不需要关联关系（没有 ManyToOne 或 OneToMany）

  **References**:
  - Pattern: `entity/Movie.java` — JPA 实体结构、注解、时间戳处理
  - Pattern: `entity/User.java` — @PrePersist / @PreUpdate 写法

  **Acceptance Criteria**:
  - [ ] Hall 类有 @Entity、@Table、@Data 注解
  - [ ] 所有字段类型和长度正确
  - [ ] createTime / updateTime 自动填充

---

- [ ] 1.2 创建 Hall DTO

  **What to do**:
  - `dto/request/HallRequest.java`：name, rows, cols, seatMap, status
  - `dto/response/HallDTO.java`：id + 上述所有字段

  **References**:
  - Pattern: `dto/response/MovieDTO.java` — @Data + @NoArgsConstructor + @AllArgsConstructor

  **Acceptance Criteria**:
  - [ ] HallRequest 不含 id（新增时无 id，编辑时从路径取）
  - [ ] HallDTO 含所有展示字段

---

- [ ] 1.3 创建 HallRepository

  **What to do**: `repository/HallRepository.java`，继承 JpaRepository<Hall, Long>。基础 CRUD 由 JPA 提供。

  **References**:
  - Pattern: `repository/MovieRepository.java`

  **Acceptance Criteria**:
  - [ ] 继承 JpaRepository
  - [ ] 不需要额外方法

---

- [ ] 1.4 创建 HallService

  **What to do**: `service/HallService.java`，实现 listAll()、getById()、create()、update()、delete()。

  **References**:
  - Pattern: `service/MovieService.java` — Service 层结构、Result 封装
  - API: `common/Result.java` — 统一响应

  **Acceptance Criteria**:
  - [ ] listAll 返回所有影厅列表
  - [ ] create 时检查 name 是否为空
  - [ ] delete 时检查影厅是否存在
  - [ ] 删除返回 boolean 或抛出统一异常

---

- [ ] 1.5 创建 HallController

  **What to do**: `controller/admin/HallController.java`，路径 `/api/admin/halls`。实现：
  - GET /api/admin/halls — 列表
  - GET /api/admin/halls/{id} — 详情
  - POST /api/admin/halls — 新增
  - PUT /api/admin/halls/{id} — 编辑
  - DELETE /api/admin/halls/{id} — 删除

  **Must NOT do**: 不要把 HallController 放到 controller/ 根目录，应放在 controller/admin/ 下

  **References**:
  - Pattern: `controller/MovieController.java` — @RestController、@RequestMapping、@RequiredArgsConstructor
  - Pattern: `common/Result.java` — Result.success() / Result.badRequest()

  **Acceptance Criteria**:
  - [ ] 所有端点返回 Result<T> 统一格式
  - [ ] PUT 和 DELETE 的参数是路径变量 @PathVariable
  - [ ] 新增和编辑用 @RequestBody

---

- [ ] 1.6 更新 SecurityConfig

  **What to do**: 在 `authorizeHttpRequests` 链里添加 `.requestMatchers("/api/admin/**").hasRole("ADMIN")`，放在 `.anyRequest().authenticated()` 之前。

  **References**:
  - File: `config/SecurityConfig.java` 第 36-40 行

  **Acceptance Criteria**:
  - [ ] 添加后 admin 端点只允许 ADMIN 角色访问
  - [ ] 普通用户访问返回 403

---

### Wave 2: Hall 前端

---

- [ ] 2.1 创建前端 hall.ts API 模块

  **What to do**: `api/admin/hall.ts`，封装 5 个 API 函数：getHallList、getHallById、createHall、updateHall、deleteHall。

  **Must NOT do**: 不要把 hall.ts 放到 api/ 根目录，应放在 api/admin/ 下

  **References**:
  - Pattern: `api/movie.ts` — request.get/post/put/delete 写法

  **Acceptance Criteria**:
  - [ ] 每个函数使用正确的 HTTP 方法
  - [ ] 路径前缀为 `/admin/halls`

---

- [ ] 2.2 实现 HallManage.vue

  **What to do**: 完整的影厅管理页面，包含：
  - 顶部：标题 + "新增影厅" 按钮
  - el-table 列：ID、名称、行数、列数、状态、创建时间、操作（编辑/删除）
  - el-dialog 表单：名称、行数/列数、状态
  - 删除前确认（ElMessageBox.confirm）

  **Must NOT do**: 先不实现 seatMap 编辑，保留空字段

  **References**:
  - Pattern: `components/BannerCarousel.vue` — Vue 3 `<script setup>` 写法
  - Element Plus: el-table, el-dialog, el-form, el-input, ElMessage, ElMessageBox

  **Acceptance Criteria**:
  - [ ] 页面加载时自动拉取影厅列表
  - [ ] 新增/编辑后表格自动刷新
  - [ ] 删除有确认弹窗
  - [ ] 操作成功/失败有 ElMessage 提示

  **QA Scenarios**:
  ```
  Scenario: 新增影厅
    Tool: Playwright
    Steps: 点击「新增影厅」→ 填写名称、行数8、列数10 → 点击保存
    Expected: 表格新增一行，显示 8 行 10 列

  Scenario: 删除影厅
    Tool: Playwright
    Steps: 点击某行的「删除」→ 确认弹窗点击确定
    Expected: 该行从表格消失，出现成功提示
  ```

---

### Wave 3: Showtime 后端

---

- [ ] 3.1 创建 Showtime 实体

  **What to do**: 在 `entity/Showtime.java` 创建 JPA Entity，字段见 2.2 节。

  **References**:
  - Pattern: `entity/Movie.java`

  **Acceptance Criteria**:
  - [ ] 字段类型和长度正确
  - [ ] movieId 和 hallId 为 Long 类型（不设 JPA 外键约束，SQLite 不支持）

---

- [ ] 3.2 创建 Showtime DTO

  **What to do**:
  - `dto/request/ShowtimeRequest.java`: movieId, hallId, showDate, showTime, price, status
  - `dto/response/ShowtimeDTO.java`: id + 上述所有字段 + movieTitle (String) + hallName (String)

  **References**:
  - Pattern: `dto/response/MovieDTO.java`

  **Acceptance Criteria**:
  - [ ] ShowtimeDTO 包含 movieTitle 和 hallName（Service 层填充）

---

- [ ] 3.3 创建 ShowtimeRepository

  **What to do**: `repository/ShowtimeRepository.java`，继承 JpaRepository<Showtime, Long>。添加：
  - findByShowDateOrderByShowTime(String showDate)
  - findByMovieId(Long movieId)
  - findAllByOrderByShowDateDescShowTimeDesc()

  **References**:
  - Pattern: `repository/MovieRepository.java`

  **Acceptance Criteria**:
  - [ ] 三个自定义查询方法正确

---

- [ ] 3.4 创建 ShowtimeService

  **What to do**: `service/ShowtimeService.java`。实现 CRUD + 关联查询。
  - listAll() → 查询 Showtime + Movie.title + Hall.name → 组装 DTO
  - getById(Long id) → 同上
  - create(ShowtimeRequest) → 保存
  - update(Long id, ShowtimeRequest) → 更新
  - delete(Long id) → 删除
  - 关联查询方式：手动查 MovieRepository 和 HallRepository 获取 title 和 name

  **References**:
  - Pattern: `service/MovieService.java`

  **Acceptance Criteria**:
  - [ ] listAll 返回的数据含 movieTitle 和 hallName
  - [ ] 创建时校验 movieId 和 hallId 对应的记录是否存在

---

- [ ] 3.5 创建 ShowtimeController

  **What to do**: `controller/admin/ShowtimeController.java`，路径 `/api/admin/showtimes`。实现：
  - GET /api/admin/showtimes — 列表（支持 ?date=2026-06-15 筛选）
  - GET /api/admin/showtimes/{id} — 详情
  - POST /api/admin/showtimes — 新增
  - PUT /api/admin/showtimes/{id} — 编辑
  - DELETE /api/admin/showtimes/{id} — 删除

  **References**:
  - Pattern: `controller/MovieController.java`

  **Acceptance Criteria**:
  - [ ] GET 支持可选 date 参数
  - [ ] 全部返回 Result<T> 格式

---

### Wave 4: Showtime 前端

---

- [ ] 4.1 创建前端 showtime.ts API 模块

  **What to do**: `api/admin/showtime.ts`，封装 5 个 API 函数，同 hall.ts 模式。

  **References**:
  - Pattern: `api/admin/hall.ts` — 即将在 2.1 创建

  **Acceptance Criteria**:
  - [ ] 每个函数使用正确的 HTTP 方法
  - [ ] 路径前缀为 `/admin/showtimes`

---

- [ ] 4.2 实现 ShowtimeManage.vue

  **What to do**: 排片管理页面，包含：
  - 顶部：标题 + "新增排片" 按钮 + 日期筛选器（el-date-picker）
  - el-table 列：ID、电影名称、影厅名称、日期、时间、票价、状态、操作
  - el-dialog 表单：电影下拉（从 /api/movies 获取）、影厅下拉（从 /api/admin/halls 获取）、日期、时间、票价
  - 电影和影厅选择器用 el-select，加载时获取选项列表

  **Must NOT do**: 不需要处理票价的格式化，保留 double 原始值

  **References**:
  - Pattern: `HallManage.vue` — 即将在 2.2 创建
  - Element Plus: el-select, el-date-picker, el-time-picker, el-input-number

  **Acceptance Criteria**:
  - [ ] 页面加载时自动拉取排片列表
  - [ ] 日期筛选器切换时刷新列表
  - [ ] 新增弹窗中电影和影厅为下拉选择
  - [ ] 删除有确认弹窗

  **QA Scenarios**:
  ```
  Scenario: 新增排片
    Tool: Playwright
    Steps: 点击「新增排片」→ 选择电影 → 选择影厅 → 选日期和时间 → 填票价 → 保存
    Expected: 表格新增一行，显示正确的电影、影厅、日期、时间、票价

  Scenario: 按日期筛选
    Tool: Playwright
    Steps: 点击日期选择器 → 选一个日期
    Expected: 表格只显示该日期的排片
  ```

---

### Wave 5: 验证

---

- [ ] 5.1 影厅 CRUD 验证
  - [ ] 新增影厅（名称、行数、列数）→ 成功
  - [ ] 编辑影厅 → 数据更新
  - [ ] 删除影厅 → 成功移除
  - [ ] 不填名称提交 → 提示错误

- [ ] 5.2 排片 CRUD 验证
  - [ ] 新增排片（选电影、选影厅、日期时间、票价）→ 成功
  - [ ] 编辑排片 → 数据更新
  - [ ] 删除排片 → 成功移除
  - [ ] 按日期筛选 → 正确过滤

- [ ] 5.3 权限验证
  - [ ] 未登录访问 /api/admin/halls → 401
  - [ ] user 角色访问 /api/admin/halls → 403
  - [ ] admin 角色访问 → 200

## 五、Commit 策略

- Wave 1+2 完成后: `feat(admin): implement hall management CRUD`
- Wave 3+4 完成后: `feat(admin): implement showtime management CRUD`
- Wave 5: 不单独提交，合入上一次
