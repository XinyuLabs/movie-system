# 登录功能全栈实现方案

## TL;DR
> **Summary**: 从零实现用户名+密码登录/注册功能，包含后端 Spring Boot JWT 认证和前端 Vue 3 接入。
> **Deliverables**: User 实体 → JWT 工具 → 登录/注册 API → 前端登录页 → 注册页 → 角色路由
> **Effort**: Medium
> **Parallel**: YES — 3 waves
> **Critical Path**: 后端 API (Task 1-7) → 前端接入 (Task 8-11)

## Context

### 原始需求
> "实现登录功能的逻辑，一步一步来，并详细解释，我是一个零基础小白"

### Interview Summary
- 用户零基础，需要概念讲解 + 每行代码的解释
- 后端 Spring Boot 仅有骨架，需从 User 实体开始实现
- 前端已有 Login.vue 模板但使用 fake token 占位
- 后端 API 契约：`POST /api/auth/login` + `POST /api/auth/register`
- 统一响应格式：`{ code: number, message: string, data: T }`（前后端已对齐）
- Token 存 localStorage，用户信息存 Pinia
- Admin 用户 → `/admin/dashboard`，普通用户 → `/`

### 核心概念速查
> 登录全流程：用户填表单 → 前端发 POST → 后端查数据库 → 验证密码 → 生成 JWT → 返回 token+user → 前端存 localStorage + Pinia → 跳转页面

## Work Objectives

### Core Objective
实现完整的用户名+密码认证系统，包含登录、注册、JWT 签发、角色路由。

### Deliverables

| # | 交付物 | 说明 |
|---|--------|------|
| 1 | User.java | JPA 实体，字段：id, username, password, nickname, role, createTime, updateTime |
| 2 | UserRepository.java | Spring Data JPA，按 username 查询 |
| 3 | JwtUtil.java | JJWT 0.12.6 生成/验证 Token，24h 有效期 |
| 4 | AuthService.java | 登录校验 + 注册逻辑 |
| 5 | AuthController.java | REST 接口 `/api/auth/login` + `/api/auth/register` |
| 6 | SecurityConfig.java | Spring Security 配置，放行认证路径 |
| 7 | data.sql | 测试用户（admin/user 各一个） |
| 8 | src/api/auth.ts | 前端 API 封装 |
| 9 | Login.vue（修改） | 真实 API 调用，表单校验，loading |
| 10 | Register.vue（修改） | 真实 API 调用 + 确认密码验证 |
| 11 | auth store + 路由（修改） | 角色判断 + 路由守卫 |

### Definition of Done
- [ ] 后端启动后，POST `/api/auth/login` 返回正确 token
- [ ] 前端输入错误密码，页面提示"用户名或密码错误"
- [ ] 前端登录成功，跳转正确页面（普通用户 → `/`，管理员 → `/admin/dashboard`）
- [ ] 刷新页面后仍保持登录状态（localStorage token 恢复）
- [ ] 未登录访问需要权限的页面 → 自动跳转 `/login`
- [ ] 注册成功后自动登录并跳转首页

### Must Have
- 密码使用 BCrypt 加密存储
- Token 使用 JWT 标准格式，含用户 id 和 role
- 前端表单有 loading 状态和校验
- 错误信息展示给用户

### Must NOT Have（Guardrails）
- 不实现第三方登录（Github/微信）
- 不实现 Token 刷新机制（过期需重新登录）
- 不实现密码找回功能
- **所有密码明文不出现在日志或响应中**

## Verification Strategy

**Test decision**: 手动接口测试（无自动化测试框架，零基础阶段聚焦功能本身）

**Evidence path**: `.sisyphus/evidence/task-{N}-{slug}.{ext}`

每个任务完成后通过以下方式验证：
- 后端任务：启动项目，用 curl 或浏览器访问验证
- 前端任务：启动 dev server，在浏览器中实际操作验证

## Execution Strategy

### Parallel Execution Waves

```
Wave 1（后端基础）: Task 1-3（并行：实体 + 仓库 + JWT工具）
Wave 2（后端 API）: Task 4-7（串行：Service → Controller → Security → 测试数据）
Wave 3（前端接入）: Task 8-10（并行：API模块 + 登录页 + 注册页 + store）
```

### Dependency Matrix

```
Task 1 (User实体)     → 被 Task 2, 4 依赖
Task 2 (UserRepo)     → 被 Task 4 依赖
Task 3 (JwtUtil)      → 被 Task 4 依赖
Task 4 (AuthService)  → 被 Task 5 依赖
Task 5 (AuthController)→ 被 Task 6, 7 依赖
Task 6 (SecurityConfig)→ 被 Task 7 依赖
Task 7 (测试数据)      → 无下游依赖
Task 8 (api/auth.ts)  → 被 Task 9, 10 依赖
Task 9 (Login.vue)    → 无下游依赖
Task 10 (Register.vue)→ 无下游依赖
Task 11 (store/路由)  → 无下游依赖
```

## TODOs

> 每步都包含"为什么"解释，方便零基础理解。

---

- [ ] 1. 创建 User 实体类（后端）

  **背景**：数据库中需要一张表存用户信息，User.java 就是这张表的"代码映射"——每行代码对应表的一个字段。

  **做什么**：
  - 在 `backend/src/main/java/com/movie/system/entity/` 下新建 `User.java`
  - 添加 JPA 注解 (`@Entity`, `@Table`, `@Id`, `@GeneratedValue`)
  - 字段设计：
    ```java
    @Entity
    @Table(name = "users")
    public class User {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;           // 自动增长的主键
        
        @Column(unique = true, nullable = false, length = 50)
        private String username;   // 登录账号，唯一，不能为空
        
        @Column(nullable = false)
        private String password;   // BCrypt 加密后的密码
        
        @Column(length = 50)
        private String nickname;   // 显示昵称，可为空
        
        @Column(nullable = false, length = 10)
        private String role;       // 角色：USER / ADMIN
        
        private LocalDateTime createTime;  // 创建时间
        private LocalDateTime updateTime;  // 更新时间
    }
    ```
  - `@PrePersist` / `@PreUpdate` 自动填充时间

  **为什么**：
  - `@Entity` — 告诉 Spring Boot "这个类对应数据库的一张表"
  - `@GeneratedValue` — 让数据库自动生成 id，不用手动设置
  - `username` 设 `unique = true` — 防止两个用户注册相同账号
  - `password` 存的是**加密后**的密文，不是原始密码——即使数据库泄露，别人也拿不到真实密码

  **Must NOT do**:
  - 不要用 `@Data`（Lombok）在实体上（JPA 代理可能出问题），改用 `@Getter @Setter`
  - 不要存明文密码

  **References**:
  - 项目已有依赖：`spring-boot-starter-data-jpa` 已在 pom.xml
  - 后端包结构：`com.movie.system.entity` 目录已存在但为空
  - 类似已有的类：`com.movie.system.common.Result.java` — 参考其 package 声明格式

  **QA Scenarios**:
  ```
  Scenario: 编译通过
    Tool: Bash
    Steps: cd backend && mvn compile
    Expected: BUILD SUCCESS，无报错
    Evidence: .sisyphus/evidence/task-1-compile.txt
  
  Scenario: 实体字段完整
    Steps: 用 IDE 打开 User.java，确认 id, username, password, nickname, role, createTime, updateTime 七个字段都存在且注解正确
    Expected: 字段完整
  ```

  **Commit**: NO（等后端整体完成后统一提交）

---

- [ ] 2. 创建 UserRepository 数据访问层（后端）

  **背景**：有了 User 实体后，需要一个"中间人"来操作数据库（增删改查）。Spring Data JPA 让我们只需写接口，不用写实现。

  **做什么**：
  - 在 `backend/src/main/java/com/movie/system/repository/` 下新建 `UserRepository.java`
  ```java
  package com.movie.system.repository;
  
  import com.movie.system.entity.User;
  import org.springframework.data.jpa.repository.JpaRepository;
  import java.util.Optional;
  
  public interface UserRepository extends JpaRepository<User, Long> {
      // 根据用户名查找用户（登录时用）
      Optional<User> findByUsername(String username);
      
      // 判断用户名是否已存在（注册时用）
      boolean existsByUsername(String username);
  }
  ```

  **为什么**：
  - `JpaRepository<User, Long>` — Spring Data JPA 会自动提供 save()、findAll()、findById() 等基础方法
  - `findByUsername` — 方法名按照规则写，JPA 自动生成 SQL：`WHERE username = ?`
  - `Optional<User>` — Java 8 的容器类，避免返回 null（找不到用户时不会空指针）
  - `existsByUsername` — 注册时先检查用户名是否已被注册

  **Must NOT do**:
  - 不要手动写 SQL（JPA 方法名规则已经够了）
  - 不要加 `@Repository` 注解（`JpaRepository` 已被 Spring 识别）

  **References**:
  - 包路径：`com.movie.system.repository`
  - 调用方：后续 AuthService 会注入使用

  **QA Scenarios**:
  ```
  Scenario: 编译通过
    Tool: Bash
    Steps: cd backend && mvn compile
    Expected: BUILD SUCCESS
    Evidence: .sisyphus/evidence/task-2-compile.txt
  ```

  **Commit**: NO

---

- [ ] 3. 创建 JwtUtil JWT 工具类（后端）

  **背景**：用户登录成功后，我们需要签发一个"通行证"（JWT）。这个工具类专门负责：生成 Token、验证 Token、从 Token 中提取信息。

  **做什么**：
  - 在 `backend/src/main/java/com/movie/system/security/` 下新建 `JwtUtil.java`
  - 使用项目已引入的 jjwt 0.12.6 库
  - 关键配置：
    - 密钥：硬编码一个字符串（开发阶段），生产环境应放入配置
    - 有效期：24 小时
    - 存入 payload：`userId`、`username`、`role`
  - 三个核心方法：
    ```java
    // 生成 Token
    public String generateToken(User user) { ... }
    
    // 从 Token 中提取用户名
    public String getUsernameFromToken(String token) { ... }
    
    // 验证 Token 是否有效（签名正确 + 未过期）
    public boolean validateToken(String token) { ... }
    ```

  **为什么**：
  - jjwt 是 Java 最主流的 JWT 库，项目已经引入
  - Token 里存 userId + role —— 后续接口可以从 token 直接知道"谁在请求"和"他是什么角色"
  - 24 小时过期 —— 不能无限期有效（安全考虑）

  **关键代码指引**（jjwt 0.12.6 API）：
  ```java
  // 生成
  String token = Jwts.builder()
      .subject(user.getId().toString())
      .claim("role", user.getRole())
      .claim("username", user.getUsername())
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + 24 * 60 * 60 * 1000))
      .signWith(getSigningKey())
      .compact();
  
  // 解析
  Claims claims = Jwts.parser()
      .verifyWith(getSigningKey())
      .build()
      .parseSignedClaims(token)
      .getPayload();
  ```

  **Must NOT do**:
  - 密钥不要用简单字符串（生产环境要用复杂密钥或 RSA）
  - 不要在 Token 里存密码

  **References**:
  - pom.xml 已引入：`jjwt-api 0.12.6`, `jjwt-impl`, `jjwt-jackson`
  - 官方文档参考：io.jsonwebtoken 包下的 Jwts, Claims, SignatureAlgorithm

  **QA Scenarios**:
  ```
  Scenario: 生成Token成功
    Steps: 编写一个 main 方法或单元测试，调用 generateToken()
    Expected: 返回的字符串以 "eyJ" 开头（Base64 编码的 JWT header）
    Evidence: .sisyphus/evidence/task-3-token.txt
  
  Scenario: 解析Token正确
    Steps: 用生成的 token 调用 getUsernameFromToken()
    Expected: 返回创建时传入的 username
  ```

  **Commit**: NO

---

- [ ] 4. 创建 AuthService 业务逻辑层（后端）

  **背景**：Controller 只负责"接请求、返回响应"，真正的逻辑（校验密码、创建用户）写在 Service 里。

  **做什么**：
  - 在 `backend/src/main/java/com/movie/system/service/` 下新建 `AuthService.java`
  - 注入 `UserRepository`、`JwtUtil`、`PasswordEncoder`
  - 两个方法：

  **4a. `login(username, password)` → 返回 token + userInfo**
  ```java
  public Result<LoginResponse> login(LoginRequest req) {
      // 1. 查数据库有没有这个用户
      Optional<User> userOpt = userRepository.findByUsername(req.getUsername());
      if (userOpt.isEmpty()) {
          return Result.badRequest("用户名或密码错误");
          // 故意不说"用户不存在"——防止黑客试探哪些账号已注册
      }
      User user = userOpt.get();
      
      // 2. 校验密码（用 BCrypt 对比）
      if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
          return Result.badRequest("用户名或密码错误");
      }
      
      // 3. 生成 JWT
      String token = jwtUtil.generateToken(user);
      
      // 4. 组装响应
      LoginResponse resp = new LoginResponse(token, user);
      return Result.success(resp);
  }
  ```

  **4b. `register(username, password, nickname)` → 创建用户并返回 token**
  ```java
  public Result<LoginResponse> register(RegisterRequest req) {
      // 1. 检查用户名是否已被注册
      if (userRepository.existsByUsername(req.getUsername())) {
          return Result.badRequest("用户名已存在");
      }
      
      // 2. 创建新用户
      User user = new User();
      user.setUsername(req.getUsername());
      user.setPassword(passwordEncoder.encode(req.getPassword())); // BCrypt 加密！
      user.setNickname(req.getNickname() != null ? req.getNickname() : req.getUsername());
      user.setRole("USER"); // 注册默认都是普通用户
      userRepository.save(user);
      
      // 3. 生成 token 并返回
      String token = jwtUtil.generateToken(user);
      return Result.success(new LoginResponse(token, user));
  }
  ```

  **为什么**：
  - `passwordEncoder.matches()` — BCrypt 每次加密结果都不同，不能直接 `==` 对比，要用专门的 matches 方法
  - 登录失败说"用户名或密码错误"而不是"用户不存在" — 安全考虑，防止恶意枚举
  - 注册时 `passwordEncoder.encode()` — 数据库存的是加密后的密文，不是原始密码

  **还需要创建 DTO 类**：
  - `dto/request/LoginRequest.java` — `{ username, password }` + `@NotBlank` 校验
  - `dto/request/RegisterRequest.java` — `{ username, password, nickname }` + 校验
  - `dto/response/LoginResponse.java` — `{ token, user: { id, username, nickname, role } }`

  **Must NOT do**:
  - 不要返回原始密码
  - 不要将错误信息写得太具体（"用户不存在" → 改成 "用户名或密码错误"）

  **References**:
  - UserRepository.java — findByUsername, existsByUsername
  - JwtUtil.java — generateToken
  - Result.java — success(), badRequest()

  **QA Scenarios**:
  ```
  Scenario: 登录成功返回 token
    Steps: 后续有了完整项目后启动测试
    Expected: 返回 code=200，data 含 token 和 user
  ```

  **Commit**: NO

---

- [ ] 5. 创建 AuthController REST 控制器（后端）

  **背景**：Controller 是后端 API 的"大门"，负责接收 HTTP 请求、调用 Service、返回 JSON 响应。

  **做什么**：
  - 在 `backend/src/main/java/com/movie/system/controller/` 下新建 `AuthController.java`
  ```java
  @RestController
  @RequestMapping("/api/auth")
  public class AuthController {
      
      @Autowired
      private AuthService authService;
      
      @PostMapping("/login")
      public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
          return authService.login(req);
      }
      
      @PostMapping("/register")
      public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
          return authService.register(req);
      }
  }
  ```

  **为什么**：
  - `@RestController` — 每个方法的返回值自动变成 JSON（不用手动转）
  - `@RequestMapping("/api/auth")` — 这个控制器所有接口都以 `/api/auth` 开头
  - `@Valid` — 自动校验请求参数（比如 username 不能为空），不合法直接返回 400
  - `@RequestBody` — 把前端传来的 JSON 自动转成 Java 对象

  **Must NOT do**:
  - Controller 里不要写业务逻辑（那是 Service 的事）
  - 不要返回实体对象，用 DTO 类

  **References**:
  - DTO 类：LoginRequest, RegisterRequest, LoginResponse
  - AuthService：login, register 方法

  **QA Scenarios**:
  ```
  Scenario: POST /api/auth/login 返回正确的 JSON 格式
    Steps: 后端启动后用 curl 或 Postman 测试
    Expected: Content-Type: application/json，Body 符合 {code, message, data} 结构
  ```

  **Commit**: NO

---

- [ ] 6. 配置 Spring Security（后端）

  **背景**：Spring Security 是 Spring 的安全框架。默认它拦截所有请求，需要登录才能访问。我们要配置成：**登录/注册接口公开，其他接口需要 Token 认证**。

  **做什么**：
  - 在 `backend/src/main/java/com/movie/system/config/` 下新建 `SecurityConfig.java`
  - 配置要点：

  ```java
  @Configuration
  @EnableWebSecurity
  public class SecurityConfig {
      
      @Bean
      public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
          http
              .csrf(csrf -> csrf.disable())  // 前后端分离，不需要 CSRF
              .sessionManagement(session -> 
                  session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)) // 无状态（用 JWT 不用 session）
              .authorizeHttpRequests(auth -> auth
                  .requestMatchers("/api/auth/**").permitAll()  // 登录注册公开
                  .anyRequest().authenticated()                 // 其他都要认证
              );
          return http.build();
      }
      
      @Bean
      public PasswordEncoder passwordEncoder() {
          return new BCryptPasswordEncoder();  // 密码加密器
      }
  }
  ```

  **为什么**：
  - `csrf.disable()` — 前后端分离用 Token 认证，不需要 CSRF 防护（传统表单才需要）
  - `STATELESS` — 不使用 Session 会话（JWT 本身就是状态信息）
  - `permitAll()` — 登录注册接口跳过认证，否则没登录的人连登录页都访问不了（死循环）
  - `BCryptPasswordEncoder` — Spring Security 自带的加密器，不用自己写加密算法

  **注意**：这里先不放 JWT 拦截器（`OncePerRequestFilter`），零基础阶段先用最简单的配置。后续可以加 JWT 过滤器实现"请求自动验 Token"。

  **Must NOT do**:
  - 不要 `.anyRequest().permitAll()` — 那就等于没安全了
  - 不要用 NoOpPasswordEncoder（明文密码，不安全）

  **References**:
  - pom.xml 已有 `spring-boot-starter-security`

  **QA Scenarios**:
  ```
  Scenario: 未登录访问 /api/movies 返回 401
    Steps: curl -X GET http://localhost:8080/api/movies（假设该接口存在）
    Expected: 返回 403 或 401，而不是正常数据
  ```

  **Commit**: NO

---

- [ ] 7. 添加测试用户数据和配置文件（后端）

  **背景**：数据库是空的，没有用户就没办法测试登录。用 `data.sql` 在启动时自动插入测试用户。

  **做什么**：
  - 在 `backend/src/main/resources/` 下新建 `data.sql`
  - 添加 `application.yml` 配置
  ```sql
  -- 密码都是 123456 的 BCrypt 加密结果（预先算好的）
  INSERT INTO users (username, password, nickname, role, create_time, update_time)
  VALUES 
  ('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '管理员', 'ADMIN', NOW(), NOW()),
  ('user', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '测试用户', 'USER', NOW(), NOW());
  ```

  - application.yml 配置：
  ```yaml
  spring:
    sql:
      init:
        mode: always  # 启动时执行 data.sql
    jpa:
      hibernate:
        ddl-auto: update  # 自动建表
      show-sql: true      # 打印 SQL（开发时方便看）
  ```

  **为什么**：
  - `data.sql` — Spring Boot 启动时自动执行这个文件，插入初始数据
  - `ddl-auto: update` — JPA 会根据 User.java 自动创建或更新表（不用手写 CREATE TABLE）
  - BCrypt 密码 — 预先加密好的 `123456`，不能明文写
  - admin 角色是 `ADMIN`，user 角色是 `USER` — 用来测试角色路由

  **Must NOT do**:
  - 不要在生产环境用 `ddl-auto: update`（可能会误删数据）
  - 不要暴露明文密码

  **References**:
  - application.yml 放在 `src/main/resources/` 下
  - User.java 的 `@Table(name = "users")` 和这里的表名要一致

  **QA Scenarios**:
  ```
  Scenario: 启动后端后有测试用户
    Steps: 启动后端，用 curl 发送 POST /api/auth/login
           Body: { "username": "admin", "password": "123456" }
    Expected: 返回 code=200，data.user.role = "ADMIN"
    Evidence: .sisyphus/evidence/task-7-login-admin.txt
  
  Scenario: 错误密码登录失败
    Steps: curl POST /api/auth/login { "username": "admin", "password": "wrong" }
    Expected: 返回 code=400，message 包含"用户名或密码错误"
    Evidence: .sisyphus/evidence/task-7-login-fail.txt
  ```

  **Commit**: NO

---

- [ ] 8. 创建前端 API 模块 `src/api/auth.ts`（前端）

  **背景**：前端需要发请求到后端。不直接在 Vue 组件里写 Axios 请求，而是统一封装到 `api/` 目录下，方便管理和复用。

  **做什么**：
  - 在 `frontend/src/api/` 下新建 `auth.ts`
  ```typescript
  import request from './request'
  import type { ApiResponse } from '@/types/api'
  
  // 定义登录/注册的请求参数类型
  export interface LoginData {
    username: string
    password: string
  }
  
  export interface RegisterData {
    username: string
    password: string
    nickname?: string  // 可选，不传则后端默认用 username
  }
  
  // 定义后端返回的用户信息格式
  export interface UserInfo {
    id: number
    username: string
    nickname: string
    role: 'USER' | 'ADMIN'
  }
  
  // 定义登录/注册成功后的响应数据格式
  export interface LoginResult {
    token: string
    user: UserInfo
  }
  
  /** 登录 */
  export function loginApi(data: LoginData) {
    return request.post<ApiResponse<LoginResult>>('/auth/login', data)
  }
  
  /** 注册 */
  export function registerApi(data: RegisterData) {
    return request.post<ApiResponse<LoginResult>>('/auth/register', data)
  }
  ```

  **为什么**：
  - `request.post` — 用的是项目中已封装好的 request.ts，它会自动带 token（尽管登录时还没有）、自动处理 401
  - 路径写 `/auth/login` 而不是 `/api/auth/login` — 因为 request.ts 的 baseURL 已经是 `http://localhost:8080/api`，Vite 也有 proxy 转发 `/api` → `http://localhost:8080`
  - TypeScript 类型定义 — 使用接口（interface）定义数据格式，编辑器会有智能提示，写错了会报错

  **Must NOT do**:
  - 不要在 api 文件里处理业务逻辑（弹出提示、跳转等），这些在组件里做

  **References**:
  - request.ts — 已配好 baseURL + 拦截器
  - types/api.ts — ApiResponse 类型定义
  - Vite proxy — 在 vite.config.ts 里配了 `/api` → `localhost:8080`

  **QA Scenarios**:
  ```
  Scenario: 编译无类型错误
    Tool: Bash
    Steps: cd frontend && npx vue-tsc --noEmit
    Expected: 无类型错误
    Evidence: .sisyphus/evidence/task-8-typecheck.txt
  ```

  **Commit**: NO

---

- [ ] 9. 修改 Login.vue 接入真实 API（前端）

  **背景**：当前 Login.vue 的 handleLogin 用的假数据（fake-jwt-token-123），要改成调用后端真实接口。

  **做什么**：
  - 修改 `frontend/src/views/auth/Login.vue` 的 `<script setup>` 部分

  **核心改动**：

  ```typescript
  import { reactive, ref } from "vue";
  import { useRouter } from "vue-router";
  import { ElMessage } from "element-plus";
  import { useAuthStore } from "@/stores/auth";
  import { loginApi } from "@/api/auth";  // 新增：导入 API
  
  const router = useRouter();
  const authStore = useAuthStore();
  
  const form = reactive({
    username: "",
    password: "",
  });
  
  const loading = ref(false);  // 新增：加载状态
  
  const handleLogin = async () => {
    // 1. 前端校验：防止提交空数据
    if (!form.username || !form.password) {
      ElMessage.warning("请输入用户名和密码");
      return;
    }
  
    loading.value = true;  // 2. 按钮显示加载中
    try {
      // 3. 调用后端 API
      const res = await loginApi({
        username: form.username,
        password: form.password,
      });
      const { token, user } = res.data.data;  // res.data = ApiResponse, .data = LoginResult
  
      // 4. 存到 Pinia（内部会同步到 localStorage）
      authStore.login(token, user);
  
      ElMessage.success("登录成功");
  
      // 5. 角色路由
      if (user.role === "ADMIN") {
        router.push("/admin/dashboard");
      } else {
        router.push("/");
      }
    } catch (e: any) {
      // 错误已经在 request.ts 拦截器里弹过一次了
    } finally {
      loading.value = false;  // 6. 无论成功失败，关闭加载状态
    }
  };
  ```

  **模板改动**：给按钮加 loading 状态
  ```html
  <el-button
    type="primary"
    size="large"
    style="width: 100%"
    :loading="loading"
    @click="handleLogin"
  >
    {{ loading ? '登录中...' : '登录' }}
  </el-button>
  ```

  **为什么**：
  - `loading.value` — 点击登录后禁用按钮，防止重复提交；用户看到"加载中"知道正在处理
  - `try/catch/finally` — 即使登录失败，也要把按钮恢复成可用状态（finally 永远会执行）
  - `res.data.data` — 因为 Axios 返回的 `res.data` 就是后端 `{code, message, data}`，再取 `.data` 才是真正的业务数据

  **Must NOT do**:
  - 不要在前端存明文密码到任何地方
  - 不要 alert 弹窗，用 Element Plus 的 ElMessage

  **References**:
  - src/api/auth.ts — loginApi 函数
  - src/stores/auth.ts — login(token, user) 方法

  **QA Scenarios**:
  ```
  Scenario: 正确账号登录成功
    Tool: 浏览器
    Steps: 后端启动 → 前端启动 → 打开 /login → 输入 admin/123456 → 点击登录
    Expected: 跳转到 /admin/dashboard，右上角显示"管理员"
    Evidence: .sisyphus/evidence/task-9-login-success.png
  
  Scenario: 错误密码显示错误
    Steps: 输入 admin/wrong → 点击登录
    Expected: 页面弹出"用户名或密码错误"提示，不跳转
    Evidence: .sisyphus/evidence/task-9-login-error.png
  ```

  **Commit**: NO

---

- [ ] 10. 修改 Register.vue 接入真实 API（前端）

  **背景**：Register 当前只弹了个提示消息，没有实际功能。

  **做什么**：
  - 修改 `frontend/src/views/auth/Register.vue` 的 `<script setup>` 部分

  ```typescript
  import { reactive, ref } from "vue";
  import { useRouter } from "vue-router";
  import { ElMessage } from "element-plus";
  import { useAuthStore } from "@/stores/auth";
  import { registerApi } from "@/api/auth";
  
  const router = useRouter();
  const authStore = useAuthStore();
  
  const form = reactive({
    username: "",
    password: "",
    confirmPassword: "",
    nickname: "",  // 新增：昵称字段
  });
  
  const loading = ref(false);
  
  const handleRegister = async () => {
    // 1. 前端校验
    if (!form.username || !form.password || !form.confirmPassword) {
      ElMessage.warning("请填写完整信息");
      return;
    }
    if (form.password !== form.confirmPassword) {
      ElMessage.warning("两次密码输入不一致");
      return;
    }
    if (form.password.length < 6) {
      ElMessage.warning("密码长度不能少于6位");
      return;
    }
  
    loading.value = true;
    try {
      const res = await registerApi({
        username: form.username,
        password: form.password,
        nickname: form.nickname || undefined,  // 没填就不传
      });
      const { token, user } = res.data.data;
  
      authStore.login(token, user);
      ElMessage.success("注册成功");
  
      router.push(user.role === "ADMIN" ? "/admin/dashboard" : "/");
    } catch {
      // request.ts 拦截器已处理错误
    } finally {
      loading.value = false;
    }
  };
  ```

  **模板改动**：加 nickname 输入框，按钮加 loading
  ```html
  <el-form-item>
    <el-input v-model="form.nickname" placeholder="昵称（选填）" />
  </el-form-item>
  <el-button type="primary" size="large" style="width: 100%"
    :loading="loading" @click="handleRegister">
    {{ loading ? '注册中...' : '注册' }}
  </el-button>
  ```

  **为什么**：
  - 注册成功后直接登录并跳转 — 用户体验好，不用再登一次
  - 密码长度限制 — 简单的前端校验，后端也会有（@Size(min=6)）
  - 确认密码校验 — 纯前端的事，不用发请求到后端

  **Must NOT do**:
  - 不要在前端比较密码时把密码传出去

  **References**:
  - src/api/auth.ts — registerApi 函数
  - 后端 AuthService 的 register 方法

  **QA Scenarios**:
  ```
  Scenario: 注册成功自动登录
    Tool: 浏览器
    Steps: 打开 /register → 输入新用户名+密码+昵称 → 点击注册
    Expected: 提示"注册成功"并跳转到首页，右上角显示昵称
  
  Scenario: 重复用户名注册失败
    Steps: 用已经注册过的用户名再注册
    Expected: 提示"用户名已存在"
  
  Scenario: 两次密码不一致
    Steps: 输入不同的密码和确认密码
    Expected: 提示"两次密码输入不一致"，不提交
  ```

  **Commit**: NO

---

- [ ] 11. 修改 auth store + 添加路由守卫（前端）

  **背景**：有两个需要完善的地方：
  1. Pinia 的 auth store 目前用了 `user: ref<any>(null)`，应改成我们定义的 UserInfo 类型
  2. 未登录用户直接访问管理后台应该跳转到登录页（路由守卫）

  **做什么**：

  **11a. 修改 `src/stores/auth.ts`**
  ```typescript
  import { defineStore } from 'pinia'
  import { ref, computed } from 'vue'
  import { getToken, setToken, removeToken } from '@/utils/token'
  import type { UserInfo } from '@/api/auth'
  
  export const useAuthStore = defineStore('auth', () => {
    const token = ref<string | null>(getToken())
    const user = ref<UserInfo | null>(null)  // 改用具体类型
  
    // 新增：判断是否是管理员
    const isAdmin = computed(() => user.value?.role === 'ADMIN')
  
    function login(newToken: string, userInfo: UserInfo) {
      token.value = newToken
      user.value = userInfo
      setToken(newToken)
    }
  
    function logout() {
      token.value = null
      user.value = null
      removeToken()
    }
  
    function isLoggedIn(): boolean {
      return !!token.value
    }
  
    return { token, user, isAdmin, login, logout, isLoggedIn }
  })
  ```

  **11b. 添加路由守卫 `src/router/index.ts`**
  - 在 router 文件底部添加：
  ```typescript
  import { useAuthStore } from '@/stores/auth'
  
  // 路由守卫：进入每个页面之前执行
  router.beforeEach((to, from, next) => {
    const authStore = useAuthStore()
  
    // 如果访问的是 /admin 开头的页面且未登录 → 跳转登录页
    if (to.path.startsWith('/admin') && !authStore.isLoggedIn()) {
      next('/login')
    } else {
      next()  // 放行
    }
  })
  ```

  **为什么**：
  - `computed` — 自动根据 `user.role` 算出是否是管理员，不用每次手动判断
  - `router.beforeEach` — 这是路由守卫，每次跳转页面之前自动执行
  - 把 `user: ref<any>` 改成 `UserInfo` — 有类型提示，写代码不会拼错字段名
  - 路由守卫只拦 `/admin` 开头的 — 首页、电影详情等页面不需要登录也能看

  **Must NOT do**:
  - 不要在守卫里调用异步 API

  **References**:
  - `src/api/auth.ts` — UserInfo 类型
  - `src/utils/token.ts` — token 工具函数

  **QA Scenarios**:
  ```
  Scenario: 未登录访问 /admin 跳转登录页
    Tool: 浏览器
    Steps: 清除 localStorage → 直接在地址栏输入 /admin/dashboard
    Expected: 自动跳转到 /login
  
  Scenario: 登录后刷新页面，状态恢复
    Steps: 登录成功后 → F5 刷新 → 检查右上角是否显示用户名
    Expected: 页面刷新后仍显示已登录状态
  ```

  **Commit**: NO

## Final Verification Wave

> 所有任务完成后，统一验证整个登录功能是否正常。以下 4 项检查全部通过才算完成。

- [ ] F1. 后端启动验证
  ```
  启动后端 → mvn spring-boot:run
  检查：控制台无报错，SQLite 数据库自动创建，data.sql 插入两条测试用户
  ```

- [ ] F2. 登录 API 测试（curl）
  ```
  curl -X POST http://localhost:8080/api/auth/login \
    -H "Content-Type: application/json" \
    -d '{"username":"admin","password":"123456"}'
  预期：返回 JSON，code=200，data.token 以 "eyJ" 开头，data.user.role="ADMIN"
  ```

- [ ] F3. 前端端到端测试
  ```
  启动前端 → npm run dev
  打开浏览器 → /login → 输入 admin/123456 → 登录
  预期：跳转 /admin/dashboard，页面显示"管理员"
  ```

- [ ] F4. 边界情况测试
  ```
  ① 输入错误密码 → 提示"用户名或密码错误"
  ② 未登录访问 /admin/dashboard → 跳转 /login
  ③ 注册新用户 → 成功登录跳转首页
  ④ 刷新页面 → 保持登录状态
  ```

## Commit Strategy

| Step | 提交节点 | Commit 信息 |
|------|----------|-------------|
| 后端全部完成后 | 1 commit | `feat(backend): implement JWT auth with login/register` |
| 前端全部完成后 | 1 commit | `feat(frontend): integrate login/register with auth API` |

## Success Criteria

- [ ] 用户可以用用户名+密码登录
- [ ] 注册后自动登录
- [ ] 管理员登录后进入管理后台
- [ ] 普通用户登录后进入首页
- [ ] 错误密码有提示
- [ ] 未登录不能访问管理页面
- [ ] 刷新页面保持登录状态
