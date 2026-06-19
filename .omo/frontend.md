# movie-system — 前端文档

> Vue 3 + TypeScript + Element Plus。从旧版 `movie-system.md` 拆分出的前端部分，同步至模块 8 完成时的状态。

---

## 1. 初始运行逻辑

```mermaid
flowchart LR
    A[index.html] --> B[src/main.ts]
    B --> C[App.vue]
    C --> D[router-view → 根据URL加载页面]
```

入口 `index.html` 挂载 Vue 实例 → `main.ts` 注册 Pinia/Router/ElementPlus → `App.vue` 的 `<router-view />` 根据 URL 切换页面。

---

## 2. 前端入口 — main.ts

```ts
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './styles/global.scss'

const app = createApp(App)
app.use(createPinia())   // 状态管理
app.use(router)          // 路由
app.use(ElementPlus)     // UI 组件库
app.mount('#app')
```

**加载顺序**：Pinia → Router → ElementPlus → App.vue → router-view → 当前 URL 对应的页面。

---

## 3. 路由配置 — router/index.ts

```mermaid
flowchart LR
    A[<router-view /> 根据 URL 加载页面] --> B[router/index.ts 负责路由匹配]
    B --> C[白名单 /login /register]
    B --> D[用户端 / 及其子路由]
    B --> E[管理端 /admin 及其子路由]
```

### 完整路由表

| 路径 | 名称 | 布局 | 组件 | 说明 |
|------|------|------|------|------|
| `/login` | Login | 无 | Login.vue | 登录页 |
| `/register` | Register | 无 | Register.vue | 注册页 |
| `/` | Home | UserLayout | Home.vue | 首页 |
| `/movie/:id` | MovieDetail | UserLayout | MovieDetail.vue | 电影详情 |
| `/orders` | Orders | UserLayout | Orders.vue | 我的订单 |
| `/payment/:id` | Payment | UserLayout | PaymentPage.vue | 支付页 |
| `/profile` | Profile | UserLayout | Profile.vue | 个人中心 |
| `/admin` | — | AdminLayout | 重定向到 dashboard | 管理后台根 |
| `/admin/dashboard` | Dashboard | AdminLayout | Dashboard.vue | 数据大屏（占位） |
| `/admin/movies` | MovieManage | AdminLayout | MovieManage.vue | 电影管理 |
| `/admin/halls` | HallManage | AdminLayout | HallManage.vue | 影厅管理 |
| `/admin/showtimes` | ShowtimeManage | AdminLayout | ShowtimeManage.vue | 排片管理 |
| `/admin/orders` | OrderManage | AdminLayout | OrderManage.vue | 订单管理 |
| `/admin/reviews` | ReviewManage | AdminLayout | ReviewManage.vue | 评论管理 |
| `/admin/users` | UserManage | AdminLayout | UserManage.vue | 用户管理 |

### 路由守卫

```ts
const whiteList = ['/login', '/register']

router.beforeEach(async (to, _from, next) => {
  const authStore = useAuthStore()
  const isAdminRoute = to.path.startsWith('/admin')

  if (!authStore.initialized) {
    await authStore.init(isAdminRoute)
  }

  if (whiteList.includes(to.path)) {
    if (authStore.isLoggedIn()) next('/')
    else next()
  } else if (isAdminRoute) {
    if (!authStore.isLoggedIn() || authStore.user?.role !== 'ADMIN')
      next(`/login?redirect=${to.path}`)
    else next()
  } else {
    if (!authStore.isLoggedIn()) next(`/login?redirect=${to.path}`)
    else next()
  }
})
```

进入 `/admin` 路由会额外校验 `user.role === 'ADMIN'`，非管理员自动跳登录页。守卫首次执行时自动调用 `authStore.init(isAdminRoute)` 从 HttpOnly cookie 恢复登录态。

---

## 4. 用户信息持久化 — utils/token.ts

```ts
const USER_KEY = 'movie_user'

export function getUser(): any {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try { return JSON.parse(raw) }
  catch { return null }
}
export function setUser(user: UserInfo): void {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}
export function removeUser(): void {
  localStorage.removeItem(USER_KEY)
}
```

> **Token 存在哪？** 登录成功时后端通过 Set-Cookie 下发 HttpOnly cookie，前端无法用 JS 读写，有效防御 XSS。**为什么 user 还要存 localStorage？** 刷新页面时 Pinia 数据丢失，从 localStorage 恢复 user，避免每次刷新都调一次 `/api/auth/me`。

---

## 5. Axios 实例 — api/request.ts

```mermaid
sequenceDiagram
    participant 业务页面
    participant Axios实例
    participant 后端接口
    participant 响应拦截器
    业务页面->>Axios实例: 发起请求（withCredentials: true）
    Axios实例->>后端接口: 浏览器自动携带 HttpOnly cookie
    后端接口-->>Axios实例: 返回响应
    Axios实例->>响应拦截器: 进入后置处理
    响应拦截器-->>Axios实例: return 处理后的 response
    Axios实例-->>业务页面: 最终数据
```

```ts
import axios from 'axios'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 15000,
  withCredentials: true,   // 跨域携带 cookie（后端需配合 Access-Control-Allow-Credentials）
})

// ── 响应拦截器：统一处理业务错误 ──
request.interceptors.response.use(
  (response) => {
    const res = response.data as ApiResponse
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message))
    }
    return response
  },
  (error) => {
    if (error.response?.status === 401) {
      window.location.href = '/login'
    } else {
      ElMessage.error(error.response?.data?.message || '网络错误')
    }
    return Promise.reject(error)
  }
)
```

> **为什么没有请求拦截器？** Token 存在 HttpOnly cookie 中，浏览器会自动携带，前端不需要手动设置 Authorization 头。

---

## 6. API 类型与接口定义

### 通用响应类型 — types/api.ts

```ts
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}
```

### 认证相关 — api/auth.ts

```ts
export interface LoginData { username: string; password: string }
export interface RegisterData { username: string; password: string; nickname?: string }
export interface UserInfo { id: number; username: string; nickname: string; role: 'USER' | 'ADMIN' }
export interface LoginResult { token: string; user: UserInfo }

export const loginApi = (data: LoginData) =>
  request.post<ApiResponse<LoginResult>>("auth/login", data)
export const registerApi = (data: RegisterData) =>
  request.post<ApiResponse<LoginResult>>("auth/register", data)
```

> **URL 为什么只写 `"auth/login"`？** baseURL 为 `/api`，最终请求 `POST /api/auth/login`。

---

## 7. Pinia 状态管理 — stores/auth.ts

```ts
export const useAuthStore = defineStore('auth', () => {
  const user = ref<UserInfo | null>(getUser())
  const initialized = ref(false)

  async function init(isAdmin: boolean) {
    if (initialized.value) return
    try {
      const endpoint = isAdmin ? '/api/admin/auth/me' : '/api/auth/me'
      const res = await request.get(endpoint)
      user.value = res.data.data
      setUser(res.data.data)
    } catch {
      user.value = null
      removeUser()
    } finally {
      initialized.value = true
    }
  }

  function login(userInfo: UserInfo) {
    user.value = userInfo
    setUser(userInfo)
  }

  function logout() {
    user.value = null
    removeUser()
  }

  function isLoggedIn(): boolean {
    return !!user.value
  }

  return { user, initialized, init, login, logout, isLoggedIn }
})
```

> **为什么用 Pinia 而不是直接读写 localStorage？** Pinia 是响应式的——user 变了，页面上所有用到的地方会自动更新。localStorage 只是持久化。**Token 为什么不存？** 由 HttpOnly cookie 管理，前端无需关心。页面刷新后通过 `init()` 调 `/api/auth/me` 从 cookie 恢复登录态。

---

## 8. App.vue 初始化

`App.vue` 在 `onMounted` 时调用 `authStore.init()` 作为安全兜底——如果用户直接访问某个页面（而非通过路由跳转），或者用户手动刷新了页面，都能确保登录态被正确恢复。

```ts
import { onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

onMounted(() => {
  authStore.init(false)  // 默认以用户端身份尝试初始化
})
```

> **与路由守卫 init 的关系**：路由守卫中也会按需调用 `init(isAdminRoute)`，但 App.vue 的 init 是更早的兜底——Vue 实例挂载后立即尝试，路由变化前后都保证状态就绪。

---

## 9. 登录页面 — Login.vue

```vue
<el-card class="login-card">
  <el-form :model="form" label-width="0">
    <el-input v-model="form.username" placeholder="用户名" />
    <el-input v-model="form.password" type="password" show-password />
    <el-button type="primary" size="large" style="width: 100%"
      :loading="loading" @click="handleLogin">
      {{ loading ? "登录中..." : "登录" }}
    </el-button>
    <router-link to="/register">立即注册</router-link>
  </el-form>
</el-card>
```

### handleLogin 完整逻辑

```ts
const handleLogin = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning("请输入用户名和密码"); return
  }
  loading.value = true
  try {
    const res = await loginApi({ username, password })
    const { user } = res.data.data
    authStore.login(user)
    ElMessage.success("登录成功")

    const redirect = route.query.redirect as string | undefined
    if (redirect) router.push(redirect)
    else if (user.role === "ADMIN") router.push("/admin")
    else router.push("/")
  } catch { /* 错误已在拦截器处理 */ }
  finally { loading.value = false }
}
```

---

## 10. 注册页面 — Register.vue

```vue
<el-card class="register-card">
  <el-form :model="form" label-width="0">
    <el-input v-model="form.username" placeholder="用户名" />
    <el-input v-model="form.password" type="password" show-password />
    <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" />
    <el-button :loading="loading" @click="handleRegister">注册</el-button>
  </el-form>
  <router-link to="/login">已有账号？立即登录</router-link>
</el-card>
```

### handleRegister

```ts
const handleRegister = async () => {
  if (!form.username || !form.password) { ElMessage.warning("请输入..."); return }
  if (form.password !== form.confirmPassword) { ElMessage.error("密码不一致"); return }

  try {
    const res = await registerApi({ username: form.username, password: form.password })
    const { user } = res.data.data
    authStore.login(user)
    router.push("/")
  } catch { /* 错误已处理 */ }
  finally { loading.value = false }
}
```

---

## 11. 布局组件

### UserLayout.vue — 用户端

```vue
<el-header class="user-header">
  <div class="header-left">
    <p class="logo">🎬 Movie Ticket</p>
    <router-link to="/">首页</router-link>
    <el-input class="search-input" placeholder="搜索电影" />
  </div>
  <div class="header-right">
    <template v-if="authStore.isLoggedIn()">
      <el-dropdown>
        <span class="user-avatar" :style="{ background: avatarColor }">{{ avatarLetter }}</span>
        <template #dropdown>
          <el-dropdown-item @click="router.push('/profile')">个人空间</el-dropdown-item>
          <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
        </template>
      </el-dropdown>
    </template>
    <template v-else>
      <router-link to="/login">登录</router-link>
      <router-link to="/register" class="register-btn">注册</router-link>
    </template>
  </div>
</el-header>
<router-view />
```

**头像颜色算法（DJB2 哈希）**：

```ts
const avatarColors = [
  "#409eff", "#67c23a", "#e6a23c", "#f56c6c", "#909399",
  "#b37feb", "#5cdbd3", "#ff85c0", "#ffc069", "#95de64",
]
const avatarColor = computed(() => {
  const name = authStore.user?.username || ""
  let hash = 0
  for (let i = 0; i < name.length; i++)
    hash = name.charCodeAt(i) + ((hash << 5) - hash)
  return avatarColors[Math.abs(hash) % avatarColors.length]
})
```

### AdminLayout.vue — 管理端

侧边栏独占布局，无顶栏，退出按钮固定在左下角：

```vue
<el-aside width="220px" class="admin-sidebar">
  <div class="sidebar-logo">🎬 管理后台</div>
  <el-menu :router="true">
    <el-menu-item index="/admin/dashboard">  数据大屏 </el-menu-item>
    <el-menu-item index="/admin/movies">     电影管理 </el-menu-item>
    <el-menu-item index="/admin/halls">      影厅管理 </el-menu-item>
    <el-menu-item index="/admin/showtimes">  排片管理 </el-menu-item>
    <el-menu-item index="/admin/orders">     订单管理 </el-menu-item>
    <el-menu-item index="/admin/reviews">     评论管理 </el-menu-item>
    <el-menu-item index="/admin/users">      用户管理 </el-menu-item>
  </el-menu>
  <div class="sidebar-footer">
    <el-button class="logout-btn" text @click="handleLogout">退出登录</el-button>
  </div>
</el-aside>
<el-main> <router-view /> </el-main>
```

```mermaid
flowchart TD
    subgraph AdminLayout
        direction LR
        SIDEBAR[侧边栏 220px]
        MAIN[主区域 router-view]
    end
    subgraph SIDEBAR_CONTENT
    LOGO[logo]
    MENU[7 个菜单项 flex: 1]
    FOOTER[退出登录 flex-shrink: 0]
    end
    SIDEBAR --> LOGO & MENU & FOOTER
```

---

## 12. Vue 响应式基础 — ref 与 computed

| 特性 | `ref` | `computed` |
|------|-------|------------|
| 本质 | 存储可变数据 | 根据已有数据自动计算新值 |
| 读写 | 可读可写（`.value`） | 只读（默认） |
| 使用场景 | 表单输入、API 结果、开关状态 | 根据现有数据派生显示值 |

**记忆口诀**：`ref` 存原料，`computed` 算成品。

---

## 13. 组件通信 — defineProps

```ts
// MovieCard.vue — 子组件
const props = defineProps<{ movie: Movie }>()

// 父组件 Home.vue 传值：
<MovieCard v-for="movie in movies" :key="movie.id" :movie="movie" />
```

---

## 14. 事件绑定

```html
<el-input @keyup.enter="onSearch" />    <!-- 回车触发搜索 -->
<el-input @clear="onSearch" />          <!-- 清除按钮触发搜索 -->
<el-button @click="onSearch">搜索</el-button>
```

---

## 15. 电影类型定义 — types/movie.ts

```ts
export interface Movie {
  id: number
  title: string
  year: string
  directors: string       // JSON 字符串，如 '["弗兰克·德拉邦特"]'
  actors: string          // JSON 字符串
  genres: string          // "剧情 / 犯罪"
  region: string
  language: string
  releaseDate: string
  runtime: string
  aka: string
  rating: number
  votes: number
  summary: string
  posterUrl: string       // "/posters/15.jpg"
  status: string          // "SHOWING" | "COMING_SOON" | "ENDED"
}
```

---

## 16. 电影 API 模块 — api/movie.ts

```ts
export const getMovies = (params: { page, pageSize, genre?, keyword? }) =>
  request.get<ApiResponse<PageResult<Movie>>>("/movies", { params })

export const getTopMovies = () =>
  request.get<ApiResponse<Movie[]>>("/movies/top")

export const getMovieById = (id: number) =>
  request.get<ApiResponse<Movie>>(`/movies/${id}`)
```

> 最终 URL：`GET /api/movies?page=1&pageSize=10`、`GET /api/movies/top`、`GET /api/movies/15`。

---

## 17. 管理端电影 API — api/admin/movie.ts

```ts
export interface MovieData {
  id?: number; title: string; year?: number; directors?: string;
  actors?: string; genres?: string; region?: string; language?: string;
  releaseDate?: string; runtime?: number; aka?: string;
  rating?: number; votes?: number; summary?: string;
  posterUrl?: string; status?: string; createTime?: string;
}

export const getMovieList = () => request.get("/admin/movies")
export const createMovie = (data) => request.post("/admin/movies", data)
export const updateMovie = (id, data) => request.put(`/admin/movies/${id}`, data)
export const deleteMovie = (id) => request.delete(`/admin/movies/${id}`)
```

---

## 18. 订单 API — api/order.ts

```ts
export interface OrderDTO {
  id: number; orderNo: string; totalPrice: number;
  status: "PENDING" | "PAID" | "REFUNDING" | "CANCELLED" | "COMPLETED";
  movieTitle: string; hallName: string;
  showDate: string; showTime: string; seats: string[]; remainingSeconds: number;
  movieId: number;      // 新增
}

export const createOrder = (showtimeId, seatIds) => request.post("/orders/create", ...)
export const payOrder = (orderId) => request.post(`/orders/${orderId}/pay`)
export const cancelOrder = (orderId) => request.delete(`/orders/${orderId}`)
export const getMyOrders = () => request.get("/orders/my")
export const getOrderDetail = (orderId) => request.get(`/orders/${orderId}`)
export const requestRefund = (orderId) => request.post(`/orders/${orderId}/refund-request`)
export const getAdminOrders = () => request.get("/admin/orders")
export const adminRefund = (orderId) => request.post(`/admin/orders/${orderId}/refund`)
export const adminRejectRefund = (orderId) => request.post(`/admin/orders/${orderId}/reject-refund`)
```

---

## 18.1 评论 API — api/review.ts

```ts
export interface ReviewDTO {
  id: number; userId: number; movieId: number;
  rating: number; content: string;
  createTime: string; updateTime: string;
  nickname: string; movieTitle: string;
}

export interface MovieRatingDTO {
  avgRating: number;
  totalRatings: number;
}

// 用户端接口
export const getMovieReviews = (movieId: number, params: { page: number; pageSize: number; sort?: string }) =>
  request.get<ApiResponse<PageResult<ReviewDTO>>>(`/movies/${movieId}/reviews`, { params })

export const getMovieRating = (movieId: number) =>
  request.get<ApiResponse<MovieRatingDTO>>(`/movies/${movieId}/rating`)

export const createReview = (data: { movieId: number; rating: number; content: string }) =>
  request.post<ApiResponse<ReviewDTO>>("/reviews", data)

export const deleteReview = (reviewId: number) =>
  request.delete<ApiResponse<void>>(`/reviews/${reviewId}`)

export const getMyReviews = () =>
  request.get<ApiResponse<ReviewDTO[]>>("/reviews/my")

// 管理端接口
export const getAdminReviews = (params: { page: number; pageSize: number; movieTitle?: string; sort?: string }) =>
  request.get<ApiResponse<PageResult<ReviewDTO>>>("/admin/reviews", { params })

export const adminDeleteReview = (reviewId: number) =>
  request.delete<ApiResponse<void>>(`/admin/reviews/${reviewId}`)
```

---

## 18.2 管理端用户 API — api/admin/user.ts

```ts
export interface UserDTO {
  id: number; username: string; nickname: string;
  role: string; createTime: string; orderCount: number;
}

export const getUserList = (params: { page: number; pageSize: number; keyword?: string }) =>
  request.get<ApiResponse<PageResult<UserDTO>>>("/admin/users", { params })

export const resetUserPassword = (userId: number) =>
  request.put<ApiResponse<void>>(`/admin/users/${userId}/reset-password`)
```

## 18.3 用户端 API — api/user.ts

```ts
export const updateProfile = (data: { nickname: string }) =>
  request.put<ApiResponse<void>>("/user/profile", data)

export const changePassword = (data: { oldPassword: string; newPassword: string; confirmPassword: string }) =>
  request.put<ApiResponse<void>>("/user/password", data)
```

---

## 19. MovieCard 组件

**功能**：展示电影海报卡片，含评分、状态标签、悬浮遮罩显示影片信息，点击跳详情页。

```mermaid
flowchart LR
    A[父组件 Home.vue] --> B[传给 MovieCard: movie]
    B --> C[渲染海报 img]
    B --> D[状态标签]
    B --> E[悬浮遮罩: 年份/类型]
    C & D & E --> F[点击 → router.push /movie/id]
```

**状态标签颜色映射**：

| 状态 | 显示文字 | 颜色 |
|------|---------|------|
| `SHOWING` | 正在热映 | 蓝色 |
| `COMING_SOON` | 即将上映 | 金色 |
| `ENDED` | 已下架 | 灰色 |
| `CANCELLED` | 已取消 | 灰色 |

```ts
const statusText = computed(() => {
  const map: Record<string, string> = {
    SHOWING: "正在热映", COMING_SOON: "即将上映",
    ENDED: "已下架", CANCELLED: "已取消",
  }
  return map[props.movie.status] || props.movie.status
})
```

---

## 20. BannerCarousel 组件

**功能**：Top5 评分最高电影轮播，背景用海报模糊图 + 暗色遮罩。

```html
<el-carousel height="400px" trigger="click">
  <el-carousel-item v-for="movie in topMovies" :key="movie.id">
    <div class="banner-item">
      <div class="banner-bg" :style="{ backgroundImage: `url(${movie.posterUrl})` }" />
      <div class="banner-content">
        <img class="banner-poster" :src="movie.posterUrl" />
        <div class="banner-info">
          <h2>{{ movie.title }}</h2>
          <p>⭐ {{ movie.rating }} · {{ movie.year }}</p>
        </div>
      </div>
    </div>
  </el-carousel-item>
</el-carousel>
```

> **`trigger="click"`**：禁用鼠标悬停切换，只有点击指示器才切换。

---

## 20.1 ReviewList.vue — 电影详情页评论区

**功能**：展示电影评论列表，含平均评分和评分人数、排序标签（评分最高/最低/最新）、分页评论卡片、评分星显示。

```vue
<div class="review-section">
  <div class="rating-summary">
    <span class="avg-rating">{{ avgRating }}</span>
    <el-rate :model-value="avgRating / 2" :max="5" disabled show-score ... />
    <span class="total-ratings">{{ totalRatings }} 人评分</span>
  </div>
  <div class="sort-tabs">
    <el-radio-group v-model="activeSort">
      <el-radio-button value="latest">最新</el-radio-button>
      <el-radio-button value="rating_desc">评分最高</el-radio-button>
      <el-radio-button value="rating_asc">评分最低</el-radio-button>
    </el-radio-group>
  </div>
  <div v-for="review in reviews" class="review-card">
    <div class="review-header">
      <span class="reviewer">{{ review.nickname }}</span>
      <el-rate :model-value="review.rating / 2" :max="5" disabled />
    </div>
    <p class="review-content">{{ review.content }}</p>
    <span class="review-time">{{ review.createTime }}</span>
  </div>
  <el-pagination v-if="total > pageSize" ... />
</div>
```

## 20.2 ReviewDialog.vue — 写/改评论弹窗

**功能**：写影评和修改评论共用的弹窗组件。

```vue
<el-dialog :title="isEdit ? '修改评论' : '写影评'" v-model="visible">
  <div class="movie-title">《{{ movieTitle }}》</div>
  <el-rate v-model="displayRating" :max="5" allow-half show-score />
  <el-input v-model="content" type="textarea" :maxlength="500" show-word-limit />
  <template #footer>
    <el-button @click="visible = false">取消</el-button>
    <el-button type="primary" @click="submit" :loading="submitting">提交</el-button>
  </template>
</el-dialog>
```

**评分转换**：
- `displayRating`（el-rate 显示值，0-5 半星）→ 提交时 ×2 → 后端存 0-10 整数
- 编辑回填时：`displayRating = existingReview.rating / 2`

**事件**：
- `@submitted`：提交成功后 emit，父组件刷新列表

---

## 21. 首页 Home.vue

```ts
onMounted(async () => {
  const [topRes, listRes] = await Promise.all([
    getTopMovies(),
    getMovies({ page: 1, pageSize: 10 }),
  ])
  topMovies.value = topRes.data.data
  movies.value = listRes.data.data.list
  total.value = listRes.data.data.total
})
```

**搜索 / 分类 / 分页流程**：

```mermaid
flowchart TD
    A[用户操作] --> B{触发方式}
    B -- 点击分类标签 --> C[switchGenre]
    B -- 输入搜索+回车 --> D[onSearch]
    B -- 点击分页 --> E[onPageChange]
    C & D --> F[page=1]
    E --> G[page=新页码]
    F & G --> H[fetchMovies]
    H --> I[拼接 params]
    I --> J[getMovies]
    J --> K[更新 movies + total]
```

```ts
async function fetchMovies() {
  const params: any = { page: page.value, pageSize }
  if (activeGenre.value !== "全部") params.genre = activeGenre.value
  if (keyword.value.trim()) params.keyword = keyword.value.trim()
  const res = await getMovies(params)
  movies.value = res.data.data.list
  total.value = res.data.data.total
}
```

---

## 22. 影厅管理 — HallManage.vue

```mermaid
flowchart TD
    A[进入影厅管理] --> B[onMounted → fetchList]
    B --> C[GET /admin/halls → 表格渲染]
    D[点新增影厅] --> E[打开 dialog 表单清空]
    F[点编辑] --> G[打开 dialog 表单回填]
    E & G --> H[填表单 → 点保存]
    H --> I[校验 name 非空]
    I --> J[createHall / updateHall]
    J --> K{成功?}
    K -- 是 --> L[关闭 dialog → fetchList 刷新]
    K -- 否 --> M[ElMessage 显示错误]
    N[点删除] --> O[ElMessageBox.confirm]
    O -- 确认 --> P[deleteHall → fetchList]
    O -- 取消 --> Q[不操作]
```

**新增/编辑的弹窗复用模式**：

```ts
function openDialog(row?: HallData) {
  if (row) {
    isEdit.value = true
    Object.assign(form, row)      // 编辑回填
  } else {
    isEdit.value = false
    Object.assign(form, { name: '', rows: 10, cols: 10, ... }) // 新增清空
  }
  dialogVisible.value = true
}
```

---

## 23. 排片管理 — ShowtimeManage.vue

```mermaid
flowchart TD
    A[进入排片管理] --> B[onMounted → fetchList + loadOptions]
    B --> C[并行: getShowtimeList + getHallList + getMovies]
    C --> D[表格渲染 + 下拉选项缓存]
    E[日期筛选] --> F[el-date-picker @change → fetchList]
    G[新增/编辑] --> H[打开 dialog]
    H --> I[电影: el-select filterable]
    H --> J[影厅: el-select]
    H --> K[日期: el-date-picker value-format=YYYY-MM-DD]
    H --> L[时间: el-time-picker value-format=HH:mm]
    H --> M[票价: el-input-number precision=2]
    I & J & K & L & M --> N[保存 → handleSave]
```

---

## 24. 可视化选座

### 整体流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant D as MovieDetail
    participant S as SeatDialog
    participant API as 后端

    U->>D: 点击购票
    D->>API: GET /api/movies/{id}/showtimes
    API-->>D: 场次列表
    U->>D: 选择场次
    D->>S: 打开座位弹窗
    S->>API: GET /api/showtimes/{id}/seats
    API-->>S: 座位图
    U->>S: 点击座位选中
    U->>S: 确认选座
    S->>API: POST /api/orders/create
    API-->>S: OrderDTO
    S-->>D: emit order-created
    D->>API: 跳转 /payment/:id
```

### SeatMap.vue — 座位图组件

```ts
const props = defineProps<{ seats: SeatDTO[]; selectedIds: number[] }>()
const emit = defineEmits<{ (e: "update:selectedIds", ids: number[]): void }>()

function seatClass(seat: SeatDTO) {
  if (props.selectedIds.includes(seat.seatId)) return "selected"
  if (seat.status !== "AVAILABLE") return "sold"
  return "available"
}
```

**座位颜色映射**：

| 状态 | CSS class | 颜色 |
|------|-----------|------|
| 可选 | `.available` | 白色 + 灰色边框 |
| 已选 | `.selected` | 黄色 |
| 已售/已锁 | `.sold` | 灰色 |

> **LOCKED 和 SOLD 不分颜色**：对用户来说只需要能选/不能选。

### ReviewList 集成

MovieDetail.vue 底部包含 ReviewList 组件，显示平均评分和评论区。

### SeatDialog.vue — 弹窗式选座

```mermaid
flowchart TD
    A[弹窗打开] --> B[fetch getSeatMap]
    B --> C[渲染 SeatMap]
    C --> D{用户操作}
    D -- 点击座位 --> E[toggle 选中]
    D -- 确认选座 --> F[POST createOrder]
    F -- 成功 --> G[emit order-created 关闭弹窗]
    F -- 失败 --> H[ElMessage 提示]
```

---

## 25. 电影管理 — MovieManage.vue

**功能**：管理端电影 CRUD，支持海报上传。

> 创建时间列已移除，改为显示片长(分钟)，从 Movie.runtime 字符串（如 '120分钟'）中提取数字。

### 表格列

| 列 | 内容 |
|------|------|
| 海报 | `el-image` 预览 |
| 标题 | `show-overflow-tooltip` |
| 年份 | 70px |
| 导演 | `show-overflow-tooltip` |
| 类型 | `show-overflow-tooltip` |
| 评分 | 居中；null 显示 `-` |
| 状态 | `el-tag` 颜色标签 |
| 片长(分钟) | 100px |
| 操作 | 编辑 + 删除 |

### 状态标签

```ts
function statusTagType(status?: string): "success" | "warning" | "info" {
  switch (status) {
    case "SHOWING": return "success"
    case "COMING_SOON": return "warning"
    case "ENDED": return "info"
    default: return "info"
  }
}
function statusLabel(status?: string): string {
  switch (status) {
    case "SHOWING": return "上映中"
    case "COMING_SOON": return "即将上映"
    case "ENDED": return "已结束"
    default: return status ?? "未知"
  }
}
```

### 弹窗表单

| 字段 | 组件 | 说明 |
|------|------|------|
| 标题 | `el-input` | 必填 |
| 年份 | `el-input-number` | 1900-2099 |
| 导演/类型/演员/地区/语言 | `el-input` | — |
| 上映日期 | `el-input` | 如 `2025-01-01` |
| 片长 | `el-input-number` | 1-999 |
| 评分 | `el-input-number` | 0-10, step=0.1 |
| 又名 | `el-input` | — |
| 状态 | `el-select` | 编辑模式可用 |
| **海报** | `el-input` + 自定义 file input | 双模式：输入URL/选择本地图片（延迟上传，保存时才上传到服务器） |
| 简介 | `el-textarea` | 4 行 |

### 海报上传（延迟到保存时执行）

**设计要点**：用户选择图片后仅生成本地预览（`URL.createObjectURL`），不上传服务器。实际上传发生在点击「保存」时，与电影数据一同提交（先上传获取 URL，再保存电影），避免选图即上传导致的孤儿文件和用户困惑。

```vue
<el-form-item label="海报">
  <div style="display: flex; gap: 8px; width: 100%; align-items: flex-start">
    <div style="flex: 1; display: flex; flex-direction: column; gap: 8px">
      <el-input v-model="form.posterUrl" placeholder="输入海报URL，或选择本地图片上传" />
      <div style="display: flex; gap: 8px; align-items: center">
        <el-button size="default" type="primary" @click="triggerFileInput">选择图片</el-button>
        <span v-if="pendingFileName" style="font-size: 13px; color: var(--text-secondary)">
          已选择: {{ pendingFileName }}
        </span>
      </div>
    </div>
    <div v-if="previewUrl" style="width: 100px; height: 140px; flex-shrink: 0; ...">
      <img :src="previewUrl" style="width: 100%; height: 100%; object-fit: cover" />
    </div>
  </div>
  <input ref="fileInputRef" type="file" accept="image/jpeg,image/png,image/webp"
         style="display: none" @change="onFileSelected" />
</el-form-item>
```

```ts
const fileInputRef = ref<HTMLInputElement>()
const pendingUploadFile = ref<File | null>(null)
const pendingFileName = ref("")
const previewUrl = ref("")

function onFileSelected(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (!file) return
  // 校验格式和大小
  pendingUploadFile.value = file
  pendingFileName.value = file.name
  previewUrl.value = URL.createObjectURL(file)   // 本地预览
}

async function uploadPendingFile(): Promise<string | null> {
  if (!pendingUploadFile.value) return null
  const formData = new FormData()
  formData.append("file", pendingUploadFile.value)
  const res = await request.post("/admin/posters/upload", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  })
  return res.data.data  // 返回 /posters/uuid.jpg
}
```

**保存时的数据流**：

```mermaid
sequenceDiagram
    participant 管理员
    participant 前端弹窗
    participant 后端 /upload
    participant 后端 /movies CRUD

    管理员->>前端弹窗: 选择图片
    前端弹窗->>前端弹窗: 本地预览（不上传）
    管理员->>前端弹窗: 填写其他字段 → 点击保存
    前端弹窗->>后端 /upload: POST 上传图片
    后端 /upload-->>前端弹窗: 返回 /posters/uuid.jpg
    前端弹窗->>前端弹窗: form.posterUrl = 返回路径
    前端弹窗->>后端 /movies CRUD: POST/PUT 保存电影
    后端 /movies CRUD-->>前端弹窗: 200
    前端弹窗-->>管理员: "创建成功" / "更新成功"
```

---

## 26. 订单前端页面

### 26.1 PaymentPage.vue — 支付页

| 订单状态 | 页面显示 |
|---------|---------|
| PENDING | 倒计时 + 支付按钮 |
| PAID | 支付成功 + 订单详情 |
| REFUNDING | "退款审核中" |
| CANCELLED | "已取消" |
| COMPLETED | "已完成" |

### 26.2 Orders.vue — 订单列表

| 订单状态 | 可操作 |
|---------|--------|
| PENDING | 去支付、取消订单 |
| PAID | 查看详情、申请退款 |
| REFUNDING | 查看详情 |
| CANCELLED | 查看详情 |
| COMPLETED | 查看详情、写影评 |

COMPLETED 状态的订单显示一个「写影评」按钮，点击打开 ReviewDialog 弹窗（传入 movieId 和 movieTitle），评论成功后刷新订单列表。

### 26.3 Profile.vue — 个人中心

| 标签 | 内容 |
|------|------|
| 个人资料 | 彩色圆形头像 + 昵称（可编辑）+ 用户名 + 角色标签 + 修改密码 |
| 历史订单 | 完整订单列表（同 Orders.vue） + COMPLETED 订单有「写影评」按钮 |
| 我的评论 | 评论列表（编辑+删除） + 历史订单中的写影评入口 |

#### 昵称 inline 编辑

```vue
<div class="info-row">
  <span class="label">昵称</span>
  <span v-if="!editingNickname" class="value">
    {{ authStore.user?.nickname || '-' }}
    <el-button text size="small" @click="startEditNickname" style="margin-left: 8px">编辑</el-button>
  </span>
  <span v-else class="value edit-nickname-row">
    <el-input v-model="nicknameInput" size="small" style="width: 180px" />
    <el-button type="primary" size="small" @click="saveNickname">保存</el-button>
    <el-button size="small" @click="cancelEditNickname">取消</el-button>
  </span>
</div>
```

```ts
const editingNickname = ref(false)
const nicknameInput = ref('')

function startEditNickname() {
  nicknameInput.value = authStore.user?.nickname || ''
  editingNickname.value = true
}

async function saveNickname() {
  if (!nicknameInput.value.trim()) {
    ElMessage.warning("昵称不能为空"); return
  }
  await updateProfile({ nickname: nicknameInput.value.trim() })
  authStore.user!.nickname = nicknameInput.value.trim()  // 同步更新 Pinia
  editingNickname.value = false
  ElMessage.success("昵称已更新")
}
```

**设计要点**：
- 编辑态用 `v-if` 切换显示/输入，不依赖弹窗，交互更轻量
- 保存成功后同步更新 `authStore.user.nickname`，页面上所有引用自动更新
- 取消编辑时恢复原始值，不保存脏数据

#### 修改密码弹窗

```vue
<el-dialog v-model="passwordDialogVisible" title="修改密码" width="400px">
  <el-form label-width="100px">
    <el-form-item label="旧密码">
      <el-input v-model="passwordForm.oldPassword" type="password" show-password />
    </el-form-item>
    <el-form-item label="新密码">
      <el-input v-model="passwordForm.newPassword" type="password" show-password />
    </el-form-item>
    <el-form-item label="确认密码">
      <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
    </el-form-item>
  </el-form>
  <template #footer>
    <el-button @click="passwordDialogVisible = false">取消</el-button>
    <el-button type="primary" @click="submitPassword">确认</el-button>
  </template>
</el-dialog>
```

```ts
const passwordDialogVisible = ref(false)
const passwordForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function submitPassword() {
  const form = passwordForm.value
  if (!form.oldPassword || !form.newPassword || !form.confirmPassword) {
    ElMessage.warning("请填写完整"); return
  }
  if (form.newPassword.length < 6) {
    ElMessage.warning("密码长度至少6位"); return
  }
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.warning("两次输入的密码不一致"); return
  }
  await changePassword(form)
  passwordDialogVisible.value = false
  ElMessage.success("密码已修改，请重新登录")
  authStore.logout()
  router.push("/login")
}
```

**校验链**：

```mermaid
flowchart TD
    A[打开弹窗] --> B[填写表单]
    B --> C{前端校验}
    C -- 有空字段 --> D[提示"请填写完整"]
    C -- 新密码<6位 --> E[提示"至少6位"]
    C -- 两次不一致 --> F[提示"不一致"]
    C -- 通过 --> G[调用 changePassword API]
    G --> H{后端校验}
    H -- 旧密码错误 --> I[400 "旧密码错误"]
    H -- 通过 --> J[密码更新成功]
    J --> K[退出登录 → 跳转 /login]
```

> **为什么修改密码后要主动退出？** 密码已变更，旧 token 仍然有效会旧密码也能用，但为了安全体验，强制重新登录确保用户知道新密码已生效。

我的评论 Tab 显示用户所有评论（含电影标题、评分星、内容），支持编辑（打开 ReviewDialog 回填）和删除。历史订单 Tab 中 COMPLETED 订单有「写影评」按钮，与 Orders.vue 逻辑一致。

### 26.4 OrderManage.vue — 管理端

| 状态筛选 | 管理员操作 |
|---------|-----------|
| 全部 | — |
| PENDING | — |
| PAID | —（无直接退款按钮，防误操作） |
| REFUNDING | **同意退款** / **拒绝退款** |
| CANCELLED | — |
| COMPLETED | — |

### 26.5 ReviewManage.vue — 管理端评论管理

**功能**：替代原来的 UserManage 用户管理页，管理端对全站评论进行审核管理。

| 列 | 内容 |
|------|------|
| 电影标题 | show-overflow-tooltip |
| 用户昵称 | 显示评论者 |
| 评分 | el-rate 显示 |
| 评论内容 | show-overflow-tooltip |
| 评论时间 | 显示 createTime |
| 操作 | 删除（带确认弹窗） |

**筛选**：电影标题文本输入模糊匹配（后端 LIKE 子查询搜索）。

### 26.6 UserManage.vue — 管理端用户管理

**功能**：管理端查看和管理系统用户，替代原来的占位符页面。

| 列 | 内容 |
|------|------|
| 用户名 | show-overflow-tooltip |
| 昵称 | show-overflow-tooltip |
| 角色 | `el-tag` 颜色标签（管理员 `type="danger"` 红色 / 用户 `type="primary"` 蓝色） |
| 注册时间 | `YYYY-MM-DD HH:mm` 格式（`slice(0,16).replace('T',' ')`） |
| 订单数 | 已完成订单数，居中对齐 |
| 操作 | 重置密码（带确认弹窗） |

**搜索流程**：

```mermaid
flowchart TD
    A[输入框 v-model=keyword] --> B[回车 @keyup.enter / 点击搜索按钮]
    B --> C[page = 1]
    C --> D[fetchUsers]
    D --> E[GET /api/admin/users]
    E --> F{keyword 非空?}
    F -- 是 --> G[keyword 作为搜索参数]
    F -- 否 --> H[不传 keyword = 全量返回]
    G --> I[后端: 模糊匹配 username/nickname]
    H --> I
    I --> J[渲染表格 + 更新 total]
```

**重置密码操作**：

```ts
async function handleResetPassword(user: UserDTO) {
  try {
    await ElMessageBox.confirm(
      `确定重置用户「${user.nickname || user.username}」的密码？`,
      "重置密码",
      { confirmButtonText: "确定", cancelButtonText: "取消", type: "warning" }
    )
  } catch { return }  // 取消不操作

  resettingId.value = user.id  // 按钮 loading 状态
  try {
    await resetUserPassword(user.id)
    ElMessage.success("密码已重置为 123456")
  } catch (err: any) {
    ElMessage.error(err.response?.data?.message || "重置失败")
  } finally {
    resettingId.value = null
  }
}
```

**状态处理**：

| 状态 | 表现 |
|------|------|
| 加载中 | `v-loading="loading"` 全表加载遮罩 |
| 空数据 | `<el-empty description="暂无用户数据" />` |
| 错误 | catch 中清空数据，不阻塞页面 |
| 单个重置操作 | `resettingId` 追踪，对应按钮显示 loading，防止重复点击 |

---

## 27. 首页加载全流程

```mermaid
sequenceDiagram
    participant 浏览器
    participant Home.vue
    participant api/movie.ts
    participant 后端 MovieController
    participant MovieService
    participant MovieRepository

    浏览器->>Home.vue: 访问 /
    Home.vue->>Home.vue: onMounted
    Home.vue->>api/movie.ts: Promise.all(getTopMovies, getMovies)
    api/movie.ts->>后端: GET /api/movies/top
    api/movie.ts->>后端: GET /api/movies?page=1&pageSize=10
    后端->>MovieService: listMovies
    MovieService->>MovieRepository: findAll(PageRequest)
    MovieRepository-->>MovieService: Page<Movie>
    MovieService-->>后端: PageResult<MovieDTO>
    后端-->>api/movie.ts: Result.success
    api/movie.ts-->>Home.vue: 数据
    Home.vue->>Home.vue: 渲染轮播 + 网格
    浏览器->>Home.vue: 页面完成
```

---

## 28. 完整前端结构

```
frontend/
└── src/
    ├── api/
    │   ├── admin/
    │   │   ├── hall.ts              # HallData + CRUD
    │   │   ├── movie.ts             # MovieData + CRUD
    │   │   ├── order.ts             # 管理端订单 API（复用OrderDTO）
    │   │   ├── showtime.ts          # ShowtimeData + 列表/日期筛选
    │   │   └── user.ts              # 新增（用户列表+重置密码）
    │   ├── auth.ts                  # 登录/注册
    │   ├── movie.ts                 # 电影列表/详情/Top5
    │   ├── order.ts                 # 9 个订单接口（OrderDTO 加 movieId）
    │   ├── request.ts               # Axios 实例 + 拦截器
    │   ├── review.ts                # 新增（7 个接口）
    │   ├── seat.ts                  # 含死代码 lockSeats/releaseSeats
    │   └── user.ts                  # 新增（修改昵称+修改密码）
    ├── components/
    │   ├── BannerCarousel.vue       # Top5 轮播
    │   ├── MovieCard.vue            # 电影卡片
    │   ├── ReviewDialog.vue         # 新增（写/改评论弹窗）
    │   ├── ReviewList.vue           # 新增（评论区组件）
    │   ├── SeatDialog.vue           # 简化版选座弹窗
    │   └── SeatMap.vue              # 座位图组件
    ├── layouts/
    │   ├── AdminLayout.vue          # 侧边栏布局
    │   └── UserLayout.vue           # 顶栏+彩色头像
    ├── router/index.ts              # 路由表 + 守卫
    ├── stores/auth.ts               # Pinia 登录状态
    ├── styles/global.scss           # 全局样式
    ├── types/
    │   ├── api.ts                   # ApiResponse, PageResult
    │   └── movie.ts                 # Movie 接口
    ├── utils/
    │   ├── format.ts                # 格式化工具
    │   └── token.ts                 # localStorage 读写
    └── views/
        ├── admin/
        │   ├── Dashboard.vue        # 数据大屏（占位）
        │   ├── HallManage.vue       # 影厅 CRUD
        │   ├── MovieManage.vue      # 电影 CRUD + 海报上传
        │   ├── OrderManage.vue      # 订单管理+退款审批
        │   ├── ReviewManage.vue     # 新增（评论管理）
        │   ├── ShowtimeManage.vue   # 排片 CRUD+日期筛选
        │   ├── UserManage.vue       # 用户管理（搜索/重置密码）
        ├── auth/
        │   ├── Login.vue
        │   └── Register.vue
        └── user/
            ├── Home.vue             # 首页+搜索+分类+分页
            ├── MovieDetail.vue      # 电影详情+购票链
            ├── Orders.vue           # 订单列表
            ├── PaymentPage.vue      # 支付页+倒计时
            └── Profile.vue          # 个人中心（3 标签页）
```

---

## 29. 常见问题

| 问题 | 排查 |
|------|------|
| 海报不显示 | F12 → Network 看响应状态码。检查 `vite.config.ts` 是否 proxy `/posters` → `:8080`。数据库字段 `poster_url` 需为 `/posters/xxx.jpg` |
| API 报 401 | token 过期（24h），重新登录 |
| API 报 403 | 用户非 ADMIN 角色访问管理端 |
| 搜索/筛选不工作 | 检查 `fetchMovies()` 条件判断，`.trim()` 是否拦截了空格输入 |
| 分页跳到首页 | `onPageChange` 没有传新页码，检查 `v-model:current-page` |
| `baseURL` 为 `/api` | 前端路径不应再以 `/api` 开头，如 `"auth/login"` 而非 `"/api/auth/login"` |
