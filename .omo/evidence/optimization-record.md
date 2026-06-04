# 项目优化记录

> 日期：2026-06-05
> 审查范围：全项目（前后端）
> Git: commit `b4f12a7`

---

## 优化 1：Register.vue — 密码不一致检查缺少 return

**问题**：密码不一致时只弹了错误消息，没有 `return`，函数继续执行 API 调用

**风险**：用户在密码不一致的情况下仍然能提交注册请求

**优化前代码**：
```js
if (form.password !== form.confirmPassword) {
    ElMessage.error("两次输入的密码不一致");
}
// 缺少 return，继续往下执行 ...
const res = await registerApi({ ... })
```

**优化后代码**：
```js
if (form.password !== form.confirmPassword) {
    ElMessage.error("两次输入的密码不一致");
    return; // 阻止请求发送
}
```

**影响范围**：`frontend/src/views/auth/Register.vue:68-70`

---

## 优化 2：index.html — 页面标题占位

**问题**：标题显示为 "frontend"，是项目初始化时的默认值

**优化前**：
```html
<title>frontend</title>
```

**优化后**：
```html
<title>在线电影购票系统</title>
```

**影响范围**：`frontend/index.html:7`

---

## 优化 3：stores/auth.ts — 类型安全优化

**问题**：`user` 状态和 `login()` 参数使用了 `any` 类型，丧失了 TypeScript 的类型检查能力，写代码时字段拼错不会报错

**优化前**：
```ts
const user = ref<any>(getUser())

function login(newToken: string, userInfo: any) {
```

**优化后**：
```ts
import type { UserInfo } from '@/api/auth'

const user = ref<UserInfo | null>(getUser())

function login(newToken: string, userInfo: UserInfo) {
```

**影响范围**：`frontend/src/stores/auth.ts:3,7,9`

---

## 优化 4：GlobalExceptionHandler — 异常日志缺失

**问题**：`Exception.class` 兜底处理器没有记录日志，服务器出现未知错误时无法从日志排查原因，只能靠前端报错反推

**优化前**：
```java
@ExceptionHandler(Exception.class)
public Result<Void> handleException(Exception e) {
    return Result.serverError("服务器内部错误");
}
```

**优化后**：
```java
private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

@ExceptionHandler(Exception.class)
public Result<Void> handleException(Exception e) {
    log.error("服务器内部异常", e); // 记录异常堆栈，方便排查
    return Result.serverError("服务器内部错误");
}
```

**影响范围**：`backend/src/main/java/com/movie/system/exception/GlobalExceptionHandler.java`

---

## 优化 5：JwtUtil — 密钥硬编码

**问题**：JWT 签名密钥直接硬编码在 Java 代码中。修改密钥需要重新编译，也无法在不同环境（开发/测试/生产）使用不同密钥

**优化前**：
```java
private static final String SECRET = "12345678901234567890123456789012";
```

**优化后**：
```java
@Value("${jwt.secret}")
private String secret;
```

`application.properties` 新增配置：
```properties
jwt.secret=12345678901234567890123456789012
```

**影响范围**：
- `backend/src/main/java/com/movie/system/security/JwtUtil.java:19-20`
- `backend/src/main/resources/application.properties`

---

## 优化 6：SecurityConfig — 缺失 CORS 配置

**问题**：没有配置 CORS。开发阶段 Vite proxy 解决了跨域问题，但后续部署到生产环境（前后端分离部署）时，浏览器会拦截跨域请求

**优化前**：没有 CORS 相关配置

**优化后**：
```java
@Bean
public UrlBasedCorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.addAllowedOriginPattern("*");
    config.addAllowedMethod("*");
    config.addAllowedHeader("*");
    config.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
}
```

并在 `SecurityFilterChain` 中启用：
```java
.cors(cors -> cors.configurationSource(corsConfigurationSource()))
```

**影响范围**：`backend/src/main/java/com/movie/system/config/SecurityConfig.java:36-46`

---

## 优化 7：UserLayout.vue — 模板属性格式错误

**问题**：`<router-link>` 标签属性间缺少空格，`class` 和 `=` 之间有空格

**优化前**：
```html
<router-link class = "login-link"to="/login">登录</router-link>
```

**优化后**：
```html
<router-link class="login-link" to="/login">登录</router-link>
```

**影响范围**：`frontend/src/layouts/UserLayout.vue:28`
