# movie-system — 后端文档

> Spring Boot 3 + JPA + SQLite。从旧版 `movie-system.md` 拆分出的后端部分，同步至模块 8 完成时的状态。

---

## 1. JDK 基础 — int vs Integer

| 特性 | `int` | `Integer` |
|------|-------|-----------|
| 类型 | 基本类型（原始值） | 包装类型（对象） |
| 默认值 | `0` | `null` |
| 能存 null？ | ❌ 不能 | ✅ 可以 |
| 可用方法？ | ❌ 不能 | ✅ 可以（如 `Integer.parseInt()`） |

```java
private double rating;       // 评分一定有值，用 double
private Integer votes;       // 票数可能为空（还没人评），用 Integer
```

**自动装箱/拆箱**：Java 在 `int` 和 `Integer` 之间自动转换：

```java
Integer a = 100;   // 自动装箱：int → Integer
int b = a;         // 自动拆箱：Integer → int
```

---

## 2. 方法引用 Movie::toDTO — Lambda 的简写

```java
// 方法引用写法（简洁）
moviePage.getContent().stream().map(Movie::toDTO).toList()

// 等价的 Lambda 写法（完整）
moviePage.getContent().stream().map(movie -> movie.toDTO()).toList()
```

**`Movie::toDTO` 的本质**：告诉 Java"对列表里的每个 Movie 对象，调用它的 `toDTO()` 方法，把结果收集成新列表"。

---

## 3. Entity 与 DTO 的分层设计

| 层次 | 类 | 职责 | 对应 |
|------|----|------|------|
| **Entity**（实体） | `Movie.java` / `Order.java` 等 | 映射数据库表，和表字段一一对应 | 数据库表 |
| **DTO**（传输对象） | `MovieDTO.java` / `OrderDTO.java` | 定义 API 返回格式，不暴露内部细节 | 接口 JSON |

```mermaid
flowchart LR
    DB[(数据库)] --> Entity
    Entity --> DTO
    DTO --> JSON[JSON 响应]
    JSON --> 前端
```

**为什么需要 DTO 而不能直接返回 Entity？**

1. **安全**：Entity 可能包含敏感字段，DTO 可以只挑需要的字段
2. **解耦**：数据库表结构变了只要改 Entity，DTO 可保持不变，前端不用改
3. **灵活性**：DTO 可以组合多个表的数据（如 OrderDTO 含 movieTitle + hallName + seats）

### Entity 统一实现 `toDTO()`

所有 Entity 类都包含 `toDTO()` 方法，将自身转换为对应的 Response DTO：

```java
public class Hall { public HallDTO toDTO() { ... } }
public class Movie { public MovieDTO toDTO() { ... } }
public class Order { public OrderDTO toDTO() { ... } }
```

### Request DTO 校验规则

| 字段类型 | 推荐写法 | 说明 |
|----------|---------|------|
| 必填数值 | `int` + `@Min(1)` | 消除 `@NonNull` 编译器警告 |
| 可选数值 | `Integer` | 允许 null |
| 必填字符串 | `@NotBlank` | 空格也算空 |
| 必填小数 | `@NotNull Double` | 基本类型 `double` 无 null 表示 |
| 可选字段 | 不加校验注解 | 前端可能不传 |

---

## 4. Spring Data JPA 方法名解析机制

Spring Data JPA 在启动时，扫描所有继承 `JpaRepository` 的接口，按方法名拆解关键字，自动生成 SQL。

```java
public interface MovieRepository extends JpaRepository<Movie, Long> {
    Page<Movie> findByTitleContaining(String keyword, Pageable pageable);
    Page<Movie> findByGenresContaining(String genre, Pageable pageable);
    List<Movie> findTop5ByOrderByRatingDesc();
}
```

```mermaid
flowchart LR
    A[方法名] --> B[Spring Data JPA 解析]
    B --> C[拆解关键字]
    C --> D[生成 JPQL]
    D --> E[执行 SQL]
```

**拆解示例**（`findByTitleContaining`）：

```
find    By    Title    Containing
 ↓       ↓      ↓         ↓
查询   条件    字段       匹配模式
      开始    title     LIKE %value%
```

### Containing → LIKE %value%

| 方法名关键词 | SQL 效果 | 示例 |
|-------------|----------|------|
| `Containing` | `LIKE %value%` | `findByTitleContaining("肖")` → `LIKE '%肖%'` |
| `StartingWith` | `LIKE value%` | `findByTitleStartingWith("肖")` → `LIKE '肖%'` |
| `EndingWith` | `LIKE %value` | `findByTitleEndingWith("克")` → `LIKE '%克'` |

### OrderBy 排序

| 方法名 | SQL 排序 |
|--------|---------|
| `OrderByRatingDesc` | `ORDER BY rating DESC` |
| `OrderByCreateTimeDesc` | `ORDER BY create_time DESC` |
| `OrderByShowTimeAsc` | `ORDER BY show_time ASC` |

---

## 5. Page\<T\> — 分页查询返回类型

```java
Page<Movie> moviePage = movieRepository.findAll(pageable);
// Page 里包含了：
// - getContent() → List<Movie> 当前页数据
// - getTotalElements() → long 总记录数
// - getTotalPages() → int 总页数
// - getNumber() → int 当前页码（从 0 开始）
```

**从 `Page<Movie>` 转成 `PageResult<MovieDTO>`**：

```java
List<MovieDTO> dtoList = moviePage.getContent()
        .stream().map(Movie::toDTO).toList();
return new PageResult<>(dtoList,
    moviePage.getTotalElements(), page, pageSize);
```

**分页参数转换**（Spring Data 从 0 开始，前端从 1 开始）：

```java
Pageable pageable = PageRequest.of(page - 1, pageSize);
```

---

## 6. 应用配置 — application.properties

```properties
# ─── 服务器 ─────────────
server.port=8080

# ─── SQLite 数据库 ──────
spring.datasource.url=jdbc:sqlite:movie-system.db?date_class=TEXT
spring.datasource.driver-class-name=org.sqlite.JDBC
spring.datasource.hikari.maximum-pool-size=1
spring.datasource.hikari.auto-commit=false

# ─── JPA / Hibernate ────
spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.format_sql=true

# ─── JWT ─────────────────
jwt.secret=12345678901234567890123456789012

# ─── 日志 ────────────────
logging.level.com.movie.system=debug
logging.file.name=logs/app.log
logging.logback.rollingpolicy.max-file-size=10MB
logging.logback.rollingpolicy.max-history=7

# ─── 初始化数据 ──────────
spring.sql.init.mode=always
spring.jpa.defer-datasource-initialization=true

# ─── 文件上传 ────────────
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

---

## 7. 初始化数据 — data.sql

```sql
-- 密码都是 123456 的 BCrypt 加密结果
INSERT OR IGNORE INTO user (username, password, nickname, role, create_time, update_time)
VALUES
  ('admin', '$2a$10$aHZVIl...', '管理员', 'ADMIN', datetime('now'), datetime('now')),
  ('user',  '$2a$10$aHZVIl...', '测试用户', 'USER',  datetime('now'), datetime('now'));
```

**预设账号**：

| 用户名 | 密码 | 角色 | 昵称 |
|--------|------|------|------|
| admin  | 123456 | ADMIN | 管理员 |
| user   | 123456 | USER  | 测试用户 |

---

## 8. 数据库表结构

### 用户 (user)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| username | VARCHAR(50) UNIQUE | 登录账号 |
| password | VARCHAR(255) | BCrypt 哈希 |
| nickname | VARCHAR(50) | 昵称 |
| role | VARCHAR(20) | `ADMIN` / `USER` |
| create_time / update_time | DATETIME | 自动填充 |

### 电影 (movie)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| title | VARCHAR(255) | 电影标题 |
| year | VARCHAR(10) | 年份 |
| directors | TEXT | JSON 数组 `["弗兰克·德拉邦特"]` |
| actors | TEXT | JSON 数组 |
| genres | VARCHAR(255) | `"剧情 / 犯罪"` |
| region / language | VARCHAR(100) | 地区 / 语言 |
| releaseDate | VARCHAR(20) | 上映日期 |
| runtime | VARCHAR(20) | 片长 |
| rating | DOUBLE | 评分 |
| votes | INTEGER | 评分人数 |
| summary | TEXT | 剧情简介 |
| posterUrl | VARCHAR(500) | `/posters/15.jpg` |
| status | VARCHAR(20) | `SHOWING` / `COMING_SOON` / `ENDED` |
| create_time / update_time | DATETIME | 自动填充 |

### 影厅 (hall)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| name | VARCHAR(50) | 影厅名称 |
| rows | INT | 行数 |
| cols | INT | 列数 |
| seat_map | TEXT | 座位图 JSON（预留） |
| status | VARCHAR(20) | `ENABLED` / `DISABLED` |
| create_time / update_time | DATETIME | |

### 座位 (seat)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| hall_id | BIGINT FK | 影厅 ID |
| row_label | VARCHAR(5) | 行标 `"A"` |
| col_label | VARCHAR(5) | 列标 `"1"` |
| type | VARCHAR(20) | `NORMAL` |
| status | VARCHAR(20) | `ENABLED` / `DISABLED` |

### 场次 (showtime)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| movie_id | BIGINT | 电影 ID |
| hall_id | BIGINT | 影厅 ID |
| show_date | VARCHAR(20) | `"2026-06-15"` |
| show_time | VARCHAR(10) | `"14:30"` |
| price | DOUBLE | 票价 |
| status | VARCHAR(20) | `SHOWING` / `ENDED` / `CANCELLED` |
| create_time / update_time | DATETIME | |

### 场次座位 (show_seat) — 状态机核心

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| showtime_id | BIGINT | 场次 ID |
| seat_id | BIGINT | 座位 ID |
| status | VARCHAR(20) | `AVAILABLE` / `LOCKED` / `SOLD` |
| locked_at | DATETIME | 锁定时间（定时清理用） |
| locked_by | BIGINT | 锁定用户 ID |

### 订单 (orders)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| order_no | VARCHAR(32) UNIQUE | 订单号 `MS202606191430001` |
| user_id | BIGINT | 用户 ID |
| showtime_id | BIGINT | 场次 ID |
| total_price | DOUBLE | 总价 |
| status | VARCHAR(20) | `PENDING`→`PAID`→`REFUNDING`→`CANCELLED`+`COMPLETED` |
| paid_at | DATETIME | 支付时间 |
| remark | VARCHAR(255) | 取消/退款原因 |
| create_time / update_time | DATETIME | |

### 订单项 (order_item)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| order_id | BIGINT | 订单 ID |
| show_seat_id | BIGINT UNIQUE | 场次座位 ID，唯一约束防止重复预订 |

### 评论 (review)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| user_id | BIGINT | 用户 ID |
| movie_id | BIGINT | 电影 ID |
| rating | INTEGER | 评分 0-10 |
| content | TEXT | 评论内容 |
| create_time / update_time | DATETIME | 自动填充 |

每人每电影一条评论（UPSERT 逻辑：存在则更新，不存在则新建）。

---

## 9. 统一 API 响应体 — Result.java

| 方法 | code | data |
|------|------|------|
| `success(data)` | 200 | 业务数据 |
| `error(code, msg)` | 自定义 | null |
| `badRequest(msg)` | 400 | null |
| `unauthorized(msg)` | 401 | null |
| `forbidden(msg)` | 403 | null |
| `notFound(msg)` | 404 | null |
| `serverError(msg)` | 500 | null |

### PageResult.java

```java
public class PageResult<T> {
    private List<T> list;     // 当前页数据
    private long total;        // 总记录数
    private int page;          // 当前页码
    private int pageSize;      // 每页条数
}
```

---

## 10. Spring 核心注解

| 注解 | 作用位置 | 核心功能 |
|------|---------|----------|
| `@Configuration` | 类 | 标记配置类，Spring 读取里面的 `@Bean` |
| `@Bean` | 方法 | 将方法返回的对象交给 Spring 管理 |
| `@Component` | 类 | 通用组件，注册为 Bean |
| `@Service` | 类 | 业务层专用 |
| `@RestController` | 类 | 控制层，返回值自动转 JSON |
| `@Autowired` | 字段/构造器 | 从 Spring 容器自动取对应 Bean |
| `@RequiredArgsConstructor` | 类 | Lombok，为所有 `final` 字段生成构造器 |
| `@SpringBootApplication` | 启动类 | 自动配置 + 包扫描 |
| `@Transactional` | 方法/类 | 声明式事务管理 |

### Bean 命名冲突解决

当 admin 包下的 Controller 与主包 Controller 重名时（如两个 `MovieController`），用 `@RestController("adminXxxController")` 显式命名：

```java
@RestController("adminMovieController")
@RequestMapping("/api/admin/movies")
public class MovieController { ... }

@RestController("adminOrderController")
@RequestMapping("/api/admin/orders")
public class OrderController { ... }
```

---

## 11. JWT 工具类 — JwtUtil.java

```java
// ── 生成 Token（24h 过期） ──
public String generateToken(User user) {
    return Jwts.builder()
        .subject(user.getId().toString())
        .claim("role", user.getRole())
        .claim("username", user.getUsername())
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + 24 * 60 * 60 * 1000))
        .signWith(getSigningKey())
        .compact();
}

// ── 验证 Token 是否有效 ──
public boolean validateToken(String token) {
    try {
        Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token);
        return true;
    } catch (JwtException | IllegalArgumentException e) {
        return false;
    }
}
```

### Token 结构（解码后）

```json
{
  "sub": "1",          "role": "ADMIN",
  "username": "admin", "iat": 1780591799,
  "exp": 1780678199    // 24h 后过期
}
```

---

## 12. JWT 认证过滤器 — JwtAuthFilter.java

```java
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        // 1. 从 cookie 读取 token
        //    /api/admin/* 路径 → 读 admin_token cookie
        //    其他路径 → 读 token cookie
        String token = extractTokenFromCookie(request);

        // 2. 验证 token
        if (token != null && jwtUtil.validateToken(token)) {
            Long userId = jwtUtil.getUserIdFromToken(token);
            String username = jwtUtil.getUsernameFromToken(token);
            String role = jwtUtil.getRoleFromToken(token);

            // 使用 UserPrincipal 作为主体，方便 Controller 通过 @AuthenticationPrincipal 获取
            UserPrincipal principal = new UserPrincipal(userId, username, role);

            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));

            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        // 3. 放行（没 token 时 Security 会自动拦截）
        filterChain.doFilter(request, response);
    }

    private String extractTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;

        String path = request.getRequestURI();
        String cookieName = path.startsWith("/api/admin/") ? "admin_token" : "token";

        for (Cookie c : cookies) {
            if (cookieName.equals(c.getName())) {
                String val = c.getValue();
                return val != null && !val.isEmpty() ? val : null;
            }
        }
        return null;
    }
}
```

```mermaid
flowchart TD
    A[收到请求] --> B{请求路径?}
    B -- /api/admin/* --> C[读 admin_token cookie]
    B -- 其他 --> D[读 token cookie]
    C --> E{token 存在且有效?}
    D --> E
    E -- 否 --> F[放行, Security 拦截器判断是否需要认证]
    E -- 是 --> G[解析 userId + username + role]
    G --> H[创建 UserPrincipal 作为 Authentication principal]
    H --> I[存入 SecurityContextHolder]
    I --> F
    F --> J{是否已认证?}
    J -- 是 --> K[正常访问接口]
    J -- 否 --> L[AuthenticationEntryPoint 返回 401 JSON]
```

---

## 13. Spring Security 配置 — SecurityConfig.java

```java
http
    .cors(cors -> cors.configurationSource(corsConfigurationSource()))
    .csrf(csrf -> csrf.disable())
    .sessionManagement(session ->
        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
        .requestMatchers("/api/auth/me", "/api/admin/auth/me").permitAll() // cookie 自行校验
        .requestMatchers(HttpMethod.GET, "/api/movies", "/api/movies/top").permitAll()
        .requestMatchers("/posters/**").permitAll()
        .requestMatchers("/api/admin/**").hasRole("ADMIN")
        .anyRequest().authenticated()
    )
    .exceptionHandling(ex ->
        ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))
    .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
```

**各配置项含义**：

| 配置 | 作用 |
|------|------|
| CORS 允许跨域 | 前端 dev 模式跨端口请求 |
| CSRF 禁用 | JWT 不被 CSRF 攻击影响 |
| 无状态会话 | 不创建 HttpSession |
| `/api/auth/login`, `/register` 公开 | 登录注册无需认证 |
| `/api/auth/me`, `/api/admin/auth/me` 公开 | 通过 cookie 自行校验身份 |
| `GET /api/movies`, `/top` 公开 | 首页浏览电影无需登录 |
| `/posters/**` 公开 | 海报图片无需登录 |
| `/api/admin/**` 需 ADMIN | 管理端角色控制 |
| 其余全部需认证 | 包括电影详情 |
| 401 JSON | 未认证时返回统一 JSON 而非 403 页面 |

> **评论 API 说明**：评论列表接口（`/api/movies/{movieId}/reviews`、`/api/movies/{movieId}/rating`）不在 `permitAll` 中，登录后才能查看，这是有意为之（评论列表非公开）。管理端评论接口 `/api/admin/reviews/**` 已被 `.requestMatchers("/api/admin/**").hasRole("ADMIN")` 覆盖。

---

## 14. AuthenticationEntryPoint

```java
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setContentType("application/json;charset=utf-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        Result<?> result = Result.unauthorized("未登录或token无效");
        response.getWriter().write(new ObjectMapper().writeValueAsString(result));
    }
}
```

---

## 15. 认证服务 — AuthService.java

```java
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${app.cookie-secure:false}")
    private boolean cookieSecure;

    private static final int COOKIE_MAX_AGE = 24 * 60 * 60; // 24h
    private static final String USER_COOKIE = "token";
    private static final String ADMIN_COOKIE = "admin_token";

    // ── 登录 ──
    public Result<LoginResponse> login(LoginRequest req, HttpServletResponse response) {
        Optional<User> userOpt = userRepository.findByUsername(req.getUsername());
        if (userOpt.isEmpty()) return Result.badRequest("用户名或密码错误");
        User user = userOpt.get();
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword()))
            return Result.badRequest("用户名或密码错误");

        String token = jwtUtil.generateToken(user);
        setAuthCookies(response, token, user.getRole());
        return Result.success(new LoginResponse(user));
    }

    // ── 注册 ──
    @Transactional
    public Result<LoginResponse> register(RegisterRequest req, HttpServletResponse response) {
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname() != null ? req.getNickname() : req.getUsername());
        user.setRole("USER");
        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            return Result.badRequest("用户名已存在");
        }
        String token = jwtUtil.generateToken(user);
        setAuthCookies(response, token, user.getRole());
        return Result.success(new LoginResponse(user));
    }

    // ── 当前用户 ──
    public Result<UserInfo> me(Authentication auth) {
        if (auth == null) return Result.unauthorized("未登录");
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.id()).orElse(null);
        if (user == null) return Result.unauthorized("用户不存在");
        return Result.success(new UserInfo(
                user.getId(), user.getUsername(), user.getNickname(), user.getRole()));
    }

    // ── 退出 ──
    public Result<Void> logout(HttpServletResponse response) {
        clearCookie(response, USER_COOKIE);
        clearCookie(response, ADMIN_COOKIE);
        return Result.success();
    }

    // ========== Cookie 工具 ==========

    private void setAuthCookies(HttpServletResponse response, String token, String role) {
        if ("ADMIN".equals(role)) {
            setCookie(response, ADMIN_COOKIE, token);     // 管理员仅设置 admin_token
        } else {
            setCookie(response, USER_COOKIE, token);      // 普通用户仅设置 token
        }
    }

    private void setCookie(HttpServletResponse response, String name, String value) {
        Cookie cookie = new Cookie(name, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(COOKIE_MAX_AGE);
        cookie.setAttribute("SameSite", "Strict");
        if (cookieSecure) cookie.setSecure(true);
        response.addCookie(cookie);
    }

    private void clearCookie(HttpServletResponse response, String name) {
        Cookie cookie = new Cookie(name, null);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setHttpOnly(true);
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
    }

    public record UserInfo(Long id, String username, String nickname, String role) {}
}
```

### 登录流程

```mermaid
sequenceDiagram
    participant 前端
    participant 后端
    participant 数据库
    前端->>后端: POST /api/auth/login (用户名+密码)
    后端->>后端: 参数校验 (@Valid)
    alt 校验失败
        后端-->>前端: 400
    else 校验通过
        后端->>数据库: findByUsername
        alt 用户不存在
            后端-->>前端: 400 用户名或密码错误
        else 用户存在
            数据库-->>后端: 用户信息（含 BCrypt 哈希）
            后端->>后端: matches(明文, 哈希)
            alt 密码正确
                后端-->>后端: generateToken
                后端-->>后端: setAuthCookies(USER→token / ADMIN→admin_token)
                后端-->>前端: 200 + user（不含 token，JS 不可读 cookie）
            else 密码错误
                后端-->>前端: 400 用户名或密码错误
            end
        end
    end
```

> **密码安全**：BCrypt 哈希，`matches()` 校验。注册时"检查再插入"存在 TOCTOU 竞态风险，由数据库 username 唯一约束 + `DataIntegrityViolationException` 兜底。
> **Cookie 策略**：`path=/`, `httpOnly=true`, `SameSite=Strict`，`secure` 由配置 `app.cookie-secure` 控制（生产环境启用）。

---

### UserPrincipal

```java
// security/UserPrincipal.java
public record UserPrincipal(Long id, String username, String role) {}
```

**用途**：认证主体，由 JwtAuthFilter 设置到 SecurityContext，替代直接传 username 字符串。

**为什么需要 UserPrincipal？**

| 旧方式（String） | 新方式（UserPrincipal） |
|---|---|
| `auth.getPrincipal()` 返回 `String`（只有 username） | `auth.getPrincipal()` 返回 `UserPrincipal`（含 id + username + role） |
| Controller 需额外查库才能获取 userId | Controller 可直接从 principal 获取 userId、role |
| 类型不安全（`(String) auth.getPrincipal()`） | 类型安全（`(UserPrincipal) auth.getPrincipal()`） |

Controller 中通过 `@AuthenticationPrincipal UserPrincipal principal` 注入使用，无需再查数据库。

---

### AdminAuthController

```java
// controller/admin/AdminAuthController.java
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {
    private final AuthService authService;

    @GetMapping("/me")
    public Result<AuthService.UserInfo> me(Authentication auth) {
        return authService.me(auth);
    }
}
```

**说明**：管理端 session 恢复，与 `AuthController.me()` 共享 `AuthService.me()` 逻辑。
JwtAuthFilter 会根据 `/api/admin/*` 路径前缀自动读取 `admin_token` cookie。

| 端点 | Cookie 来源 | 用途 |
|------|-------------|------|
| `GET /api/auth/me` | `token` cookie | 用户端刷新登录状态 |
| `GET /api/admin/auth/me` | `admin_token` cookie | 管理端校验管理员身份 |

---

## 16. 全局异常处理器 — GlobalExceptionHandler.java

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 参数校验失败（@Valid）
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
            .map(field -> field.getDefaultMessage())
            .reduce((a, b) -> a + "; " + b)
            .orElse("参数校验失败");
        return Result.badRequest(message);
    }

    // 业务参数错误（锁座/下单失败等）
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException e) {
        return Result.badRequest(e.getMessage());
    }

    // 兜底
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("服务器内部异常", e);
        return Result.serverError("服务器内部错误");
    }
}
```

---

## 17. 电影模块 — Movie

### MovieRepository

```java
public interface MovieRepository extends JpaRepository<Movie, Long> {
    Page<Movie> findByTitleContaining(String keyword, Pageable pageable);
    Page<Movie> findByGenresContaining(String genre, Pageable pageable);
    List<Movie> findTop5ByOrderByRatingDesc();        // Banner 轮播
    List<Movie> findAllByOrderByCreateTimeDesc();      // 管理端列表
}
```

### MovieService

```java
@Service
public class MovieService {

    // ── 用户端 ──
    public PageResult<MovieDTO> listMovies(int page, int pageSize, String genre, String keyword) { ... }
    public MovieDTO getById(Long id)                   // 带 Objects.requireNonNull
    public List<MovieDTO> getTopRatedMovies()          // Top5

    // ── 管理端 CRUD ──
    public List<MovieDTO> listAll()                    // 全部，按创建时间降序
    @Transactional public MovieDTO create(MovieRequest request)
    public MovieDTO update(Long id, MovieRequest request)
    public boolean delete(Long id)
}
```

### MovieController（用户端）

| 方法 | 路径 | 说明 | 公开？ |
|------|------|------|--------|
| GET | `/api/movies` | 分页列表+搜索+筛选 | ✅ |
| GET | `/api/movies/top` | Top5 | ✅ |
| GET | `/api/movies/{movieId}/showtimes` | 电影场次 | 需登录 |
| GET | `/api/movies/{id}` | 详情 | 需登录 |

### MovieController（管理端）`@RestController("adminMovieController")`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/movies` | 全部电影列表 |
| GET | `/api/admin/movies/{id}` | 单个电影 |
| POST | `/api/admin/movies` | 新增 |
| PUT | `/api/admin/movies/{id}` | 编辑 |
| DELETE | `/api/admin/movies/{id}` | 删除 |

### MovieRequest DTO

```java
public class MovieRequest {
    @NotBlank private String title;
    private String year, directors, actors, genres;
    private String region, language, releaseDate, runtime, aka;
    private Double rating;
    private Integer votes;
    private String summary, posterUrl, status;
}
```

---

## 18. 海报上传

### WebConfig — 静态资源映射

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/posters/**")
                .addResourceLocations("file:./posters/");
    }
}
```

所有海报统一存储在 `file:./posters/`（对应 `backend/posters/`），含爬虫导入的原有文件和管理员上传的新文件。

### PosterController

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/admin/posters/upload` | 上传海报，UUID 重命名，返回 `/posters/uuid.ext` |

```java
@PostMapping("/upload")
public Result<String> uploadPoster(@RequestParam("file") MultipartFile file) {
    String filename = UUID.randomUUID().toString() + ext;
    file.transferTo(Paths.get("./posters/").resolve(filename));
    return Result.success("/posters/" + filename);
}
```

---

## 19. 爬虫导入集成 — import_movies.py

### 数据流

```mermaid
flowchart LR
    A[爬虫 scraper/] --> B[output/data/movies.json]
    A --> C[output/posters/{douban_id}.jpg]
    B --> D["import_movies.py (手动执行)"]
    C --> D
    D --> E[(movie-system.db)]  -- poster_url:/posters/{uuid}.jpg --  
    D --> F[backend/posters/{uuid}.jpg]
    F --> G[WebConfig 映射 /posters/** → file:./posters/]
    G --> H[前端通过 /posters/{uuid}.jpg 访问]
```

### 关键逻辑

| 步骤 | 说明 |
|------|------|
| 1. 读取 JSON | `scraper/output/data/movies.json`，含 `douban_id` / `poster_url`（豆瓣原图） |
| 2. 复制海报 | 从 `scraper/output/posters/{douban_id}.jpg` → `backend/posters/{uuid}.jpg` |
| 3. 替换 URL | `poster_url` 改为本地路径 `/posters/{uuid}.jpg`（UUID 命名） |
| 4. 写入 DB | 去重（title+year），插入 movie 表 |

### 执行

```bash
# 项目根目录，确保后端已启动过（DB 已创建）
python scraper/import_movies.py
```

### 海报目录一览

| 目录 | 用途 | 关系 |
|------|------|------|
| `scraper/output/posters/` | 爬虫下载的原始海报 | 数据源 |
| `backend/posters/` | 统一服务目录（WebConfig 映射） | 写入目标 |
| `file:./posters/` | Spring 静态资源配置路径 | 运行时响应 |

> 注意：爬虫 JSON 中的 `poster_url` 是豆瓣 CDN 源地址（如 `https://img2.doubanio.com/...`），导入时自动替换为本地 UUID 路径。无论爬虫导入还是后台上传，所有海报统一 UUID 命名，互不冲突。

---

## 20. 影厅管理 — Hall

### 五层结构

| 层次 | 类 |
|------|----|
| Entity | `Hall.java` |
| Request DTO | `HallRequest.java` |
| Response DTO | `HallDTO.java` |
| Repository | `HallRepository.java` |
| Service | `HallService.java` |
| Controller | `HallController.java` |

### 关键设计：建影厅时自动生成座位

```java
// HallService.create() 末尾
List<Seat> seats = new ArrayList<>();
for (int r = 0; r < hall.getRows(); r++) {
    String rowLabel = String.valueOf((char) ('A' + r));
    for (int c = 1; c <= hall.getCols(); c++) {
        Seat seat = new Seat();
        seat.setHallId(hall.getId());
        seat.setRowLabel(rowLabel);
        seat.setColLabel(String.valueOf(c));
        seat.setType("NORMAL");
        seat.setStatus("ENABLED");
        seats.add(seat);
    }
}
seatRepository.saveAll(seats);
```

### Controller — 5 个标准端点

| 方法 | 路径 |
|------|------|
| GET | `/api/admin/halls` |
| GET | `/api/admin/halls/{id}` |
| POST | `/api/admin/halls` |
| PUT | `/api/admin/halls/{id}` |
| DELETE | `/api/admin/halls/{id}` |

---

## 21. 排片管理 — Showtime

### 关联查询策略：不设 JPA 外键

| 方案 | 优点 | 缺点 |
|------|------|------|
| JPA 外键 `@ManyToOne` | 代码少 | 每次 JOIN 无法控制，耦合高，SQLite 不友好 |
| **手动 ID + Service 关联** ✅ | 按需查询，实体独立 | 代码多几行 |

```java
private ShowtimeDTO attachNames(Showtime showtime) {
    ShowtimeDTO dto = showtime.toDTO();
    movieRepository.findById(showtime.getMovieId())
            .ifPresent(movie -> dto.setMovieTitle(movie.getTitle()));
    hallRepository.findById(showtime.getHallId())
            .ifPresent(hall -> dto.setHallName(hall.getName()));
    return dto;
}
```

### ShowtimeDTO（冗余字段）

```java
public class ShowtimeDTO {
    private Long id, movieId, hallId;
    private String showDate, showTime;
    private Double price, status, createTime;
    // 关联填充：
    private String movieTitle;   // attachNames 填充
    private String hallName;     // attachNames 填充
}
```

---

## 22. 可视化选座 — 座位状态机

```mermaid
flowchart LR
    A[AVAILABLE] -->|batchLockAvailable| B[LOCKED]
    B -->|batchMarkSold| C[SOLD]
    B -->|batchReleaseExpired/定时30s| A
    C -->|batchReleaseSold/管理员退款| A
```

**为什么淘汰 `@Version` 乐观锁？**

原始方案：`读 version → 判断 → UPDATE WHERE version=旧值` — read-then-write 有 TOCTOU 漏洞。

替换方案：`UPDATE ... WHERE status='AVAILABLE'` — 一次 SQL 完成判断+写入，数据库行级锁保证原子性。

### ShowSeatRepository — 6 个原子操作

| 方法 | 变更 | 说明 |
|------|------|------|
| `batchLockAvailable` | AVAILABLE → LOCKED | 锁定座位（原子） |
| `batchMarkSold` | LOCKED → SOLD | 确认支付 |
| `batchReleaseSold` | SOLD → AVAILABLE | 管理员退款释放 |
| `batchReleaseExpired` | LOCKED → AVAILABLE | 超时释放 |
| `releaseLocked` | LOCKED → AVAILABLE | 释放单个锁定 |
| `findExpiredShowSeatIds` | 查询 | 查找超时锁定 |

### SeatService

```java
@Transactional
public LocalDateTime lockSeats(Long showtimeId, List<Long> seatIds, Long userId) {
    List<ShowSeat> showSeats = showSeatRepository
        .findByShowtimeIdAndSeatIdIn(showtimeId, seatIds);
    for (ShowSeat showSeat : showSeats) {
        if (!"AVAILABLE".equals(showSeat.getStatus())) {
            throw new IllegalArgumentException("座位 " + labelOf(showSeat.getSeatId()) + " 不可选");
        }
        showSeat.setStatus("LOCKED");
        showSeat.setLockedAt(LocalDateTime.now());
        showSeat.setLockedBy(userId);
    }
    showSeatRepository.saveAll(showSeats);
    return LocalDateTime.now().plusMinutes(LOCK_DURATION_MINUTES);
}
```

---

## 23. 订单模块

### 22.1 双状态机耦合

```mermaid
flowchart TD
    subgraph 座位状态机 ShowSeat
        S1[AVAILABLE] -->|batchLockAvailable| S2[LOCKED]
        S2 -->|batchMarkSold| S3[SOLD]
        S2 -->|batchReleaseExpired| S1
        S3 -->|batchReleaseSold| S1
    end
    subgraph 订单状态机 Order
        O1[PENDING] -->|markPaid| O2[PAID]
        O1 -->|cancelPending| O4[CANCELLED]
        O2 -->|markRefunding| O3[REFUNDING]
        O3 -->|cancelPaid| O4
        O3 -->|rejectRefund| O2
        O2 -->|markCompleted| O5[COMPLETED]
    end
    S2 --- O1
    S3 --- O2
    S3 --- O3
```

**状态合法性矩阵**：

| 座位\订单 | PENDING | PAID | REFUNDING | CANCELLED | COMPLETED |
|-----------|---------|------|-----------|-----------|-----------|
| AVAILABLE | ❌ | ❌ | ❌ | ✅ | ❌ |
| LOCKED | ✅ | ❌ | ❌ | ❌ | ❌ |
| SOLD | ❌ | ✅ | ✅ | ❌ | ❌ |

### 22.2 用户操作链

```mermaid
flowchart TD
    subgraph 选座下单
        A[选座确认] --> B[createOrder @Transactional]
        B --> C[batchLockAvailable + INSERT Order + INSERT OrderItem]
        C --> D[PENDING + LOCKED]
    end
    subgraph 支付
        D --> E[POST pay]
        E --> F[Phase1: 校验 PENDING+未过期]
        F --> G[Phase2: mockPay sleep(2s)]
        G --> H[Phase3: confirmPayment @Transactional]
        H --> I{batchMarkSold 全成功?}
        I -- 是 --> J[markPaid → PAID + SOLD]
        I -- 否 --> K[补偿: batchReleaseSold + cancelPending]
    end
    subgraph 退款
        J --> L[用户 requestRefund]
        L --> M[markRefunding: PAID→REFUNDING, SOLD 保持]
        M --> N{管理员审批}
        N -- 同意 --> O[batchReleaseSold + cancelPaid → CANCELLED]
        N -- 拒绝 --> P[rejectRefund → PAID]
    end
    subgraph 完成
        J --> Q[定时 task markCompleted]
        Q --> R[PAID→COMPLETED]
    end
```

### 22.3 OrderRepository — 8 个原子 UPDATE

| 方法 | 变更 | 说明 |
|------|------|------|
| `markPaid` | PENDING → PAID | 支付确认 |
| `cancelPending` | PENDING → CANCELLED | 用户取消/超时取消 |
| `cancelPaid` | PAID/REFUNDING → CANCELLED | 管理员退款 |
| `markRefunding` | PAID → REFUNDING | 用户申请退款 |
| `rejectRefund` | REFUNDING → PAID | 管理员拒绝 |
| `cancelByShowSeatIds` | PENDING → CANCELLED | 批量取消（定时任务） |
| `markCompleted` | PAID → COMPLETED | 场次结束自动完成（含 runtime 计算） |
| `findPendingBefore` | 查询 | 超时 PENDING 订单 |

> **每个原子操作都是幂等的**：`WHERE status='PENDING'` 不满足 → `updated` 返回 0 → 业务层抛异常回滚。

### 22.4 OrderService 核心方法

#### createOrder — 原子创建

```java
@Transactional
public OrderDTO createOrder(Long userId, Long showtimeId, List<Long> seatIds) {
    // 1. 原子锁定座位
    int locked = showSeatRepository.batchLockAvailable(showtimeId, seatIds, now, userId);
    if (locked != seatIds.size())
        throw new IllegalArgumentException("部分座位已被锁定，请刷新重试");
    // 2. 保存订单 + 订单项
    order.setStatus("PENDING");
    orderRepository.save(order);
    orderItemRepository.saveAll(items);
    return toDTO(order);
}
```

#### payOrder — 三段式 TCC

```mermaid
flowchart TD
    Phase1[Phase1: 校验 PENDING+未过期] --> Phase2
    Phase2[Phase2: mockPay sleep 2s] --> Phase3
    Phase3[Phase3: confirmPayment @Transactional] --> Decision
    Decision{batchMarkSold 全成功?}
    Decision -- 是 --> Success[markPaid → PAID]
    Decision -- 否 --> Fail[cancelPending → CANCELLED, 自动退款]
```

**为什么 sleep 放在事务外？** HikariCP pool=1，如果包在事务内，整个系统 2 秒内无法处理其他请求。

#### completeExpiredOrders — COMPLETED 状态

```java
@Transactional
public int completeExpiredOrders() {
    List<Order> paidOrders = orderRepository.findByStatus("PAID");
    LocalDateTime now = LocalDateTime.now();
    int completed = 0;
    for (Order order : paidOrders) {
        Long showtimeId = order.getShowtimeId();
        if (showtimeId == null) continue;
        Showtime showtime = showtimeRepository.findById(showtimeId).orElse(null);
        if (showtime == null) continue;

        LocalDateTime showStart = LocalDateTime.parse(
            showtime.getShowDate() + "T" + showtime.getShowTime());

        Long movieId = showtime.getMovieId();
        if (movieId == null) continue;
        int runtimeMinutes = movieRepository.findById(movieId)
            .map(Movie::getRuntime)
            .map(r -> { java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+").matcher(r); return m.find() ? Integer.parseInt(m.group()) : 0; })
            .orElse(0);

        LocalDateTime showEnd = showStart.plusMinutes(runtimeMinutes + 10);
        if (showEnd.isBefore(now)) {
            int updated = orderRepository.markCompleted(order.getId(), now);
            if (updated > 0) completed++;
        }
    }
    return completed;
}
```

### 22.5 OrderDTO

```java
public class OrderDTO {
    private Long id, userId, showtimeId;
    private String orderNo;
    private Double totalPrice;
    private String status;                // PENDING/PAID/REFUNDING/CANCELLED/COMPLETED
    private LocalDateTime paidAt;
    private String remark;
    private LocalDateTime createTime;
    // 展示字段（Service 层填充）
    private String movieTitle, hallName, showDate, showTime;
    private Long movieId;                 // 新增，供评论功能使用
    private List<String> seats;          // ["A3", "A4"]
    private int remainingSeconds;        // PENDING 剩余支付秒数
}
```

**`remainingSeconds`**：服务端基于 `createTime + 10min` 实时计算，排除时钟偏差。前端倒计时仅 UI 提示，后端 `payOrder` 做最终判断。

### 22.6 并发场景

| 场景 | 防御 |
|------|------|
| 两人同时选同一座位 | `batchLockAvailable` 原子 UPDATE + WHERE status，return 值检查 |
| 支付确认时订单已被取消 | `confirmPayment` 独立事务重新查状态，失败则补偿释放 |
| 定时清理 vs 并发支付 | `cancelByShowSeatIds` 有 `WHERE status='PENDING'`，已 PAID 不受影响 |
| `@Transactional` 自调用 | `@Lazy @Autowired self` 代理调用让事务生效 |

### 22.7 管理端 OrderController

`@RestController("adminOrderController")`，与用户端 `OrderController` 通过 bean name 区分。

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/orders` | 所有订单 |
| POST | `/api/admin/orders/{id}/refund` | 同意退款 |
| POST | `/api/admin/orders/{id}/reject-refund` | 拒绝退款 |

### 22.8 支付结果封装

```java
public record PayResult(String status, String message) {
    public static PayResult success()
    public static PayResult failure(String msg)
    public static PayResult refundInitiated(String msg)
    public boolean isSuccess()  // status == "SUCCESS"
}
```

---

## 23. 评论模块 — Review

### 23.1 Review Entity

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 自增主键 |
| userId | Long | 用户 ID |
| movieId | Long | 电影 ID |
| rating | Integer | 评分 0-10（前端 5 星 half-star → ×2） |
| content | String | 评论内容（500 字） |
| createTime / updateTime | LocalDateTime | 自动填充 |

### 23.2 ReviewRepository

| 方法 | 说明 |
|------|------|
| `findByUserIdAndMovieId` | 查用户对某电影的评论（UPSERT 用） |
| `findByMovieIdOrderByCreateTimeDesc` | 电影详情页评论列表 |
| `findByUserIdOrderByCreateTimeDesc` | 用户的评论列表 |
| `findAvgRatingByMovieId` | 电影平均评分聚合 |
| `findByMovieTitleContaining` | 管理端按电影标题模糊搜索（子查询） |

### 23.3 ReviewService

**核心方法**：

| 方法 | 说明 |
|------|------|
| `getMovieReviews(movieId, page, pageSize, sort)` | 电影详情页评论列表（分页+排序：评分升降序/时间） |
| `getMovieRating(movieId)` | 平均评分+评分人数 |
| `createReview(userId, request)` | UPSERT：校验 COMPLETED 订单 → 存在则更新/不存在则新建 |
| `deleteReview(userId, reviewId)` | 用户删除自己的评论 |
| `getMyReviews(userId)` | 我的评论列表（填充 movieTitle） |
| `adminListReviews(page, pageSize, movieTitle, sort)` | 管理端全站评论列表 |
| `adminDeleteReview(reviewId)` | 管理端删除任意评论 |

**UPSERT 逻辑**：先查 `findByUserIdAndMovieId`，有则更新 rating/content/updateTime，无则新建。

**COMPLETED 校验**：通过 `orderRepository.findByUserIdAndStatus(userId, "COMPLETED")` 获取用户已完成订单 → 取关联场次的 movieId 列表 → 校验目标 movieId 在其中。

### 23.4 ReviewController（用户端）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/movies/{movieId}/reviews` | 电影评论列表（分页+排序） |
| GET | `/api/movies/{movieId}/rating` | 电影平均评分 |
| POST | `/api/reviews` | 创建/修改评论（UPSERT） |
| DELETE | `/api/reviews/{id}` | 删除评论 |
| GET | `/api/reviews/my` | 我的评论列表 |

### 23.5 AdminReviewController

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/reviews` | 全站评论列表（参数：movieTitle 模糊搜索，sort 排序） |
| DELETE | `/api/admin/reviews/{id}` | 删除任意评论 |

### 23.6 评分规则

- 后端存 0-10 整数
- 前端 el-rate 显示为 5 星（`:max="5"`），支持半星（`allow-half`）
- 分值转换：`displayRating = dbRating / 2`，提交时 `dbRating = displayRating * 2`
- RatingDTO 格式：`{ avgRating: double, totalRatings: long }`

### 23.7 ReviewDTO

```java
public class ReviewDTO {
    private Long id, userId, movieId;
    private Integer rating;
    private String content;
    private LocalDateTime createTime, updateTime;
    private String nickname;      // Service 层填充
    private String movieTitle;    // Service 层填充
}
```

---

## 24. 定时清理任务

```java
@Component
@Slf4j
public class SeatLockCleanupTask {

    @Scheduled(fixedRate = 30000)   // 每 30 秒
    public void cleanup() {
        // 1. 释放超时 LOCKED 座位
        seatService.releaseExpiredLocks();
        // 2. 取消超时 PENDING 订单 + 删除 order_item
        orderService.cancelExpiredOrders();
        // 3. 标记场次已结束的 PAID 订单为 COMPLETED（含 runtime 计算）
        orderService.completeExpiredOrders();
    }
}
```

---

## 25. 通用设计原则与规范

### 方法命名规范

| 方法 | 命名 | 不使用 |
|------|------|--------|
| 查单条 | `getById(long id)` | ~~getXxxById~~ |
| 查全部 | `listAll()` | ~~getXxxList~~ |
| 创建 | `create(XxxRequest req)` | ~~addXxx~~ |
| 修改 | `update(long id, XxxRequest req)` | ~~editXxx~~ |
| 删除 | `delete(long id)` | ~~removeXxx~~ |

**方法名不加实体名前缀**：`hallService.getById()` 而不是 `hallService.getHallById()`。

### NOT NULL 守卫

所有 public 方法参数、`findAllById`/`findById`/`saveAll` 参数统一 `Objects.requireNonNull`：

```java
public MovieDTO getById(Long id) {
    Objects.requireNonNull(id, "电影ID不能为空");
    return movieRepository.findById(id).map(Movie::toDTO).orElse(null);
}
```

### isEmpty() vs isBlank()

```java
"".isEmpty()      → true
"  ".isEmpty()    → false  ← 空格不算空
"".isBlank()      → true
"  ".isBlank()    → true   ← 空格也算空
```

Service 层筛选用 `isBlank()` 防止三个空格触发无效查询。

### null 安全类型选择

| 场景 | 推荐 | 原因 |
|------|------|------|
| Request DTO 必填数值 | `int` + `@Min(1)` | 消除 `@NonNull` 编译警告 |
| Request DTO 可选数值 | `Integer` | 允许 null |
| Entity ID 字段 | `Long`（包装类） | JPA 需要 null 表示未持久化 |

---

## 26. 完整后端结构

```
backend/
└── src/main/java/com/movie/system/
    ├── common/
    │   ├── PageResult.java
    │   └── Result.java
    ├── config/
    │   ├── SecurityConfig.java
    │   └── WebConfig.java                # 海报静态资源映射
    ├── controller/
    │   ├── admin/
    │   │   ├── AdminReviewController.java # 新增
    │   │   ├── HallController.java
    │   │   ├── MovieController.java      # bean: adminMovieController
    │   │   ├── OrderController.java      # bean: adminOrderController
    │   │   ├── AdminUserController.java  # 新增（用户管理）
    │   │   ├── PosterController.java
    │   │   └── ShowtimeController.java
    │   ├── AuthController.java
    │   ├── MovieController.java
    │   ├── OrderController.java          # 用户端 6 个端点
    │   ├── ReviewController.java         # 新增
    │   ├── SeatController.java
    │   └── UserController.java           # 新增（修改昵称+密码）
    ├── dto/
    │   ├── request/
    │   │   ├── ChangePasswordRequest.java # 新增（修改密码）
    │   │   ├── CreateReviewRequest.java  # 新增
    │   │   ├── HallRequest.java
    │   │   ├── LoginRequest.java
    │   │   ├── MovieRequest.java         # 新增电影 DTO
    │   │   ├── RegisterRequest.java
    │   │   ├── ShowtimeRequest.java
    │   │   └── UpdateProfileRequest.java # 新增（修改昵称）
    │   └── response/
    │       ├── HallDTO.java
    │       ├── LoginResponse.java
    │       ├── MovieDTO.java
    │       ├── MovieRatingDTO.java       # 新增
    │       ├── OrderDTO.java             # 含 remainingSeconds, seats, movieId
    │       ├── ReviewDTO.java            # 新增
    │       ├── SeatDTO.java
    │       ├── ShowtimeDTO.java
    │       └── UserDTO.java              # 新增（含订单数）
    ├── entity/
    │   ├── Hall.java
    │   ├── Movie.java
    │   ├── Order.java                    # 5 状态
    │   ├── OrderItem.java                # UNIQUE show_seat_id
    │   ├── Review.java                   # 新增
    │   ├── Seat.java
    │   ├── ShowSeat.java                 # 3 状态机
    │   ├── Showtime.java
    │   └── User.java
    ├── exception/
    │   ├── GlobalExceptionHandler.java
    │   └── JwtAuthenticationEntryPoint.java
    ├── repository/
    │   ├── HallRepository.java
    │   ├── MovieRepository.java          # 新增 findAllByOrderByCreateTimeDesc
    │   ├── OrderItemRepository.java
    │   ├── OrderRepository.java          # 8 个原子操作 + markCompleted（含 runtime）
    │   ├── ReviewRepository.java         # 新增
    │   ├── SeatRepository.java
    │   ├── ShowSeatRepository.java       # 6 个原子操作
    │   ├── ShowtimeRepository.java
    │   └── UserRepository.java           # +2: 模糊搜索分页 + 按创建时间降序
    ├── security/
    │   ├── JwtAuthFilter.java
    │   └── JwtUtil.java
    ├── service/
    │   ├── AuthService.java
    │   ├── HallService.java
    │   ├── MovieService.java             # 含 CRUD
    │   ├── OrderService.java             # 三段式 TCC + COMPLETED（含 runtime）
    │   ├── PaymentService.java           # 仅剩 mockPay()
    │   ├── ReviewService.java            # 新增
    │   ├── SeatService.java
    │   ├── ShowtimeService.java
    │   └── UserService.java              # 新增（用户列表+重置密码+修改资料）
    └── task/
        └── SeatLockCleanupTask.java      # 30s 定时，3 步清理
```

---

## 27. 用户管理模块

> 拆分为两个角色视角：管理端可以搜索用户、重置密码；用户端自己可以修改昵称和密码。

### 27.1 UserDTO — 用户列表响应

```java
public class UserDTO {
    private Long id, username, nickname, role, createTime;
    private long orderCount;   // COMPLETED 订单数
}
```

**为什么 DTO 中包含 orderCount？** 管理端用户列表需要直观展示用户的活跃度（已完成多少单）。在 Service 层通过 `orderRepository.countByUserIdAndStatus()` 实时聚合，不用额外 JOIN。

### 27.2 UserRepository — 新增查询

| 方法 | 说明 |
|------|------|
| `findAllByOrderByCreateTimeDesc(Pageable)` | 全量用户列表，按注册时间降序（最新在前） |
| `findByUsernameContainingOrNicknameContaining(String, String, Pageable)` | 模糊搜索，同时匹配用户名和昵称 |

Spring Data JPA 方法名拆解示例：

```
find    By    Username    Containing    Or    Nickname    Containing
  ↓      ↓         ↓           ↓          ↓        ↓           ↓
 查询   条件     用户名字段     LIKE %x%    或      昵称字段      LIKE %x%
```

### 27.3 UserService — 核心方法

| 方法 | 管理端/用户端 | 说明 |
|------|-------------|------|
| `listUsers(page, pageSize, keyword)` | 管理端 | 分页列表，有 keyword 走模糊搜索，否则全量按时间降序。逐个填充 orderCount |
| `resetPassword(userId)` | 管理端 | 将指定用户的密码重置为 `123456`（BCrypt 加密） |
| `updateProfile(userId, req)` | 用户端 | 更新 nickname |
| `changePassword(userId, req)` | 用户端 | 校验旧密码 + 新密码一致性 → 更新为新密码 |

#### 重置密码流程

```mermaid
sequenceDiagram
    participant 管理员
    participant 前端 as UserManage.vue
    participant API
    participant UserService
    participant UserRepository

    管理员->>前端: 点击「重置密码」
    前端->>前端: ElMessageBox.confirm 确认
    管理员->>前端: 确认
    前端->>API: PUT /api/admin/users/{id}/reset-password
    API->>UserService: resetPassword(id)
    UserService->>UserRepository: findById(id)
    UserService->>UserService: user.setPassword(encoder.encode("123456"))
    UserService->>UserRepository: save(user)
    API-->>前端: 200
    前端-->>管理员: ElMessage.success "密码已重置为 123456"
```

#### 修改密码流程（含校验链）

```mermaid
sequenceDiagram
    participant 用户
    participant 前端 as Profile.vue
    participant API
    participant UserService
    participant UserRepository
    participant PasswordEncoder

    用户->>前端: 打开修改密码弹窗 → 填写旧/新/确认
    前端->>前端: 前端校验：非空 + 长度 ≥ 6 + 两次一致
    用户->>前端: 提交
    前端->>API: PUT /api/user/password
    API->>UserService: changePassword(userId, req)
    UserService->>UserRepository: findById(userId)
    UserService->>PasswordEncoder: matches(oldPassword, 数据库哈希)
    alt 旧密码错误
        UserService-->>API: 抛 IllegalArgumentException("旧密码错误")
        API-->>前端: 400
        前端-->>用户: ElMessage.error
    else 旧密码正确
        UserService->>UserService: user.setPassword(encoder.encode(newPassword))
        UserService->>UserRepository: save(user)
        API-->>前端: 200
        前端->>前端: authStore.logout() + router.push("/login")
        前端-->>用户: "密码已修改，请重新登录"
    end
```

### 27.4 管理端 — AdminUserController

`@RestController("adminUserController")`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/users?page=1&pageSize=20&keyword=xxx` | 用户列表分页+搜索 |
| PUT | `/api/admin/users/{id}/reset-password` | 重置密码为 `123456` |

```java
@RestController("adminUserController")
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public Result<PageResult<UserDTO>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword) {
        return Result.success(userService.listUsers(page, pageSize, keyword));
    }

    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.success();
    }
}
```

### 27.5 用户端 — UserController

| 方法 | 路径 | 说明 |
|------|------|------|
| PUT | `/api/user/profile` | 修改昵称（`@Valid UpdateProfileRequest`） |
| PUT | `/api/user/password` | 修改密码（`@Valid ChangePasswordRequest`） |

```java
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody UpdateProfileRequest req,
                                      @AuthenticationPrincipal UserPrincipal user) {
        userService.updateProfile(user.id(), req);
        return Result.success();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                       @AuthenticationPrincipal UserPrincipal user) {
        userService.changePassword(user.id(), req);
        return Result.success();
    }
}
```

### 27.6 Request DTO — 校验规则

**UpdateProfileRequest**：

```java
public class UpdateProfileRequest {
    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称最长50个字符")
    public String nickname;
}
```

**ChangePasswordRequest**：

```java
public class ChangePasswordRequest {
    @NotBlank(message = "旧密码不能为空")
    public String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 50, message = "密码长度需在6-50之间")
    public String newPassword;

    @NotBlank(message = "确认密码不能为空")
    public String confirmPassword;
}
```

### 27.7 安全覆盖

| 端点 | 安全配置 | 说明 |
|------|---------|------|
| `GET/PUT /api/admin/users/**` | `.requestMatchers("/api/admin/**").hasRole("ADMIN")` | 仅管理员可访问 |
| `PUT /api/user/profile` | `.anyRequest().authenticated()` | 登录用户均可（不区分角色） |
| `PUT /api/user/password` | `.anyRequest().authenticated()` | 登录用户均可 |

两个 Controller 都通过 `@AuthenticationPrincipal UserPrincipal` 获取当前用户身份，无需额外查库。

### 27.8 设计要点

| 要点 | 说明 |
|------|------|
| **username 不可变** | 登录标识，一旦创建不可修改 |
| **nickname 可变** | 显示名称，用户可自行修改 |
| **重置密码为固定值** | 123456 是系统默认密码，重置后建议用户立即修改 |
| **修改密码前自动退出** | 前端在成功后调用 `authStore.logout()` + `router.push("/login")`，确保用户使用新密码重新登录 |
| **前端校验 + 后端校验** | ChangePasswordRequest 后端用 `@Valid` + service 层再次校验一致性，防止绕过前端直接调 API |

---

## 28. 常见问题

| 问题 | 排查 |
|------|------|
| 修改后端不生效 | 没有 DevTools，保存 ≠ 生效，需手动重启或 Ctrl+S 触发编译 |
| 请求报 401 | token 无效或过期（24h），`AuthenticationEntryPoint` 返回 JSON |
| 请求报 403 | 管理员接口需要 `ROLE_ADMIN`，检查用户 role + 重新登录 |
| 请求报 500 | 先确认后端进程是否重启，检查 `logs/app.log` 看堆栈 |
| 海报不显示 | 检查文件在`backend/posters/`中是否存在，检查 `WebConfig` 映射路径 |
| 数据库 | SQLite, pool=1, ddl-auto=update。日志 10MB 切分保留 7 天 |
