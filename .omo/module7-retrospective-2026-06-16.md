# 模块 7 前端开发回顾 — 2026-06-16

> 本文档记录本次开发过程中的思路、决策、问题，并回答上一次 handoff 中的 10 个问题。

---

## 一、今日开发流程

### 阶段 1：上下文加载 & 规划

从 `.omo/handoffs/handoff-2026-06-16-module7.md` 恢复上下文，确认模块 7 后端已完成（上次 commit `3761033`），本次目标是前端 SeatMap.vue 和 SeatSelection.vue。

读取 `movie-system2.md` 获取整体架构认知，并保存 handoff 副本。

### 阶段 2：后端清理 & 简化

**删除 `SeatService.lockSeats()` 中的懒清理逻辑**
- 删除了 `isConflict()` 和 `doLock()` 辅助方法
- `lockSeats` 简化为只检查 `status != "AVAILABLE"` 时抛异常
- 原因：用户不会点击灰色座位，懒清理永远不会触发，只保留定时任务 30s + 前端主动释放

**恢复 `Objects.requireNonNull()`**
- 三处 `saveAll(showSeats)` 调用处恢复 `Objects.requireNonNull()` 包装
- 消除 Eclipse null type safety 警告

### 阶段 3：前端组件开发

**SeatMap.vue** — 座位图组件
- 银幕 + 行列标签 + 座位网格
- 三种颜色：白色=可选、灰色=已售/已锁(不区分)、黄色=用户选择
- 图例只保留「可选」和「已售」两项

**seat.ts** — 选座 API 模块
- `getSeatMap(showtimeId)` → `GET /api/showtimes/{id}/seats`
- `lockSeats(showtimeId, seatIds)` → `POST /api/seats/lock` (JSON body)
- `releaseSeats(showtimeId, seatIds)` → `POST /api/seats/release` (JSON body)

**SeatSelection.vue** — 选座页面（后被弹窗替代）
- 加载座位图 → 选座 → 锁定 → 倒计时 → 释放

### 阶段 4：后端扩展

**ShowtimeService.getByMovieId()**
- 通过 movieId 查询所有场次，填充 movieTitle 和 hallName

**MovieController GET /api/movies/{movieId}/showtimes**
- 新端点，返回电影的所有场次列表

**SecurityConfig 收紧**
- 旧：`/api/movies`, `/api/movies/top`, `/api/movies/**` 都公开
- 新：仅 `/api/movies` 和 `/api/movies/top` 公开
- 电影详情和场次查询需要登录

### 阶段 5： MovieDetail.vue 初版

重写电影详情页，加入场次列表。每个场次显示日期、时间、影厅、价格、「选座」按钮。
点击「选座」跳转 `/seat/{showtimeId}`。

移除 `HallManage.vue` 和 `ShowtimeManage.vue` 的管理端 ID 列。

### 阶段 6：问题爆发 & 修复

#### 问题 1：500 内部错误
**表现**：点击电影详情报 500
**根因**：后端进程 PID 17352 启动于 23:16，代码保存于 23:21-23:23，未重启。
**修复**：杀掉旧进程，IntelliJ 自动重启（PID 11100）。

#### 问题 2：找不到「购票按钮」
**表现**：详情页能打开，但没有购票按钮
**根因**：新设计用场次列表替代了独立购票按钮，用户期望保留原来的大按钮
**修复**：
- 恢复大按钮（🎫 选座购票）
- 点击跳转到独立的场次选择页 `/showtime/:movieId`
- 详情页下方预留评论区位置

#### 问题 3：座位数据为空
**表现**：选择场次后座位图为空（「暂无座位数据」）
**根因**：影厅 5（8 行 × 10 列）有 hall 记录，但 `seat` 表为空。`HallService.create()` 只保存了影厅元数据，没有生成具体座位记录。`SeatService.initShowSeats()` 查询 `seatRepository.findByHallId()` 返回空列表，无法创建 ShowSeat。
**临时修复**：手动向 `seat` 表插入 80 条记录（Python 脚本）
**永久修复**：修改 `HallService.create()`，建影厅时自动生成 A1~H10 共 80 个座位
**教训**：这是一个设计遗漏——建影厅时从未考虑过初始化 seat 表

#### 问题 4：独立页面 vs 弹窗
**需求变化**：用户希望场次选择和座位选择以弹窗形式在详情页内完成，而不是跳转独立页面
**改动**：
- 新建 `SeatDialog.vue` 弹窗组件
- MovieDetail.vue 增加两个弹窗：场次选择 + 座位选择
- 删除 `ShowtimeSelection.vue`、`SeatSelection.vue` 和对应的路由

---

## 二、关键设计决策

### 1. 懒清理删除
**决策**：删除 `lockSeats()` 中的 `isConflict()` / `doLock()` 懒清理逻辑
**理由**：用户不会点击灰色座位，懒清理永远不会触发。唯一擦屁股的路径是定时任务 30s 一次 + 前端主动释放。

### 2. 颜色映射简化
- 后端 LOCKED / SOLD 对前端透明，统一显示灰色
- 图例只保留「可选」和「已售」两项
- 用户选择的座位显示黄色

### 3. Objects.requireNonNull()
保留在所有 `saveAll()` 调用处，消除 Eclipse null type safety 警告。这是 Lombok `@Data` + JPA 与 Eclipse 静态分析之间已知的摩擦点。

### 4. 场次接口权限
场次查询需要登录。非登录用户在路由守卫层就被拦截，不会看到详情页内容。

### 5. 弹窗取代独立页面
弹窗方案减少了页面跳转，体验更连贯。选座完成后关闭弹窗回到详情页，而不是留在一个孤立的页面。

---

## 三、两次 handoff 的 10 个问题解答

以下问题来自上一次 handoff（`handoff-2026-06-16-module7.md` 的 USER REQUESTS）：

---

### Q1: 一步一步来，接下来时间不多，能做的不多

这是当时的需求约束——不要一次性推进过多内容，优先保证核心功能可运行。本次迭代严格遵守了这个原则：
1. 先做后端清理
2. 再做核心组件（SeatMap）
3. 再做页面集成（MovieDetail → SeatSelection）
4. 最后修复问题、打磨流程

每个步骤都是独立的可验证单元，随时可以停下来。

---

### Q2: 思考为什么用 Long 不用 long，这个地方本来就应该非空

**Long（包装类）vs long（基本类型）在 Spring Boot 项目中的选择：**

| 维度 | long | Long |
|------|------|------|
| 默认值 | 0 | null |
| JPA 实体 ID | ❌ `long id` + `@GeneratedValue` → 无法区分"未持久化"和"ID=0" | ✅ `Long id` + `@GeneratedValue` → null 表示未持久化 |
| Optional 语义 | 无法表达"可能没有值" | ✅ `findById()` 返回 `Optional`，天然适合包装类 |
| 方法参数约束 | 无法校验 | ✅ `Objects.requireNonNull(id)` 明确契约 |
| 大厂实践 | 阿里巴巴 Java 规范：DO 中用包装类 | ✅ 推荐 |

**结论**：Service 层参数用 `Long` 而非 `long`，因为：1) JPA 实体 ID 是 Long，保持一致；2) 可以用 `Objects.requireNonNull()` 显式声明非空约束；3) 符合业界规范（阿里巴巴 Java 开发手册明确要求 DO 中使用包装类）。

---

### Q3: 解释整个项目的参数类型选择（long vs Long），大厂项目用的什么

**项目中实际改动的范围**：`HallService`、`ShowtimeService`、`MovieService`、`SeatService` 的所有方法参数从 `long` 改为 `Long`。

**大厂项目实践**：
- **阿里巴巴**：Java 开发手册强制——"所有的 POJO 类属性必须使用包装数据类型"，"RPC 方法的返回值和参数必须使用包装数据类型"
- **理由**：`long` 的默认值 0 在数据库查询中可能导致"查到了 ID=0 的数据"这种难以排查的 bug
- **Spring 官方**：Spring Data JPA 的 `CrudRepository.findById()` 返回 `Optional<T>`，天然使用 Long
- **微服务场景**：Dubbo/gRPC 接口参数推荐包装类，因为基本类型无法表达 null（字段缺失 vs 值为 0）

**本项目的选择**：统一 Long + `Objects.requireNonNull()` → 既有编译期保护又有运行期校验。

---

### Q4: 修复 AuthService.register() 的原子性问题

**问题**：旧代码是"先检查用户名是否存在，再插入"的模式：
```java
if (userRepository.findByUsername(username).isPresent()) {
    return false;  // TOCTOU 竞态条件！
}
userRepository.save(user);
```

**竞态窗口**：两个线程同时注册同一用户名，检查都通过 → 都成功插入 → 数据不一致。

**修复方式**：利用数据库唯一约束 + `DataIntegrityViolationException`：
```java
@Transactional
public User register(RegisterRequest request) {
    User user = new User(...);
    try {
        return userRepository.save(user);
    } catch (DataIntegrityViolationException e) {
        throw new IllegalArgumentException("用户名已存在");
    }
}
```

**为什么这样更好**：
1. 消除了 TOCTOU 竞态条件（检查与操作合二为一）
2. 数据库是最终仲裁者（唯一约束）
3. 异常处理清晰（Spring 自动回滚事务）

---

### Q5: 分析 SeatService.lockSeats() 的代码质量

**旧代码的问题**（重构前）：
- 三层嵌套 if-else，可读性差
- 懒清理逻辑（isConflict/doLock）与实际锁定逻辑耦合
- 清理过期锁定的逻辑散布在 lockSeats 方法中（关注点混杂）

**重构后**（本次迭代）：
- 删除了懒清理（用户不会点击灰色座位，永远不会触发）
- `lockSeats` 简化为线性流程：查座位 → 逐个检查状态 → 不 AVAILABLE 就抛异常 → 锁定
- 定时任务 `releaseExpiredLocks` 每隔 30s 统一清理，与正常锁定路径完全解耦

**当前代码质量**：
```java
@Transactional
public LocalDateTime lockSeats(Long showtimeId, List<Long> seatIds, Long userId) {
    // 前置校验
    Objects.requireNonNull(...);
    List<ShowSeat> showSeats = showSeatRepository.findByShowtimeIdAndSeatIdIn(...);
    
    // 业务逻辑：线性检查 + 锁定
    for (ShowSeat showSeat : showSeats) {
        if (!"AVAILABLE".equals(showSeat.getStatus())) {
            throw new IllegalArgumentException("座位不可选");
        }
        showSeat.setStatus("LOCKED");
        showSeat.setLockedAt(now);
        showSeat.setLockedBy(userId);
    }
    
    showSeatRepository.saveAll(Objects.requireNonNull(showSeats));
    return expiresAt;
}
```

评分：逻辑清晰，单一职责，可测试性强。扣分点：`saveAll(Objects.requireNonNull())` 是 Lombok + Eclipse 静态分析的妥协产物。

---

### Q6: 解释为什么要提示哪些座位冲突

当用户锁定多个座位，其中部分已被他人锁定时，**精确提示冲突座位**比笼统返回"选座失败"更好。

理由：
1. **用户体验**：用户看到"座位 A3、B5 已被锁定"可以快速调整选择；笼统错误让用户不知道改了哪里
2. **减少重试**：精确信息让用户一次调整到位，减少重复请求
3. **技术可行性**：当前实现中，`findByShowtimeIdAndSeatIdIn` 返回的 List 的 size 可能小于请求的 seatIds size（已售的会被过滤？不对其实不会过滤）
   - 实际上当前实现没有过滤，而是全部查询出来后逐个检查
   - 遇到不可选的座位直接抛异常，异常消息里带座位标签
   - 优点：实现简单；缺点：一次只报告第一个冲突座位

**实际实现**：在 `labelOf()` 方法中通过 `seatRepository.findById(seatId)` 获取行列标签，拼成"A3"这样的消息。遇到第一个冲突就抛异常（fail-fast）。

可以改进的方式：收集所有冲突座位，拼成一条消息一次性返回。但这增加了代码复杂度，当前 fail-fast 方案对用户已经够用。

---

### Q7: 为什么选择异常而不是主动返回错误

**两种模式对比**：

**模式 A — 返回错误码/状态**：
```java
public LockResult lockSeats(...) {
    if (conflict) return LockResult.error("座位 A3 不可选");
    return LockResult.success(expiresAt);
}
```
- 调用方需要检查返回值 → 容易遗漏
- Service 方法签名膨胀（返回自定义 Result 类型）

**模式 B — 抛异常**（本项目选择）：
```java
public LocalDateTime lockSeats(...) {
    if (conflict) throw new IllegalArgumentException("座位 A3 不可选");
    return expiresAt;
}
```
- 调用方无需检查（异常会被全局拦截器统一处理）
- 方法签名干净——返回值就是实际数据
- `GlobalExceptionHandler` 集中处理所有业务异常，统一格式化为 `{code: 400, message: "..."}`

**选择异常的理由**：
1. **关注点分离**：Service 只关注业务逻辑和返回值，不关心 HTTP 状态码
2. **集中处理**：所有异常在同一地方格式化，风格统一
3. **不可忽略**：异常不能被静默忽略（相比返回值被跳过检查）
4. **Spring 生态**：Spring 的事务管理天然支持异常回滚（`@Transactional` 遇到 RuntimeException 自动回滚）

**结论**：对于"违反业务规则"的场景（座位已售、余额不足），抛异常是 Spring 生态下的标准做法。

---

### Q8: SeatVO 为什么命名不适用 DTO 规范

**问题**：旧代码中有 `SeatVO`，但项目其他地方都叫 `XXXDTO`（`MovieDTO`、`HallDTO`、`ShowtimeDTO`）。

**为什么 VO 不合适**：
- **VO (Value Object)**：在 DDD 中指不可变的值对象（如 `Money`、`Address`），没有唯一标识
- **DTO (Data Transfer Object)**：专用于层间数据传输，序列化为 JSON
- `SeatVO` 实际上是 API 响应的数据结构 → 应该叫 `SeatDTO`

**修复**：`SeatVO` → `SeatDTO`，与项目中 7 个其他 DTO 命名一致。

**命名规范总结**：
| 后缀 | 用途 | 示例 |
|------|------|------|
| DTO | 层间数据传输（API 请求/响应） | MovieDTO, SeatDTO |
| VO | 视图层展示对象（非本项目使用） | — |
| Entity | JPA 持久化实体 | Movie, Seat, ShowSeat |
| Request | 请求参数封装 | HallRequest, LoginRequest |

---

### Q9: Null type safety 警告怎么处理

**问题来源**：Eclipse + Lombok `@Data` + JPA 的组合产生了误报：
- `List<ShowSeat> showSeats = showSeatRepository.findByShowtimeId(showtimeId);`
- Eclipse 静态分析认为 `showSeats` 可能为 null（尽管 Spring Data JPA 保证不会返回 null）
- 传递给 `saveAll(showSeats)` 时 Eclipse 报 Null type safety 警告

**处理方案**：用 `Objects.requireNonNull()` 包装：
```java
showSeatRepository.saveAll(Objects.requireNonNull(showSeats));
```

**为什么不加 `@NonNull` 注解**：
- `@NonNull` 是运行时行为（Lombok 生成 null 检查代码），而 Eclipse 的静态分析需要的是编译时断言
- `Objects.requireNonNull()` 既满足 Eclipse 静态分析，又在运行时提供防御性编程

**为什么不忽略警告**：
- 项目应该对 null 安全采取零容忍策略
- 显式断言比 `@SuppressWarnings` 更有价值（文档化"这里不应该是 null"的意图）

---

### Q10: 整个项目的 long 问题都改

**改动范围**：`HallService`、`ShowtimeService`、`MovieService`、`SeatService` 的全部方法参数。

**改动模式**：
```java
// 改前
public List<ShowtimeDTO> listAll(String date)  // date 保持 String，不需要改

// 改后（参数级别）
public HallDTO getById(Long id) {
    Objects.requireNonNull(id, "影厅ID不能为空");
    return hallRepository.findById(id).map(Hall::toDTO).orElse(null);
}
```

**未改动的地方**：
- `@PathVariable Long id` — Controller 层已经是包装类（Spring MVC 自动处理）
- Entity 中的 `Long id` — JPA 要求使用包装类
- 基本类型的局部变量（循环计数器等）— 不涉及 null 安全

**改动的价值**：统一了 Service 层的方法签名契约——所有可能为 null 的 ID 参数都显式声明了非空约束。调用方明确知道"传 null 会得到 IllegalArgumentException"。

---

## 四、本次开发的数据流

```
用户操作链：
MovieDetail (🎫 购票)
    ↓ @click
ShowtimeDialog (弹窗①)
    ├── fetch GET /api/movies/{movieId}/showtimes
    └── 点击场次卡片「选座」
            ↓ selectShowtime()
SeatDialog (弹窗②)
    ├── fetch GET /api/showtimes/{showtimeId}/seats
    ├── SeatMap 渲染座位网格
    ├── 点击座位 → toggle 选中状态
    ├── 点击「确认选座」
    │       └── POST /api/seats/lock { showtimeId, seatIds }
    │           └── 成功 → 显示倒计时 10min
    │           └── 失败(冲突) → ElMessage 提示
    ├── 倒计时期间 → 点击「取消」
    │       └── POST /api/seats/release { showtimeId, seatIds }
    └── 倒计时归零 → 自动调 releaseSeats + 清空选中
```

## 五、经验教训

1. **后端改动后必须重启** — 没有 DevTools，文件保存 ≠ 代码生效。下次应该一开始就重启。
2. **数据库初始化完整性** — `HallService.create()` 遗漏了 Seat 表的初始化。建影厅时生成 seat 记录应该是 create 方法的职责，而不是依赖调用方手动处理。
3. **与用户确认设计再实现** — MovieDetail 的设计（场次列表 vs 独立按钮）应该在写代码前先与用户对齐预期，节省了一次重写。
4. **问题诊断路径** — 500 错误 → 先检查后端进程时间和文件修改时间的对应关系，而不是直接怀疑代码逻辑。

---

## 六、最终状态

| 组件 | 状态 | 说明 |
|------|------|------|
| 后端 SeatService | ✅ 已简化 | 删除懒清理，保留定时任务 |
| 后端 HallService | ✅ 已增强 | 新建影厅自动生成座位 |
| 后端 SecurityConfig | ✅ 已收紧 | 详情/场次需登录 |
| SeatMap.vue | ✅ 完成 | 三色状态 + 图例 |
| SeatDialog.vue | ✅ 新建 | 弹窗式选座 |
| MovieDetail.vue | ✅ 重写 | 大按钮 + 弹窗链 |
| 路由 | ✅ 清理 | 删除了独立页路由 |
| 数据库 | ✅ 已补充 | hall 5 插入 80 个座位 |

**模块 7 全部完成，可以进入模块 8（订单 + 支付）。**
