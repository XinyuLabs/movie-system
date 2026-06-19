# movie-system

# 前端部分

---

## 1. 初始 Vue 项目运行逻辑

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
// src/main.ts
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './styles/global.scss'

const app = createApp(App)

app.use(createPinia())   // 状态管理
app.use(router)         // 路由
app.use(ElementPlus)    // UI 组件库

app.mount('#app')       // 挂载到 index.html 的 <div id="app">
```

**加载顺序**：main.ts → Pinia（先准备好 store）→ Router（注册路由表）→ ElementPlus → App.vue → router-view → 当前 URL 对应的页面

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
|---|---|---|---|---|
| `/login` | Login | 无 | Login.vue | 登录页 |
| `/register` | Register | 无 | Register.vue | 注册页 |
| `/` | Home | UserLayout | Home.vue | 首页 |
| `/movie/:id` | MovieDetail | UserLayout | MovieDetail.vue | 电影详情 |
| `/orders` | Orders | UserLayout | Orders.vue | 我的订单 |
| `/payment/:id` | Payment | UserLayout | PaymentPage.vue | 支付页 |
| `/profile` | Profile | UserLayout | Profile.vue | 个人中心 |
| `/admin` | — | AdminLayout | 重定向到 dashboard | 管理后台根 |
| `/admin/dashboard` | Dashboard | AdminLayout | Dashboard.vue | 数据大屏 |
| `/admin/movies` | MovieManage | AdminLayout | MovieManage.vue | 电影管理 |
| `/admin/halls` | HallManage | AdminLayout | HallManage.vue | 影厅管理 |
| `/admin/showtimes` | ShowtimeManage | AdminLayout | ShowtimeManage.vue | 排片管理 |
| `/admin/orders` | OrderManage | AdminLayout | OrderManage.vue | 订单管理 |
| `/admin/reviews` | ReviewManage | AdminLayout | ReviewManage.vue | 评论管理 |

### 路由守卫（导航守卫）

```ts
const whiteList = ['/login', '/register'] // 不用登录也能访问

router.beforeEach((to, _from, next) => {
  const token = getToken()

  if (whiteList.includes(to.path)) {
    // 已登录用户去登录/注册页 → 直接跳到首页
    if (token) next('/')
    else next()
  } else {
    // 没 token → 踢回登录页，带上原来的路径
    if (!token) next(`/login?redirect=${to.path}`)
    else next()
  }
})
```

> **`${to.path}` 模板字符串**：把 `to.path` 的值拼到字符串里，比如去 `/orders` 没登录就跳到 `/login?redirect=/orders`，登录成功后自动跳回来。

---

## 4. Token 管理 — utils/token.ts

```ts
// 读写 localStorage，用来记住登录状态
const TOKEN_KEY = 'movie_token'
const USER_KEY = 'movie_user'

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}
export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}
export function removeToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}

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

> **为什么 user 也要存 localStorage？** 刷新页面时 Pinia 里的数据会丢失，但从 localStorage 恢复 token 和 user，页面就能正常显示昵称，不用多调一次接口。

---

## 5. Axios 拦截器 — api/request.ts

### 请求拦截器

```mermaid
sequenceDiagram
participant 业务页面
participant Axios实例
participant 请求拦截器
participant 后端接口
participant 响应拦截器
业务页面->>Axios实例: 发起请求（get/post...）
Axios实例->>请求拦截器: 进入前置处理
请求拦截器->>请求拦截器: 从 localStorage 取 token<br>追加到 Authorization 头
请求拦截器-->>Axios实例: return 处理后的 config
Axios实例->>后端接口: 正式发送网络请求
后端接口-->>Axios实例: 返回响应
Axios实例->>响应拦截器: 进入后置处理
响应拦截器-->>Axios实例: return 处理后的 response
Axios实例-->>业务页面: 最终数据
```

```ts
// api/request.ts
import axios from 'axios'
import { getToken, removeToken } from '@/utils/token'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  // 开发时用 Vite 代理到 8080，生产环境配 VITE_API_BASE
  timeout: 15000,
})

// ── 请求拦截器：自动带 Token ──
request.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)
```

### 响应拦截器

```ts
// ── 响应拦截器：统一处理错误 ──
request.interceptors.response.use(
  (response) => {
    // 业务错误（code !== 200）
    const res = response.data as ApiResponse
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message))
    }
    return response
  },
  (error) => {
    if (error.response?.status === 401) {
      // 401 = token 无效或过期 → 清除登录状态，踢回登录页
      removeToken()
      window.location.href = '/login'
    } else {
      ElMessage.error(error.response?.data?.message || '网络错误')
      // a?.b 是可选链操作符，有 a 才取 b，都没有就用 '网络错误'
    }
    return Promise.reject(error)
  }
)
```

> **后端配置了 AuthenticationEntryPoint**，当 token 无效时返回 `{"code":401,"message":"未登录或token无效"}`，响应拦截器检测到 `status === 401` 就会自动清除 token 并跳转到登录页。

---

## 6. API 类型与接口定义

### 通用响应类型 — types/api.ts

```ts
/** 统一 API 响应 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

/** 分页响应（后面模块用） */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}
```

### 认证相关接口 — api/auth.ts

```ts
// 登录请求参数
export interface LoginData {
  username: string
  password: string
}

// 注册请求参数
export interface RegisterData {
  username: string
  password: string
  nickname?: string   // 可选，不传就用 username
}

// 用户信息
export interface UserInfo {
  id: number
  username: string
  nickname: string
  role: 'USER' | 'ADMIN'
}

// 登录/注册成功后的返回
export interface LoginResult {
  token: string
  user: UserInfo
}

// 接口函数
export const loginApi = (data: LoginData) =>
  request.post<ApiResponse<LoginResult>>("auth/login", data)

export const registerApi = (data: RegisterData) =>
  request.post<ApiResponse<LoginResult>>("auth/register", data)
```

> **URL 为什么只写 `"auth/login"` 不写全路径？** 因为 request.ts 里 `baseURL` 默认是 `/api`，最终请求地址是 `POST /api/auth/login`。

---

## 7. Pinia 状态管理 — stores/auth.ts

```ts
// 集中管理登录状态
export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(getToken())   // 从 localStorage 恢复
  const user = ref<UserInfo | null>(getUser())    // 从 localStorage 恢复

  function login(newToken: string, userInfo: UserInfo) {
    token.value = newToken
    user.value = userInfo
    setToken(newToken)        // 同步到 localStorage
    setUser(userInfo)
  }

  function logout() {
    token.value = null
    user.value = null
    removeToken()
    removeUser()
  }

  function isLoggedIn(): boolean {
    return !!token.value    // 转成 boolean：有值→true，null→false
  }

  return { token, user, login, logout, isLoggedIn }
})
```

> **为什么用 Pinia 而不是直接读写 localStorage？** Pinia 是响应式的——`token` 和 `user` 变了，页面上所有用到它们的地方会自动更新。localStorage 只是持久化，不会触发 UI 更新。

---

## 8. 登录页面 — Login.vue

```vue
<el-card class="login-card">        // 卡片组件，白色圆角方框
  <el-form :model="form" label-width="0">
    // :model="form" — 双向绑定表单数据对象
    // label-width="0" — 隐藏标签，只显示输入框
    <el-input v-model="form.username" placeholder="用户名" />
    <el-input v-model="form.password" type="password" show-password />
    // show-password — 密码框右边有个小眼睛，可以切换显示/隐藏密码

    <el-button
      type="primary"
      size="large"
      style="width: 100%"
      :loading="loading"
      @click="handleLogin"
    >
      // :loading 是 v-bind 简写，登录中按钮会转圈并禁用
      {{ loading ? "登录中..." : "登录" }}
    </el-button>

    <router-link to="/register">立即注册</router-link>
    // router-link 不刷新页面，只切换内容，比 <a> 标签快
  </el-form>
</el-card>
```

### handleLogin 完整逻辑

```ts
const handleLogin = async () => {
  // 1. 前端校验空值（即时反馈，不等后端）
  if (!form.username || !form.password) {
    ElMessage.warning("请输入用户名和密码")
    return
  }
  loading.value = true    // 2. 按钮变转圈

  try {
    const res = await loginApi({ username, password })
    const { token, user } = res.data.data

    authStore.login(token, user)          // 3. 存到 Pinia + localStorage
    ElMessage.success("登录成功")

    // 4. 跳转：优先回来源页，其次管理员去后台，否则去首页
    const redirect = route.query.redirect as string | undefined
    if (redirect) {
      router.push(redirect)
    } else if (user.role === "ADMIN") {
      router.push("/admin")
    } else {
      router.push("/")
    }
  } catch (e: any) {
    // 错误已在拦截器弹过一次了，这里不再弹
  } finally {
    loading.value = false   // 5. 恢复按钮状态
  }
}
```

---

## 9. 注册页面 — Register.vue

```vue
<el-card class="register-card">
  <el-form :model="form" label-width="0">
    <el-input v-model="form.username" placeholder="用户名" />
    <el-input v-model="form.password" type="password" show-password />
    <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" />
    // 多了一个确认密码字段

    <el-button :loading="loading" @click="handleRegister">注册</el-button>
  </el-form>
  <router-link to="/login">已有账号？立即登录</router-link>
</el-card>
```

### handleRegister 完整逻辑

```ts
const handleRegister = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning("请输入用户名和密码")
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.error("两次输入的密码不一致")
    return      // 前端拦截，不等后端
  }

  try {
    const res = await registerApi({ username: form.username, password: form.password })
    const { token, user } = res.data.data

    authStore.login(token, user)    // 注册成功后自动登录
    ElMessage.success("注册成功，正在跳转首页")
    router.push("/")
  } catch (e: any) {
    // 错误已由拦截器处理
  } finally {
    loading.value = false
  }
}
```

---

## 10. 首页布局 — UserLayout.vue

```vue
<el-header class="user-header">
  <div class="header-left">
    <p class="logo">🎬 Movie Ticket</p>
    <router-link to="/">首页</router-link>
    <el-input class="search-input" placeholder="搜索电影" />
  </div>
  <div class="header-right">
    <template v-if="authStore.isLoggedIn()">
      <!-- 已登录：彩色圆形头像 + 下拉菜单 -->
      <el-dropdown>
        <span class="user-avatar" :style="{ background: avatarColor }">{{ avatarLetter }}</span>
        <template #dropdown>
          <el-dropdown-item @click="router.push('/profile')">个人空间</el-dropdown-item>
          <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
        </template>
      </el-dropdown>
    </template>
    <template v-else>
      <!-- 未登录：显示登录/注册按钮 -->
      <router-link to="/login">登录</router-link>
      <router-link to="/register" class="register-btn">注册</router-link>
    </template>
  </div>
</el-header>
<router-view />    // 子页面（首页、电影详情、选座等）在这里显示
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

> **DJB2 哈希**：相同用户名总是得到相同颜色，无需存储。10 色调色板在 UserLayout.vue（36px）和 Profile.vue（80px）保持一致。

### AdminLayout.vue（管理端布局）

管理后台使用 **侧边栏独占** 布局，没有顶栏（header），左侧边栏包含 6 个菜单项，退出按钮固定在左下角。

```vue
<el-aside width="220px" class="admin-sidebar">
  <div class="sidebar-logo">🎬 管理后台</div>
  <el-menu :router="true" ...>   <!-- 6 个菜单项 -->
    <el-menu-item index="/admin/dashboard">   数据大屏 </el-menu-item>
    <el-menu-item index="/admin/movies">      电影管理 </el-menu-item>
    <el-menu-item index="/admin/halls">       影厅管理 </el-menu-item>
    <el-menu-item index="/admin/showtimes">   排片管理 </el-menu-item>
    <el-menu-item index="/admin/orders">      订单管理 </el-menu-item>
    <el-menu-item index="/admin/reviews">      评论管理 </el-menu-item>
  </el-menu>
  <!-- 退出按钮固定在左下角 -->
  <div class="sidebar-footer">
    <el-button class="logout-btn" text @click="handleLogout">退出登录</el-button>
  </div>
</el-aside>
<el-main> <router-view /> </el-main>
```

布局使用 flexbox：侧边栏 `flex-direction: column`，`el-menu` 占 `flex: 1`，`sidebar-footer` 固定在底部。

```mermaid
flowchart TD
    subgraph AdminLayout
        direction LR
        SIDEBAR[侧边栏 220px]
        MAIN[主区域<br>router-view]
    end
    
    subgraph SIDEBAR_CONTENT[侧边栏]
        LOGO[logo]
        MENU[6 个菜单项<br>flex: 1]
        FOOTER[退出登录<br>flex-shrink: 0]
    end
    
    SIDEBAR --> LOGO & MENU & FOOTER
```

> **去掉了顶栏**：相比常见的侧边栏+顶栏布局，当前版本去掉了顶部区域，退出入口移到侧边栏左下角，主区域全部留给页面内容。切换布局由 router 的嵌套路由自动匹配（`/` → UserLayout，`/admin` → AdminLayout）。

---

## 11. Vue 响应式基础 — ref 与 computed

| 特性 | `ref` | `computed` |
|------|-------|------------|
| 本质 | 存储可变数据 | 根据已有数据自动计算新值 |
| 读写 | 可读可写（`.value`） | 只读（默认），依赖变化自动更新 |
| 使用场景 | 表单输入、API 返回结果、开关状态 | 根据现有数据派生显示值 |
| 依赖追踪 | 不追踪 | 自动追踪内部用到的响应式数据 |

```ts
// ref — 存数据
const keyword = ref("")         // 搜索关键词
const movies = ref<Movie[]>([]) // 电影列表

// computed — 派生显示值
const statusText = computed(() => {
  const map: Record<string, string> = {
    SHOWING: "正在热映",
    COMING_SOON: "即将上映",
    ENDED: "已下架",
  }
  return map[props.movie.status] || props.movie.status
})
```

**记忆口诀**：`ref` 存原料，`computed` 算成品。

---

## 12. 组件通信 — defineProps

子组件用 `defineProps` 声明它需要从父组件接收哪些数据：

```ts
// MovieCard.vue — 子组件
const props = defineProps<{
  movie: Movie
}>()

// 父组件 Home.vue 传值：
<MovieCard v-for="movie in movies" :key="movie.id" :movie="movie" />
// ↑ :movie="movie" 表示把 movies 数组中的每个元素传给子组件的 movie 属性
```

> **`:` 是 `v-bind` 的简写**。`:movies="topMovies"` 把 JS 变量 `topMovies` 传给子组件。如果写成 `movies="topMovies"` 就变成了传字符串 `"topMovies"`。

---

## 13. v-for 与 :key 绑定

```html
<MovieCard v-for="movie in movies" :key="movie.id" :movie="movie" />
```

Vue 通过 `:key` 判断列表中的元素是"新增/删除/移动"还是"原地更新"：

| key 类型 | 问题 | 场景 |
|----------|------|------|
| `movie.id`（唯一且稳定） | 无 | ✅ 正确做法 |
| 循环索引 `index` | 列表中间插入/删除时，后续元素 key 全变，Vue 会销毁重建 | ❌ 浪费性能 |

---

## 14. 事件绑定与修饰符

```html
<el-input @keyup.enter="onSearch" />    <!-- 按下回车触发搜索 -->
<el-input @clear="onSearch" />          <!-- 点击清除按钮触发搜索 -->
<el-button @click="onSearch">搜索</el-button>
```

| 写法 | 含义 |
|------|------|
| `@keyup.enter="fn"` | 键盘抬起且按下的是回车键 |
| `@clear="fn"` | 点击清除按钮 |
| `@click="fn"` | 鼠标点击 |

---

## 15. 模板字符串 vs Query 参数

| 写法 | 示例 | 用途 |
|------|------|------|
| **模板字符串** | `` router.push(`/movie/${id}`) `` | 路径参数（URL 的一部分） |
| **Query 参数** | `router.push(\`/login?redirect=${path}\`)` | 可选参数（URL 的 `?` 后面） |
| **Axios params** | `request.get("/movies", { params: { page } })` | 接口请求参数（自动转 Query String） |

---

## 16. 电影类型定义 — types/movie.ts

```ts
/** 电影信息（对应后端 MovieDTO） */
export interface Movie {
  id: number
  title: string
  year: string
  directors: string       // JSON 字符串，如 '["弗兰克·德拉邦特"]'
  actors: string          // JSON 字符串，如 '["蒂姆·罗宾斯","摩根·弗里曼"]'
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

> **`directors` 和 `actors` 存的是 JSON 字符串**，前端用 `JSON.parse()` 解析成数组再渲染。这种存法的好处是可以存不定数量的演员，且不需要额外建关联表。

---

## 17. 电影 API 模块 — api/movie.ts

```ts
// 列表接口带 params，axios 自动转成 query string
export const getMovies = (params: {
  page: number; pageSize: number; genre?: string; keyword?: string
}) => request.get<ApiResponse<PageResult<Movie>>>("/movies", { params })

export const getTopMovies = () =>
  request.get<ApiResponse<Movie[]>>("/movies/top")

export const getMovieById = (id: number) =>
  request.get<ApiResponse<Movie>>(`/movies/${id}`)
```

> **三个接口的 URL 最终路径**（baseURL = `/api`）：
> - `GET /api/movies?page=1&pageSize=10`
> - `GET /api/movies/top`
> - `GET /api/movies/15`

---

## 18. MovieCard 组件

**功能**：展示电影海报卡片，含评分、状态标签、悬浮遮罩显示影片信息，点击跳详情页。

```mermaid
flowchart LR
    A[父组件 Home.vue] --> B[传给 MovieCard: movie 对象]
    B --> C[渲染海报 img]
    B --> D[计算 statusText → 状态标签]
    B --> E[悬浮显示遮罩: 标题/年份/类型]
    C & D & E --> F[点击 → router.push /movie/id]
```

**状态标签颜色映射**（通过 CSS 变量控制）：

| 状态 | 显示文字 | 颜色 |
|------|---------|------|
| `SHOWING` | 正在热映 | 蓝色 `rgba(var(--blue-rgb), 0.85)` |
| `COMING_SOON` | 即将上映 | 金色 `rgba(var(--yellow-rgb), 0.85)` |
| `ENDED` | 已下架 | 灰色 `rgba(var(--black-rgb), 0.55)` |
| `CANCELLED` | 已取消 | 灰色（同 ENDED） |

```ts
const statusText = computed(() => {
  const map: Record<string, string> = {
    SHOWING: "正在热映", COMING_SOON: "即将上映",
    ENDED: "已下架", CANCELLED: "已取消",
  }
  return map[props.movie.status] || props.movie.status
})

function goDetail() {
  router.push(`/movie/${props.movie.id}`)
}
```

---

## 19. BannerCarousel 组件

**功能**：Top5 评分最高的电影轮播，背景用海报模糊图 + 暗色遮罩，居中显示海报和信息。

```html
<el-carousel height="400px" trigger="click">  <!-- trigger="click" 禁用鼠标悬停切换 -->
  <el-carousel-item v-for="movie in movies" :key="movie.id">
    <div class="banner-item">
      <div class="banner-bg" :style="{ backgroundImage: `url(${movie.posterUrl})` }">
        <!-- 模糊背景 -->
      </div>
      <div class="banner-content">
        <img class="banner-poster" :src="movie.posterUrl" />
        <div class="banner-info">
          <h2>{{ movie.title }}</h2>
          <p>⭐ {{ movie.rating }} · {{ movie.year }} · {{ movie.genres }}</p>
          <p>导演：{{ formatList(movie.directors) }}</p>
        </div>
      </div>
    </div>
  </el-carousel-item>
</el-carousel>
```

> **`trigger="click"`**：默认 `el-carousel` 鼠标悬停也会切换，设为 `click` 后只有点击指示器才切换，避免用户浏览时频繁跳转。

---

## 20. 首页 Home.vue

```ts
onMounted(async () => {
  // Promise.all 并行请求，比串行快一倍
  const [topRes, listRes] = await Promise.all([
    getTopMovies(),  // 请求1
    getMovies({ page: 1, pageSize: 10 }), // 请求2
  ])
  topMovies.value = topRes.data.data
  movies.value = listRes.data.data.list
  total.value = listRes.data.data.total
})
```

**搜索 / 分类 / 分页的完整流程**：

```mermaid
flowchart TD
    A[用户操作] --> B{触发方式}
    B -- 点击分类标签 --> C[switchGenre]
    B -- 输入搜索 + 回车 --> D[onSearch]
    B -- 点击分页 --> E[onPageChange]
    C & D --> F[page = 1 重置到第一页]
    E --> G[page = 新页码]
    F --> H[fetchMovies]
    G --> H
    H --> I{拼接 params}
    I --> J[page + pageSize]
    I --> K[activeGenre !== '全部' → 加 genre]
    I --> L[keyword 非空 → 加 keyword]
    J & K & L --> M[getMovies函数]
    M --> N[更新 movies + total]
```

```ts
async function fetchMovies() {
  const params: any = { page: page.value, pageSize }
  if (activeGenre.value !== "全部") {
    params.genre = activeGenre.value
  }
  if (keyword.value.trim()) {
    params.keyword = keyword.value.trim()
  }
  const res = await getMovies(params)
  movies.value = res.data.data.list
  total.value = res.data.data.total
}
```

**关键设计**：切换分类或搜索时自动重置到第一页；分页时保留当前的搜索词和分类。

---

## 21. 电影详情页 MovieDetail.vue

**功能**：显示电影详情（海报、评分、导演/演员、剧情简介），非 SHOWING 状态购票按钮禁用。点击购票后弹出 SeatDialog 选座，创建订单成功跳转 PaymentPage。

```mermaid
flowchart TD
    A[点击电影卡片] --> B[router.push /movie/id]
    B --> C[onMounted 触发]
    C --> D[getMovieById]
    D --> E[JPA: findById]
    E --> F[返回 MovieDTO]
    F --> G[渲染详情页]
    G --> H{status === SHOWING?}
    H -- 是 --> I[购票按钮可用]
    H -- 否 --> J[购票按钮禁用 + hover 提示]
    I --> K[场次选择弹窗]
    K --> L[SeatDialog 选座弹窗]
    L --> M[确认 → createOrder]
    M -- 成功 --> N[emit order-created]
    N --> O[router.push /payment/:id]
```

**导演/演员 JSON 解析**：

```ts
function formatList(jsonStr: string): string {
  try {
    const arr = JSON.parse(jsonStr)  // 把 JSON 字符串转成数组
    return Array.isArray(arr) ? arr.join(" / ") : jsonStr
    // 数组 → "蒂姆·罗宾斯 / 摩根·弗里曼"
  } catch {
    return jsonStr  // 解析失败就原样显示
  }
}
```

> **`isArray` 检查**：防御性编程——万一后端返回的不是数组格式（比如空字符串），直接 `join` 会报错。

---

## 22. 首页加载全流程串讲

```mermaid
sequenceDiagram
    participant 浏览器
    participant Home.vue
    participant api/movie.ts
    participant 后端 MovieController
    participant MovieService
    participant MovieRepository

    浏览器->>Home.vue: 访问 /
    Home.vue->>Home.vue: onMounted 触发
    Home.vue->>api/movie.ts: Promise.all(getTopMovies, getMovies)
    api/movie.ts->>后端 MovieController: GET /api/movies/top
    api/movie.ts->>后端 MovieController: GET /api/movies?page=1&pageSize=10
    后端 MovieController->>MovieService: listMovies(1, 10, null, null)
    MovieService->>MovieRepository: findAll(PageRequest)
    MovieRepository-->>MovieService: Page<Movie>
    MovieService-->>后端 MovieController: PageResult<MovieDTO>
    后端 MovieController-->>api/movie.ts: Result.success(pageResult)
    api/movie.ts-->>Home.vue: 返回数据
    Home.vue->>Home.vue: topMovies = 轮播数据
    Home.vue->>Home.vue: movies = 网格数据 / total = 总数
    Home.vue->>浏览器: 渲染完成
```

---

# 后端部分

---

## 23. JDK 基础 — int vs Integer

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

## 24. 方法引用 Movie::toDTO — Lambda 的简写

```java
// 方法引用写法（简洁）
moviePage.getContent().stream().map(Movie::toDTO).toList()

// 等价的 Lambda 写法（完整）
moviePage.getContent().stream().map(movie -> movie.toDTO()).toList()

// 等价的传统写法（啰嗦）
List<MovieDTO> list = new ArrayList<>();
for (Movie movie : moviePage.getContent()) {
    list.add(movie.toDTO());
}
```

**`Movie::toDTO` 的本质**：告诉 Java"对列表里的每个 Movie 对象，调用它的 `toDTO()` 方法，把结果收集成新列表"。

---

## 25. entity 与 dto 的分层设计

| 层次 | 类 | 职责 | 对应 |
|------|----|------|------|
| **Entity**（实体） | `Movie.java` | 映射数据库表，和表字段一一对应 | `movie` 表 |
| **DTO**（传输对象） | `MovieDTO.java` | 定义 API 返回格式，不暴露内部细节 | 接口 JSON |

```mermaid
flowchart LR
    DB[(数据库表 movie)] --> Entity
    Entity --> DTO
    DTO --> JSON[JSON 响应]
    JSON --> 前端
```

**为什么需要 DTO 而不能直接返回 Entity？**

1. **安全**：Entity 可能包含密码等敏感字段，DTO 可以只挑需要的字段
2. **解耦**：数据库表结构变了只要改 Entity，DTO 可保持不变，前端不用改
3. **灵活性**：DTO 可以组合多个表的数据（如 OrderDTO 含 movieTitle + hallName + seats）

---

## 26. Spring Data JPA 方法名解析机制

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

**拆解示例**（`findTop5ByOrderByRatingDesc`）：

```
find    Top5    By    OrderBy    Rating    Desc
 ↓       ↓      ↓       ↓         ↓         ↓
查询   前5条  条件    排序       按什么     降序
              开始               字段
```

---

## 27. Containing → LIKE %value%

| 方法名关键词 | SQL 效果 | 示例 |
|-------------|----------|------|
| `Containing` | `LIKE %value%` | `findByTitleContaining("肖")` → `LIKE '%肖%'` |
| `StartingWith` | `LIKE value%` | `findByTitleStartingWith("肖")` → `LIKE '肖%'` |
| `EndingWith` | `LIKE %value` | `findByTitleEndingWith("克")` → `LIKE '%克'` |

---

## 28. OrderByRatingDesc

```java
List<Movie> findTop5ByOrderByRatingDesc();
// 生成 SQL：SELECT * FROM movie ORDER BY rating DESC LIMIT 5
```

| 方法名 | SQL 排序 |
|--------|---------|
| `OrderByRatingDesc` | `ORDER BY rating DESC`（降序，高分在前） |
| `OrderByRatingAsc` | `ORDER BY rating ASC`（升序，低分在前） |
| `OrderByCreateTimeDesc` | `ORDER BY create_time DESC`（最新在前） |

---

## 29. Page\<T\> — 分页查询返回类型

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
    moviePage.getTotalElements(),
    page,
    pageSize);
```

**分页参数转换**（Spring Data 从 0 开始，前端从 1 开始）：

```java
// 前端传 page=1 → Spring 要 page=0
Pageable pageable = PageRequest.of(page - 1, pageSize);
```

---

## 30. isEmpty() vs isBlank()

```java
// isEmpty() — 长度为 0 才算空
"".isEmpty()      → true
"  ".isEmpty()    → false  ← 空格不算空！

// isBlank() — 全空白字符也算空
"".isBlank()      → true
"  ".isBlank()    → true   ← 空格也算空
"肖申克".isBlank() → false
```

**为什么在 MovieService 中要用 `isBlank()`？**

```java
if (genre != null && !genre.isBlank()) {
    // 用户输入三个空格不会触发筛选
}
// 如果用 isEmpty()，用户输入三个空格也会触发无效筛选，浪费一次查询。
```

---

## 31. Movie 实体 — Movie.java

### 字段表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 自增主键 |
| title | String | 电影标题 |
| year | String | 年份 |
| directors | String | JSON 数组，如 `["弗兰克·德拉邦特"]` |
| actors | String | JSON 数组，如 `["蒂姆·罗宾斯","摩根·弗里曼"]` |
| genres | String | `"剧情 / 犯罪"` |
| region / language | String | 地区 / 语言 |
| releaseDate | String | 上映日期 |
| runtime | String | 片长 |
| rating | double | 评分 |
| votes | Integer | 评分人数（可 null） |
| summary | String TEXT | 剧情简介 |
| posterUrl | String | `"/posters/15.jpg"` |
| status | String | `SHOWING / COMING_SOON / ENDED` |
| createTime / updateTime | LocalDateTime | 自动填充 |

### 类方法

- `@PrePersist`：插入前给 status 设默认值 `SHOWING`，填充时间戳
- `@PreUpdate`：更新时刷新 `updateTime`
- `toDTO()`：Entity → MovieDTO 转换

> **`directors` 和 `actors` 为什么存 JSON 字符串？** 一部电影可能有不定数量的导演/演员，用 JSON 数组存灵活性最高，且不需要建多对多关联表。

---

## 32. MovieDTO

字段与 Movie 实体基本一致，但去掉了 `@Column`、`@PrePersist` 等 JPA 注解，只保留纯数据字段。

> **DTO 和 Entity 字段几乎一样，为什么还要分两层？** 见第 25 节——DTO 把数据库实现细节全隔离了，API 调用方只关心数据结构，不关心 `@Column` 或 `@PrePersist`。

---

## 33. MovieRepository

```java
public interface MovieRepository extends JpaRepository<Movie, Long> {
    // 按标题模糊搜索（LIKE %keyword%）
    Page<Movie> findByTitleContaining(String keyword, Pageable pageable);

    // 按类型筛选（LIKE %genre%）
    Page<Movie> findByGenresContaining(String genre, Pageable pageable);

    // 取评分最高的前5部（给 Banner 轮播用）
    List<Movie> findTop5ByOrderByRatingDesc();
}
```

---

## 34. MovieService

```java
@Service
@RequiredArgsConstructor
public class MovieService {

    private final MovieRepository movieRepository;

    public PageResult<MovieDTO> listMovies(int page, int pageSize, String genre, String keyword) {
        Pageable pageable = PageRequest.of(page - 1, pageSize);
        Page<Movie> moviePage;

        if (genre != null && !genre.isBlank()) {
            moviePage = movieRepository.findByGenresContaining(genre, pageable);
        } else if (keyword != null && !keyword.isBlank()) {
            moviePage = movieRepository.findByTitleContaining(keyword, pageable);
        } else {
            moviePage = movieRepository.findAll(pageable);
        }

        List<MovieDTO> dtoList = moviePage.getContent()
                .stream().map(Movie::toDTO).toList();
        return new PageResult<>(dtoList, moviePage.getTotalElements(), page, pageSize);
    }

    public MovieDTO getMovieById(long id) {
        return movieRepository.findById(id).map(Movie::toDTO).orElse(null);
    }

    public List<MovieDTO> getTopRatedMovies() {
        return movieRepository.findTop5ByOrderByRatingDesc()
                .stream().map(Movie::toDTO).toList();
    }
}
```

---

## 35. MovieController（含 @GetMapping vs @PostMapping）

| 注解 | HTTP 方法 | 用途 | 参数位置 |
|------|-----------|------|---------|
| `@GetMapping` | GET | **查**数据（列表/详情） | URL 路径 / Query 参数 |
| `@PostMapping` | POST | **创建**数据（登录/注册/新增） | 请求体（JSON body） |

```java
@RestController
@RequestMapping("/api/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;

    // GET /api/movies?page=1&pageSize=10&genre=剧情&keyword=肖申克
    @GetMapping
    public Result<PageResult<MovieDTO>> listMovies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String keyword) {
        return Result.success(movieService.listMovies(page, pageSize, genre, keyword));
    }

    // GET /api/movies/top — Top5 评分最高
    @GetMapping("/top")
    public Result<List<MovieDTO>> getTopRatedMovies() {
        return Result.success(movieService.getTopRatedMovies());
    }

    // GET /api/movies/{id} — 电影详情（需登录，SecurityConfig 未放行此路径）
    @GetMapping("/{id}")
    public Result<MovieDTO> getMovieById(@PathVariable Long id) {
        MovieDTO movie = movieService.getMovieById(id);
        if (movie == null) return Result.badRequest("电影不存在");
        return Result.success(movie);
    }
}
```

### HttpMethod.GET 在 SecurityConfig 中的作用

```java
.requestMatchers(HttpMethod.GET, "/api/movies", "/api/movies/top").permitAll()
```

这行的意思是：**只允许 GET 请求访问 `/api/movies` 和 `/api/movies/top`，其他 HTTP 方法（POST/PUT/DELETE）仍然要登录。**`/api/movies/{id}` 详情接口不在白名单中，所以需要登录才能访问。

---

## 36. JPQL vs 原生 SQL

| 特性 | JPQL | 原生 SQL |
|------|------|----------|
| 查询目标 | Java 实体类（`FROM Movie`） | 数据库表（`FROM movie`） |
| 字段引用 | Java 属性名（`title`） | 表字段名（`title`） |
| 数据库无关 | ✅ 自动适配各数据库 | ❌ 换数据库可能得改 SQL |

```java
// JPQL（面向 Entity 类）
@Query("SELECT m FROM Movie m WHERE m.rating > :minRating")
List<Movie> findByMinRating(@Param("minRating") double minRating);

// 原生 SQL（面向数据库表）
@Query(value = "SELECT * FROM movie WHERE rating > :minRating", nativeQuery = true)
List<Movie> findByMinRatingNative(@Param("minRating") double minRating);
```

> **本项目用的都是 JPA 方法名自动解析**，底层生成的是 JPQL，不是原生 SQL。

---

## 37. Database Dialect（方言）

每种数据库都有自己的"特性差异"：

| 数据库 | 分页语法 | 自增主键 | 日期函数 |
|--------|---------|----------|---------|
| MySQL | `LIMIT ? OFFSET ?` | `AUTO_INCREMENT` | `NOW()` |
| PostgreSQL | `LIMIT ? OFFSET ?` | `SERIAL` | `NOW()` |
| SQLite | `LIMIT ? OFFSET ?` | `AUTOINCREMENT` | `datetime('now')` |

Hibernate 的 `Dialect` 类记录了这些差异，JPA 生成的 SQL 会自动适配对应的数据库。

---

## 38. 应用配置 — application.properties

```properties
# ─── 服务器 ─────────────
server.port=8080

# ─── SQLite 数据库 ──────
spring.datasource.url=jdbc:sqlite:movie-system.db?date_class=TEXT
spring.datasource.driver-class-name=org.sqlite.JDBC
spring.datasource.hikari.maximum-pool-size=1   # SQLite 只能用单连接
spring.datasource.hikari.auto-commit=false

# ─── JPA / Hibernate ────
spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.format_sql=true

# ─── JWT ─────────────────
jwt.secret=12345678901234567890123456789012

# ─── 日志（滚动策略：10MB 切分，保留 7 天）──
logging.level.com.movie.system=debug
logging.file.name=logs/app.log
logging.logback.rollingpolicy.max-file-size=10MB
logging.logback.rollingpolicy.max-history=7

# ─── 初始化数据 ──────────
spring.sql.init.mode=always
spring.jpa.defer-datasource-initialization=true
```

---

## 39. 初始化数据 — data.sql

```sql
-- 密码都是 123456 的 BCrypt 加密结果（每次加密结果不同，但 match 都能通过）
INSERT OR IGNORE INTO user (username, password, nickname, role, create_time, update_time)
VALUES
  ('admin', '$2a$10$aHZVIl...', '管理员', 'ADMIN', datetime('now'), datetime('now')),
  ('user',  '$2a$10$aHZVIl...', '测试用户', 'USER',  datetime('now'), datetime('now'));
```

**预设账号**：

| 用户名 | 密码 | 角色 | 昵称 |
|---|---|---|---|
| admin | 123456 | ADMIN | 管理员 |
| user | 123456 | USER | 测试用户 |

---

## 40. 用户实体 — User.java

### 字段表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 自增主键 |
| username | String | 登录账号，唯一 |
| password | String | BCrypt 哈希密码（非明文） |
| nickname | String | 昵称，null 时用 username |
| role | String | `"ADMIN"` 或 `"USER"` |
| createTime / updateTime | LocalDateTime | 自动填充 |

### 类方法

- `@PrePersist`：插入前填充 `createTime` 和 `updateTime`
- `@PreUpdate`：更新前刷新 `updateTime`

---

## 41. 数据访问层 — UserRepository.java

```java
// 继承 JpaRepository 就能直接用 save()、findById()、findAll() 等
public interface UserRepository extends JpaRepository<User, Long> {
    // 方法名按规则写，JPA 自动生成 SQL
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
}
```

> **Optional<User>**：可能查到也可能查不到，用 Optional 包起来避免空指针。调用时 `if(userOpt.isPresent())` 或 `userOpt.orElseThrow(...)`。

---

## 42. 统一 API 响应体 — Result.java

| 方法 | 功能 | code | data |
|---|---|---|---|
| `success(data)` | 成功（带数据） | 200 | 业务数据 |
| `success()` | 成功（无数据） | 200 | null |
| `error(code, message)` | 自定义错误 | 自定义 | null |
| `badRequest(message)` | 参数错误 | 400 | null |
| `unauthorized(message)` | 未登录/Token无效 | 401 | null |
| `forbidden(message)` | 权限不足 | 403 | null |
| `notFound(message)` | 资源不存在 | 404 | null |
| `serverError(message)` | 服务器异常 | 500 | null |

```java
// 使用方法
return Result.success(data);              // ✅ {"code":200, "message":"success", "data":...}
return Result.badRequest("用户名或密码错误");  // ✅ {"code":400, "message":"用户名或密码错误", "data":null}
```

### PageResult.java（分页响应，后续模块用）

```java
public class PageResult<T> {
    private List<T> list;     // 当前页数据
    private long total;        // 总记录数
    private int page;          // 当前页码
    private int pageSize;      // 每页条数
}
```

---

## 43. DTO 请求与响应

### LoginRequest.java

```java
public class LoginRequest {
    @NotBlank(message = "用户名不能为空")     // 空值自动返回 400
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
```

### RegisterRequest.java

```java
public class RegisterRequest {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度需在3-50之间")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 50, message = "密码长度需在6-50之间")
    private String password;

    private String nickname;   // 可选，不传就用 username
}
```

### LoginResponse.java

```java
public class LoginResponse {
    private String token;   // JWT
    private User user;      // 用户信息（密码不会返回，因为 @JsonIgnore）
}
```

---

## 44. JWT 工具类 — JwtUtil.java

**核心功能**：生成 JWT、从 token 提取信息、验证 token 有效性。

```java
// ── 构造 HMAC 密钥 ──
public SecretKey getSigningKey() {
    byte[] keyBytes = Decoders.BASE64.decode(
        Base64.getEncoder().encodeToString(secret.getBytes(StandardCharsets.UTF_8)));
    // 为什么编码后又要解码？
    // 因为不确定 secret 格式，编码→解码保证字节数组长度符合 HMAC 要求
    return Keys.hmacShaKeyFor(keyBytes);
}

// ── 生成 Token（过期时间 = 24h） ──
public String generateToken(User user) {
    return Jwts.builder()
        .subject(user.getId().toString())             // 主体：用户 ID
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
        return false;   // 过期、签名不对、格式错误 → 无效
    }
}
```

> 提取 username/role 的方法和 `validateToken` 结构相同，只是取的 claim 不同，不再展开。

### Token 结构（解码后）

```json
{
  "sub": "1",          "role": "ADMIN",
  "username": "admin", "iat": 1780591799,
  "exp": 1780678199    // 24h 后过期
}
```

---

## 45. JWT 认证过滤器 — JwtAuthFilter.java

```java
@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            if (jwtUtil.validateToken(token)) {
                // 创建 Spring Security 认证对象，存入上下文
                UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(
                        jwtUtil.getUsernameFromToken(token), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + jwtUtil.getRoleFromToken(token)))
                    );
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        filterChain.doFilter(request, response);
    }
}
```

> **核心逻辑**：取 Header → 验证 JWT → 创建 `UsernamePasswordAuthenticationToken` → 放入 `SecurityContextHolder`。没 token 或无效也放行，由 Security 的拦截器决定是否需要认证。

### 过滤器工作流程

```mermaid
flowchart TD
    A[收到请求] --> B{请求头有<br>Authorization: Bearer ?}
    B -- 否 --> C[放行<br>Security 拦截器判断是否需要认证]
    B -- 是 --> D{JWT 有效?}
    D -- 否 --> C
    D -- 是 --> E[解析 username + role]
    E --> F[创建认证对象<br>UsernamePasswordAuthenticationToken]
    F --> G[存入 SecurityContextHolder]
    G --> C
    C --> H{是否已认证?}
    H -- 是 --> I[正常访问接口]
    H -- 否 --> J[AuthenticationEntryPoint<br>返回 401 JSON]
```

---

## 46. 认证服务 — AuthService.java

```java
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // ── 登录：查用户 → 校验密码 → 生成 token ──
    public Result<LoginResponse> login(LoginRequest req) {
        Optional<User> userOpt = userRepository.findByUsername(req.getUsername());
        if (userOpt.isEmpty()) return Result.badRequest("用户名或密码错误");
        // 故意不说"用户不存在"——防止黑客试探已注册账号
        if (!passwordEncoder.matches(req.getPassword(), userOpt.get().getPassword()))
            return Result.badRequest("用户名或密码错误");
        String token = jwtUtil.generateToken(userOpt.get());
        return Result.success(new LoginResponse(token, userOpt.get()));
    }

    // ── 注册：检查唯一性 → BCrypt 加密 → 存库 → 返回 token ──
    public Result<LoginResponse> register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.getUsername()))
            return Result.badRequest("用户名已存在");
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname() != null ? req.getNickname() : req.getUsername());
        user.setRole("USER");
        userRepository.save(user);
        return Result.success(new LoginResponse(jwtUtil.generateToken(user), user));
    }
}
```

> **密码安全**：存库的是 BCrypt 哈希，校验用 `passwordEncoder.matches()`（明文→哈希匹配）。注册时"检查再插入"存在 TOCTOU 竞态风险，当前通过数据库唯一约束兜底。

---

## 47. 认证控制器 — AuthController.java

```java
@RestController                     // REST 控制器，返回值自动转 JSON
@RequestMapping("/api/auth")        // 所有 /api/auth 开头的请求都由这里处理
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        // @Valid      — 按 DTO 注解规则校验参数，不合法则抛出异常（由 GlobalExceptionHandler 处理）
        // @RequestBody — 把 JSON 请求体转成 LoginRequest 对象
        return authService.login(req);
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }
}
```

### 请求处理流程

```mermaid
flowchart TD
    Start([收到请求]) --> A[DispatcherServlet 匹配到 AuthController.login]
    A --> B[RequestResponseBodyMethodProcessor<br>发现参数有 @RequestBody]
    B --> C[Jackson 反序列化 JSON → LoginRequest 对象]
    C --> D[Spring 执行 @Valid 校验]
    D --> E{校验通过？}
    E -- 是 --> F[执行 authService.login 业务逻辑]
    F --> G[返回 Result<LoginResponse>]
    G --> H[Jackson 序列化 Result → JSON]
    H --> End([响应客户端])
    E -- 否 --> I[抛出 MethodArgumentNotValidException]
    I --> J[GlobalExceptionHandler 拦截<br>返回 400 JSON]
    J --> End
```

---

## 48. 全局异常处理器 — GlobalExceptionHandler.java

```java
// 拦截 Controller 层抛出的所有异常，统一返回 JSON，保证接口格式一致
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 处理参数校验失败（@Valid 触发的 MethodArgumentNotValidException）
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
            .map(field -> field.getDefaultMessage())    // 拿 DTO 注解里的 message
            .reduce((a, b) -> a + "; " + b)            // 多个错误用分号拼接
            .orElse("参数校验失败");
        return Result.badRequest(message);
    }

    // 处理业务参数错误（锁座/下单失败等）
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException e) {
        return Result.badRequest(e.getMessage());
    }

    // 兜底：处理其他所有未捕获的异常
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("服务器内部异常", e);    // 打印完整堆栈，方便排查
        return Result.serverError("服务器内部错误");
    }
}
```

> **`IllegalArgumentException` 专门处理**：Service 层锁座、创建订单、支付等业务中抛出的业务异常（如"座位 A3 不可选"），统一返回 400 + 错误描述。

---

## 49. Spring Security 配置 — SecurityConfig.java

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                    JwtAuthFilter jwtAuthFilter) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/movies", "/api/movies/top").permitAll()
                .requestMatchers("/posters/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex ->
                ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
```

> **各配置项含义**：CORS 允许跨域 → CSRF 禁用（JWT 不受 CSRF 影响）→ 无状态会话 → 白名单：登录注册 GET 获取电影（列表/排行）海报 → `/api/admin/**` 需要 ADMIN 角色 → 其他全部需认证 → 未认证时返回 401 JSON。

> **什么是 CSRF（跨站请求伪造）**
>
> CSRF 攻击：用户在登录 A 网站后，被诱导访问 B 网站，B 网站偷偷向 A 网站发请求（如转账），浏览器自动带上 A 网站的 Cookie，导致 A 网站以为是用户本人操作。
>
> **为什么 JWT 不怕 CSRF**：JWT 放在请求头 `Authorization: Bearer xxx` 里，浏览器不会自动构造这个头，所以跨域请求无法伪造。因此可以安全地禁用 CSRF。

---

## 50. AuthenticationEntryPoint — JwtAuthenticationEntryPoint.java

```java
// 当请求未认证（没有有效 token）时，返回统一的 JSON 错误，而不是 Spring Security 默认的 403 页面
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setContentType("application/json;charset=utf-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);  // 设置 HTTP 状态码 401

        Result<?> result = Result.unauthorized("未登录或token无效");
        response.getWriter().write(objectMapper.writeValueAsString(result));
        // 写入 JSON：{"code":401, "message":"未登录或token无效", "data":null}
    }
}
```

---

## 51. Spring 核心注解

| 注解 | 作用位置 | 核心功能 | 类比理解 |
|---|---|---|---|
| `@Configuration` | 类 | 标记配置类，Spring 读取里面的 `@Bean` | 相当于 Spring 的配置文件 |
| `@Bean` | 方法 | 将方法返回的对象交给 Spring 管理 | 造一个对象，放进容器 |
| `@Component` | 类 | 通用组件，注册为 Bean | 告诉 Spring：这个类你帮我管 |
| `@Service` | 类 | 业务层专用，本质 = `@Component` | 标记业务逻辑类 |
| `@RestController` | 类 | 控制层专用（`@Controller` + `@ResponseBody`） | 标记接口控制器，返回值自动转 JSON |
| `@Autowired` | 字段/构造器 | 从 Spring 容器自动取对应 Bean | 自动注入，不用 new |
| `@RequiredArgsConstructor` | 类 | Lombok 注解，为所有 `final` 字段生成构造器 | 省掉写构造器的功夫 |
| `@SpringBootApplication` | 启动类 | 组合注解（自动配置 + 包扫描 + SpringBoot） | 项目入口 |
| `@Transactional` | 方法/类 | 声明式事务管理 | 方法内的操作要么全成功要么全回滚 |

---

## 52. 登录流程解析

```mermaid
sequenceDiagram
participant 前端
participant 后端
participant 数据库
前端->>后端: POST /api/auth/login (用户名+密码)
后端->>后端: 参数校验 (@Valid)
alt 校验失败
    后端-->>前端: 400 (参数错误)
else 校验通过
    后端->>数据库: findByUsername(用户名)
    alt 用户不存在
        后端-->>前端: 400 (用户名或密码错误)
    else 用户存在
        数据库-->>后端: 返回用户信息（含 BCrypt 哈希密码）
        后端->>后端: passwordEncoder.matches(明文, 哈希)
        alt 密码错误
            后端-->>前端: 400 (用户名或密码错误)
        else 密码正确
            后端->>后端: jwtUtil.generateToken(user)
            后端-->>前端: 200 + { token, user }
            前端->>前端: authStore.login(token, user)
            前端->>前端: router.push(目标页)
        end
    end
end
```

---

## 53. 常见登录错误排查

> **1. 网络错误**

```mermaid
flowchart TD
    A[收到'网络错误'提示] --> B[打开 F12 → Network 标签]
    B --> C{请求出现在 Network 列表?}
    C -- 否 --> D[请求根本没发出去]
    D --> E[检查 Console 有无 JS 报错]
    E --> F{有跨域 CORS 报错?}
    F -- 是 --> G[后端 CORS 配置有问题<br>检查 SecurityConfig]
    F -- 否 --> H[前端代码变量未定义等]
    C -- 是 --> I[点击该请求查看详情]
    I --> J{Status Code?}
    J -- 0 / pending --> K[请求没到达服务器]
    K --> L{URL 正确?} --> M[修正 baseURL 或路径]
    L -- 是 --> N[后端没启动或端口不对]
    J -- 4xx --> O[客户端错误]
    O --> P{看 Response body}
    P -- 有 message --> Q[按提示修复]
    P -- 空 body --> R[框架层拦截，检查 SecurityConfig]
    J -- 5xx --> S[服务端异常 → 看后端控制台堆栈]
    J -- 2xx --> T[非网络错误 → 检查响应拦截器逻辑]
```

> **2. 刷新后不显示昵称也不显示登录按钮（已修复）**

```mermaid
flowchart LR
A[页面刷新] --> B[Pinia 数据丢失]
B --> C[从 localStorage 恢复 token]
C --> D[同时恢复 user 对象]
D --> E[UserLayout 正常显示昵称或登录按钮]
```

**修复方式**（目前已经修复）：
- `token.ts` 里增加 `setUser()/getUser()`，把用户信息也存到 localStorage
- `stores/auth.ts` 初始化时 `user = ref<UserInfo | null>(getUser())` 恢复
- 刷新后页面直接从 localStorage 拿到用户信息

---

## 54. 什么是 Bean

> Spring 容器相当于一个**对象仓库**。没有 Spring 时，你需要什么对象就自己 `new`，对象一多，依赖关系要自己维护，很麻烦。
>
> **Bean** 就是放在 Spring 容器里的对象。你告诉 Spring "帮我管好这些类"，Spring 启动时会自动：
>
> 1. 扫描所有 `@Service`、`@Controller`、`@Component` 等注解
> 2. 实例化这些类（也就是 new）
> 3. 放进容器（一个 `Map<名称, 对象>`）
> 4. 看到谁需要依赖，自动从容器里取出来注入
>
> 这个过程叫 **IoC（控制反转）**——创建对象的控制权从你手里反转给了 Spring。

---

## 55. 浏览器请求 `/posters/15.jpg` 的完整流程

```mermaid
sequenceDiagram
    participant 浏览器
    participant Vite开发服务器
    participant 后端
    participant 文件系统

    浏览器->>Vite: GET /posters/15.jpg
    Note over Vite: vite.config.ts 有代理规则<br>/posters → localhost:8080
    Vite->>后端: 转发请求到 :8080/posters/15.jpg
    Note over 后端: SecurityConfig<br>.requestMatchers("/posters/**").permitAll()
    后端->>文件系统: 读取 static/posters/15.jpg
    文件系统-->>后端: 返回图片二进制数据
    后端-->>Vite: 返回图片响应
    Vite-->>浏览器: 返回图片
    Note over 浏览器: 前端渲染图片
```

**涉及的文件**：

| 环节 | 文件 | 作用 |
|------|------|------|
| 海报文件存储 | `backend/.../static/posters/15.jpg` | 物理文件 |
| 数据库存路径 | `movie.poster_url = "/posters/15.jpg"` | 存相对路径，不存完整 URL |
| 前端显示 | `<img :src="movie.posterUrl" />` | 浏览器请求 `/posters/15.jpg` |
| 开发代理 | `vite.config.ts` proxy `/posters` → `:8080` | 开发时转发到后端 |
| 后端放行 | `SecurityConfig` 加 `.requestMatchers("/posters/**").permitAll()` | 允许未登录访问海报 |

> **生产环境**：部署时 Nginx 可以直接配置 `/posters/` 指向海报目录，不经 Java 后端，性能更好。

---

## 56. Module 4 通用问题排查

### 1. 海报不显示

| 排查步骤 | 方法 |
|----------|------|
| 1. 文件存在？ | 检查 `backend/src/main/resources/static/posters/` 下是否有对应文件 |
| 2. 数据库路径正确？ | `poster_url` 应该是 `/posters/15.jpg` 格式 |
| 3. 后端放行？ | `SecurityConfig` 有没有 `.requestMatchers("/posters/**").permitAll()` |
| 4. Vite 代理？ | `vite.config.ts` 有没有 proxy `/posters` → `localhost:8080` |
| 5. F12 → Network | 点击请求看响应状态码（404 / 403 / 200） |

### 2. 搜索 / 筛选 / 分页不工作

| 症状 | 可能原因 |
|------|---------|
| 搜索没结果 | keyword 没传递 → 检查 `fetchMovies()` 中 `.trim()` 后的条件判断 |
| 分页跳到第 1 页 | `onPageChange` 没传新页码 → 检查 `v-model:current-page` |
| 分类切换没刷新 | `activeGenre` 改变后有没有调用 `fetchMovies()` |

### 3. 详情页返回 401

详情接口 `/api/movies/{id}` 不在 SecurityConfig 白名单中（只有 `/api/movies` 和 `/api/movies/top` 是公开的），需要登录才能访问。前端会通过 Axios 拦截器自动带 token，如果仍然 401，检查 token 是否有效或过期。

---

# 管理端模块

---

## 57. 影厅管理 — 后端（Hall）

影厅管理是管理后台第一个完成的 CRUD 模块，包含实体 / DTO / Repository / Service / Controller 五层。

### 数据库表

```sql
hall
├── id         BIGINT    PRIMARY KEY  AUTO_INCREMENT
├── name       VARCHAR(50)  NOT NULL    -- 影厅名称
├── rows       INT          NOT NULL    -- 行数
├── cols       INT          NOT NULL    -- 列数
├── seat_map   TEXT                     -- 座位图 JSON（预留）
├── status     VARCHAR(20)  NOT NULL    -- ENABLED / DISABLED
├── create_time DATETIME
└── update_time DATETIME
```

### 五层结构

| 层次 | 类 | 职责 |
|------|----|------|
| **Entity** | `Hall.java` | 映射 hall 表，含 `toDTO()` 方法 |
| **Request DTO** | `HallRequest.java` | 接收前端请求参数（name, rows, cols, seatMap, status） |
| **Response DTO** | `HallDTO.java` | 定义 API 返回格式 |
| **Repository** | `HallRepository.java` | JPA 自动生成基础 CRUD |
| **Service** | `HallService.java` | CRUD 业务逻辑 + 自动生成座位 |
| **Controller** | `HallController.java` | 5 个 REST 端点 |

### 关键设计：建影厅时自动生成座位

```java
// HallService.create() 末尾：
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

> **`rows` 和 `cols` 为什么独立存储而不从 seatMap 解析？** 列表查询时不需要解析 JSON。`seatMap` 描述座位布局细节（走道/缺角/情侣座），当前阶段允许 null，只需 rows/cols 就能生成规格化座位网格。

### 关键设计决策：Request DTO 中数值字段用基本类型

```java
// ✅ 正确做法：用 int + @Min(1)，无编译器警告
@Min(value = 1, message = "行数不能为空")
private int rows;

// ❌ 避免：用 Integer + @NotNull，部分编译器会报 @NonNull 相关警告
@NotNull(message = "行数不能为空")
private Integer rows;
```

**原因**：JPA Repository 的方法声明了 `@NonNull`（参数不允许 null），但 Lombok 生成的 getter 没有标 `@NonNull`。用 `int` 基本类型从源头消除了 null 可能性，消除编译器警告。

### Controller — 5 个标准端点

```java
@RestController
@RequestMapping("/api/admin/halls")
public class HallController {

    @GetMapping              → list   → GET    /api/admin/halls
    @GetMapping("/{id}")     → get    → GET    /api/admin/halls/{id}
    @PostMapping             → create → POST   /api/admin/halls
    @PutMapping("/{id}")     → update → PUT    /api/admin/halls/{id}
    @DeleteMapping("/{id}")  → delete → DELETE /api/admin/halls/{id}
}
```

```mermaid
sequenceDiagram
    participant 前端 as 前端管理页
    participant HallController
    participant HallService
    participant HallRepository
    participant DB as SQLite
    
    前端->>HallController: GET /api/admin/halls
    HallController->>HallService: listAll()
    HallService->>HallRepository: findAll()
    HallRepository-->>HallService: List<Hall>
    HallService->>HallService: stream().map(Hall::toDTO)
    HallService-->>HallController: List<HallDTO>
    HallController-->>前端: Result.success(list)
    
    前端->>HallController: POST /api/admin/halls (JSON body)
    HallController->>HallService: create(HallRequest)
    HallService->>HallService: new Hall() + set 字段
    HallService->>HallRepository: save(hall)
    HallRepository-->>HallService: Hall (含 id)
    HallService->>HallService: hall.toDTO()
    HallService-->>HallController: HallDTO
    HallController-->>前端: Result.success(dto)
```

> **`repository.save(hall)` 做了什么？** 不只是 INSERT——JPA 的 `save()` 在 INSERT 之后，把数据库自增的 id 和 `@PrePersist` 中设置的时间戳**写回传入的 entity 对象**。所以调用 `save()` 之后，可以直接从 `hall.getId()` 拿到自增 id，从 `hall.getCreateTime()` 拿到时间，无需再查一次。

---

## 58. 影厅管理 — 前端

### API 封装 — api/admin/hall.ts

```ts
export interface HallData {
  id?: number; name: string; rows: number; cols: number;
  seatMap?: string; status?: string; createTime?: string;
}

export const getHallList = () => request.get("/admin/halls")
export const getHallById = (id: number) => request.get(`/admin/halls/${id}`)
export const createHall = (data) => request.post("/admin/halls", data)
export const updateHall = (id, data) => request.put(`/admin/halls/${id}`, data)
export const deleteHall = (id) => request.delete(`/admin/halls/${id}`)
```

> **为什么 create/update 返回 DTO 而不只是成功状态？** 前端新增一条记录后，需要立即拿到后端生成的 id 和 createTime，才能更新页面表格。如果只返回 "成功"，前端还得再调一次 GET 去查新记录。

### 页面组件 — HallManage.vue

```mermaid
flowchart TD
    A[进入影厅管理] --> B[onMounted → fetchList]
    B --> C[GET /admin/halls → 表格渲染]
    D[点新增影厅] --> E[打开 dialog<br>表单清空]
    F[点编辑] --> G[打开 dialog<br>表单回填]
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

```vue
const dialogVisible = ref(false)
const isEdit = ref(false)
const form = reactive({ name: '', rows: 10, cols: 10, seatMap: '', status: 'ENABLED' })

function openDialog(row?: HallData) {
  if (row) {
    // 编辑模式：回填选中的行数据
    isEdit.value = true
    Object.assign(form, row)     // 把 row 的字段复制到 form
  } else {
    // 新增模式：清空表单，使用默认值
    isEdit.value = false
    Object.assign(form, { name: '', rows: 10, cols: 10, seatMap: '', status: 'ENABLED' })
  }
  dialogVisible.value = true
}
```

> **`openDialog(row)` 的设计**：新增和编辑共用一个弹窗，通过 `isEdit` 区分模式。编辑时 `Object.assign(form, row)` 把选中行的所有字段复制到 `form`，表单自动显示原有数据；新增时清空为默认值。`row` 参数前面加 `?` 表示可选，不传参就是新增模式。

**el-input-number 的使用**：

```vue
<el-form-item label="行数" required>
  <el-input-number v-model="form.rows" :min="1" :max="50" />
</el-form-item>
<el-form-item label="列数" required>
  <el-input-number v-model="form.cols" :min="1" :max="50" />
</el-form-item>
```

`el-input-number` vs `el-input` 的对比：

| 特性 | `el-input-number` | `el-input type="number"` |
|------|-------------------|--------------------------|
| 值范围 | `:min` / `:max` 内置 | 需手动 `@change` 校验 |
| 步进按钮 | 自带 +/- 按钮 | 无 |
| v-model 类型 | `number` | `string`（需 `.number` 修饰符） |
| 空值处理 | 自动 clamp 到合法范围 | 可能产生 NaN 或空字符串 |

---

## 59. 排片管理 — 后端（Showtime）

排片模块的核心挑战是**关联查询**——Showtime 本身只存 movieId 和 hallId，但 API 返回时需要附带电影名称和影厅名称。

### 数据库表

```sql
showtime
├── id          BIGINT    PRIMARY KEY  AUTO_INCREMENT
├── movie_id    BIGINT    NOT NULL    -- 对应 movie.id
├── hall_id     BIGINT    NOT NULL    -- 对应 hall.id
├── show_date   VARCHAR(20) NOT NULL  -- "2026-06-15"
├── show_time   VARCHAR(10) NOT NULL  -- "14:30"
├── price       DOUBLE      NOT NULL
├── status      VARCHAR(20) NOT NULL  -- SHOWING / ENDED / CANCELLED
├── create_time DATETIME
└── update_time DATETIME
```

### Entity — 不设 JPA 外键关联

Showtime 实体字段：`id`, `movieId`, `hallId`（均存 ID，不设 `@ManyToOne`）, `showDate`, `showTime`, `price`, `status`, 时间戳。

**为什么不用 JPA 外键（`@ManyToOne`）而是手动关联？**

| 方案 | 优点 | 缺点 |
|------|------|------|
| JPA 外键 `@ManyToOne` | 查询时自动 JOIN，代码少 | ① 每次查 Showtime 都会 JOIN 查询 Movie 和 Hall，无法懒加载控制 ② 实体间耦合高 ③ SQLite 外键支持不完善 |
| **手动 ID + Service 层关联** ✅ | ① 按需关联，只查需要的表 ② 实体独立，表结构清晰 ③ 不依赖数据库外键约束 | 代码多几行（手动 map） |

### attachNames — Service 层的关联查询

```java
@Service
public class ShowtimeService {
    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;
    private final HallRepository hallRepository;

    public List<ShowtimeDTO> listAll(String date) {
        List<Showtime> list;
        if (date != null && !date.isBlank()) {
            list = showtimeRepository.findByShowDateOrderByShowTime(date);
        } else {
            list = showtimeRepository.findAllByOrderByShowDateDescShowTimeDesc();
        }
        return list.stream().map(this::attachNames).toList();
    }

    // 核心关联方法：把 movieId → movieTitle，hallId → hallName
    private ShowtimeDTO attachNames(Showtime showtime) {
        ShowtimeDTO dto = showtime.toDTO();
        movieRepository.findById(showtime.getMovieId())
                .ifPresent(movie -> dto.setMovieTitle(movie.getTitle()));
        hallRepository.findById(showtime.getHallId())
                .ifPresent(hall -> dto.setHallName(hall.getName()));
        return dto;
    }
}
```

### DTO 设计（冗余字段）

```java
@Data
public class ShowtimeDTO {
    private Long id;
    private Long movieId;
    private Long hallId;
    private String showDate;
    private String showTime;
    private Double price;
    private String status;
    private LocalDateTime createTime;

    // 关联查询填充的额外字段（Showtime 表中没有）
    private String movieTitle;   // attachNames 填充
    private String hallName;     // attachNames 填充
}
```

> **ShowtimeDTO 同时包含 movieId（原字段）和 movieTitle（关联字段）**：id 用于表单提交（知道选了哪个电影），title 用于列表显示（不用再调一次接口）。两个都是前端需要的。

### Repository — 日期排序查询

```java
public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {
    // 按日期查询，并按时间排序
    List<Showtime> findByShowDateOrderByShowTime(String showDate);

    // 全部查询，按日期+时间降序（最新在前）
    List<Showtime> findAllByOrderByShowDateDescShowTimeDesc();
}
```

---

## 60. 排片管理 — 前端

### API 封装 — api/admin/showtime.ts

```ts
export interface ShowtimeData {
  id?: number; movieId: number; hallId: number;
  showDate: string; showTime: string; price: number;
  status?: string; movieTitle?: string; hallName?: string;
}

// 列表支持可选日期筛选
export const getShowtimeList = (date?: string) =>
  request.get("/admin/showtimes", { params: date ? { date } : undefined })
```

### 页面组件 — ShowtimeManage.vue

```mermaid
flowchart TD
    A[进入排片管理] --> B[onMounted → fetchList + loadOptions]
    B --> C[并行请求: getShowtimeList + getHallList + getMovies]
    C --> D[表格渲染 + 下拉选项缓存]
    
    E[日期筛选] --> F[el-date-picker @change → fetchList]
    
    G[新增/编辑] --> H[打开 dialog]
    H --> I[电影: el-select filterable]
    H --> J[影厅: el-select]
    H --> K[日期: el-date-picker]
    H --> L[时间: el-time-picker]
    H --> M[票价: el-input-number]
    I & J & K & L & M --> N[保存 → handleSave]
    N --> O[校验全部字段非空]
    O --> P[createShowtime / updateShowtime]
    P --> Q[关闭 dialog → fetchList 刷新]
```

**复杂表单组件组合**：

```vue
<!-- 电影选择：filterable 支持搜索 -->
<el-select v-model="form.movieId" placeholder="请选择电影" filterable>
  <el-option v-for="m in movieOptions" :key="m.id" :label="m.title" :value="m.id" />
</el-select>

<!-- 日期选择：value-format 控制 v-model 格式 -->
<el-date-picker v-model="form.showDate" type="date" placeholder="选择日期"
  value-format="YYYY-MM-DD" />

<!-- 时间选择 -->
<el-time-picker v-model="form.showTime" placeholder="选择时间"
  format="HH:mm" value-format="HH:mm" />

<!-- 票价：精确到分 -->
<el-input-number v-model="form.price" :min="1" :precision="2" :step="5" />
```

**`filterable` 属性的作用**：当电影列表很长时，用户可以在下拉框中输入关键词实时过滤选项，而不需要手动滚动寻找。

**`format` vs `value-format` 的区别**：

| 属性 | 作用 | 示例 |
|------|------|------|
| `format` | **显示**格式（用户看到的） | `HH:mm` → 显示 "14:30" |
| `value-format` | **v-model** 绑定格式 | `YYYY-MM-DD` → `showDate = "2026-06-15"` |

---

## 61. 通用设计原则与规范

### Entity 统一实现 `toDTO()`

所有 Entity 类都包含 `toDTO()` 方法，将自身转换为对应的 Response DTO，转换逻辑集中在 Entity 内部：

```java
// ✅ 在 Entity 中定义转换方法
public class Hall { public HallDTO toDTO() { ... } }
public class Showtime { public ShowtimeDTO toDTO() { ... } }

// Service 中使用方法引用
list.stream().map(Hall::toDTO).toList()
```

### 方法命名规范

| 方法 | 命名 | 不使用 |
|------|------|--------|
| 查单条 | `getById(long id)` | ~~getHallById~~ / ~~getShowtimeById~~ |
| 查全部 | `listAll()` | ~~getHallList~~ |
| 创建 | `create(XxxRequest req)` | ~~addHall~~ / ~~newHall~~ |
| 修改 | `update(long id, XxxRequest req)` | ~~editHall~~ |
| 删除 | `delete(long id)` | ~~removeHall~~ / ~~delHall~~ |

**原则**：方法名不加实体名前缀，因为类名已经表明了主体（`hallService.getById()` 而不是 `hallService.getHallById()`）。

### Request DTO 校验规则汇总

| 字段类型 | 推荐写法 | 说明 |
|----------|---------|------|
| 必填数值 | `int` + `@Min(1)` | 消除 `@NonNull` 编译器警告 |
| 可选数值 | `Integer` | 允许 null |
| 必填字符串 | `@NotBlank` | 空格也算空 |
| 必填小数 | `@NotNull Double` | 基本类型 `double` 无 null 表示 |
| 可选字段 | 不加校验注解 | 前端可能不传 |

### 关联查询策略

| 策略 | 适用场景 | 优点 | 缺点 |
|------|---------|------|------|
| JPA 外键 (`@ManyToOne`) | 强关联，经常一起查 | 代码少，自动 JOIN | 耦合高，SQLite 不友好 |
| 手动 ID + Service 关联 | 弱关联，偶尔需要查名称 | 灵活，按需查询 | 代码多几行 |
| 数据库视图 / 原生 JOIN | 复杂统计查询 | 性能最优 | 不可移植，ORM 特性用不上 |

本项目排片模块选择**手动 ID + Service 关联**，因为 `movieId`→`movieTitle` 的查询是一次性的（存到 DTO 后不再需要），不需要每次都 JOIN。

---

## 62. 管理端权限控制

### 后端 — SecurityConfig

```java
.authorizeHttpRequests(auth -> auth
    .requestMatchers("/api/auth/**").permitAll()
    .requestMatchers(HttpMethod.GET, "/api/movies", "/api/movies/top").permitAll()
    .requestMatchers("/posters/**").permitAll()
    .requestMatchers("/api/admin/**").hasRole("ADMIN")  // ← 新增
    .anyRequest().authenticated()
)
```

**`.hasRole("ADMIN")` 的作用**：JwtAuthFilter 解析 token 中的 `role` 字段 → 权限列表含 `ROLE_ADMIN`/`ROLE_USER` → `.hasRole("ADMIN")` （等价 `.hasAuthority("ROLE_ADMIN")`）→ 非 ADMIN 返回 403。

### 前端 — 登录重定向

```ts
// Login.vue 中根据角色跳转
if (user.role === "ADMIN") {
  router.push("/admin");
} else {
  router.push("/");
}
```

---

## 63. 管理端 E2E 测试（Python Playwright）

### 测试目录结构

```
tests/
├── conftest.py               # 共享 fixtures
├── pytest.ini                # pytest 配置
├── test_admin_login.py       # 登录/退出测试
├── test_hall_manage.py       # 影厅 CRUD 测试
└── test_showtime_manage.py   # 排片 CRUD 测试
```

### conftest.py 设计

```python
@pytest.fixture(scope="session")
def browser(playwright):
    # 使用系统安装的 Edge 浏览器
    browser = playwright.chromium.launch(
        channel="msedge",     # 使用系统 Edge
        headless=False,       # 有头模式，可以看到操作过程
        slow_mo=300,          # 每次操作后停顿 300ms
    )
    yield browser
    browser.close()

@pytest.fixture(scope="function")
def admin_page(page) -> Page:
    """已登录管理后台的页面"""
    page.goto("http://localhost:5173/login")
    page.fill('input[placeholder="用户名"]', "admin")
    page.fill('input[placeholder="密码"]', "123456")
    page.click('button:has-text("登录")')
    page.wait_for_url("**/admin/**", timeout=10000)
    return page
```

### 测试用例一览

| 文件 | 用例 | 测试内容 |
|------|------|---------|
| `test_admin_login.py` | `test_login_success` | 正常登录 → 跳管理后台 |
| | `test_login_wrong_password` | 错误密码 → 停留在登录页 |
| | `test_logout_from_sidebar` | 点退出 → 回到登录页 |
| `test_hall_manage.py` | `test_hall_list_shows_table` | 表格正常加载 |
| | `test_create_hall` | 新增影厅 → 表格显示 |
| | `test_edit_hall` | 编辑名称 → 表格更新 |
| | `test_delete_hall` | 删除 → 确认 → 记录消失 |
| `test_showtime_manage.py` | `test_showtime_list_shows_table` | 表格正常加载 |
| | `test_create_showtime` | JS 设表单值 → 保存成功 |

### 运行方式

```bash
# 终端 1：启动后端
cd backend && mvn spring-boot:run

# 终端 2：启动前端
cd frontend && pnpm dev

# 终端 3：运行测试
cd tests && pytest          # 全部测试
cd tests && pytest -v       # 详细输出
cd tests && pytest test_hall_manage.py  # 单个文件
```

---

# 模块 7：可视化选座

---

## 64. 可视化选座 — 整体流程

可视化选座是模块 7 的核心功能，用户操作链如下：

```mermaid
flowchart LR
    A[详情页 购票按钮] --> B[场次弹窗]
    B --> C[座位弹窗 SeatDialog]
    C --> D[SeatMap 选座]
    D --> E[确认选定 → createOrder]
    E --> F[跳转 PaymentPage]
```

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
    D->>S: 打开座位弹窗 showtimeId
    S->>API: GET /api/showtimes/{id}/seats
    API-->>S: 座位图 Seats
    U->>S: 点击座位 选中
    U->>S: 确认选座
    S->>API: POST /api/orders/create（原子锁定 + 创建订单）
    API-->>S: OrderDTO
    S-->>D: emit order-created
    D->>API: 前端跳转 /payment/:id
```

> **模块 7 到模块 8 的关键转变**：旧版 SeatDialog 包含锁定 + 倒计时 + 支付完整流程。重构后 SeatDialog 只负责选座 + 创建订单，支付逻辑移交到独立的 PaymentPage。座位锁定在 `createOrder` 的 `@Transactional` 中原子完成。

---

## 65. 可视化选座 — 后端改动

### 65.1 座位状态机核心实体（ShowSeat）

```java
@Entity
@Table(name = "show_seat")
public class ShowSeat {
    private Long id;
    private Long showtimeId;
    private Long seatId;
    private String status;         // AVAILABLE | LOCKED | SOLD
    private LocalDateTime lockedAt;  // 锁定时间（定时清理用）
    private Long lockedBy;         // 锁定用户 ID
}
```

```mermaid
flowchart LR
    A[AVAILABLE] -->|batchLockAvailable| B[LOCKED]
    B -->|batchMarkSold| C[SOLD]
    B -->|batchReleaseExpired/定时30s| A
    C -->|batchReleaseSold/管理员退款| A
```

**为什么淘汰 `@Version` 乐观锁？**

原始方案：`读 version → 判断 → UPDATE WHERE version=旧值` —— read-then-write 有 TOCTOU 漏洞。

替换方案：`UPDATE ... WHERE status='AVAILABLE'` —— 一次 SQL 完成判断+写入，数据库行级锁保证原子性。

### 65.2 ShowSeatRepository — 6 个原子操作

```java
// 批量锁定：只在所有座位为 AVAILABLE 时锁定
@Modifying
@Query("UPDATE ShowSeat s SET s.status = 'LOCKED', s.lockedAt = :now, s.lockedBy = :userId "
     + "WHERE s.showtimeId = :showtimeId AND s.seatId IN :seatIds AND s.status = 'AVAILABLE'")
int batchLockAvailable(...);

// 批量确认支付：原子地将一批座位从 LOCKED 改为 SOLD
@Modifying
@Query("UPDATE ShowSeat s SET s.status = 'SOLD', s.lockedAt = NULL, s.lockedBy = NULL "
     + "WHERE s.showtimeId = :showtimeId AND s.seatId IN :seatIds "
     + "AND s.status = 'LOCKED' AND s.lockedBy = :userId")
int batchMarkSold(...);

// 批量释放已售座位（管理员退款）
@Modifying
@Query("UPDATE ShowSeat s SET s.status = 'AVAILABLE' "
     + "WHERE s.showtimeId = :showtimeId AND s.seatId IN :seatIds AND s.status = 'SOLD'")
int batchReleaseSold(...);

// 批量释放超时锁定座位
@Modifying
@Query("UPDATE ShowSeat s SET s.status = 'AVAILABLE', s.lockedAt = NULL, s.lockedBy = NULL "
     + "WHERE s.status = 'LOCKED' AND s.lockedAt < :time")
int batchReleaseExpired(LocalDateTime time);

// 查询所有过期锁定座位的 ID
@Query("SELECT s.id FROM ShowSeat s WHERE s.status = 'LOCKED' AND s.lockedAt < :time")
List<Long> findExpiredShowSeatIds(LocalDateTime time);
```

> **核心设计**：所有座位状态变更都用原子 UPDATE + WHERE 条件，取代旧的读-判断-写模式。`@Version` 乐观锁已移除，`version` 字段从数据库删除。

### 65.3 SeatService

```java
@Transactional
public LocalDateTime lockSeats(Long showtimeId, List<Long> seatIds, Long userId) {
    List<ShowSeat> showSeats = showSeatRepository
        .findByShowtimeIdAndSeatIdIn(showtimeId, seatIds);

    for (ShowSeat showSeat : showSeats) {
        if (!"AVAILABLE".equals(showSeat.getStatus())) {
            String label = labelOf(showSeat.getSeatId());
            throw new IllegalArgumentException("座位 " + label + " 不可选");
        }
        showSeat.setStatus("LOCKED");
        showSeat.setLockedAt(LocalDateTime.now());
        showSeat.setLockedBy(userId);
    }
    showSeatRepository.saveAll(showSeats);
    return LocalDateTime.now().plusMinutes(LOCK_DURATION_MINUTES);
}
```

**设计要点**：
- 线性流程：查座位 → 逐个检查 → 不可选抛异常 → 锁定 → 返回到期时间
- `saveAll(Objects.requireNonNull(...))` 消除 Eclipse Null type safety 警告

### 65.4 定时清理任务

```java
@Component
@Slf4j
public class SeatLockCleanupTask {
    @Scheduled(fixedRate = 30000)  // 每 30 秒
    public void cleanup() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(10);
        // 步骤 1：释放超时 LOCKED 座位 → AVAILABLE
        int released = showSeatRepository.batchReleaseExpired(threshold);
        if (released > 0) log.info("释放了 {} 个超时锁定的座位", released);
        // 步骤 2：取消超时 PENDING 订单 + 删除关联 order_item
        orderService.cancelExpiredOrders();
    }
}
```

### 65.5 HallService 自动生成座位

**背景**：之前建影厅只保存了 hall 表的 rows/cols 元数据，`seat` 表一条记录都没有。选座时无法创建 ShowSeat。

**修复**：在 `HallService.create()` 末尾自动生成 seat 记录（行标 A-Z，列标 1-99）。

### 65.6 SecurityConfig 收紧

| 改变 | 旧 | 新 |
|------|----|----|
| `/api/movies/**` | 全部公开 | 仅 `/api/movies` 和 `/api/movies/top` 公开 |
| 电影详情 | 无需登录 | 需登录 |

---

## 66. 可视化选座 — 前端组件

### 66.1 seat.ts — 选座 API 模块

```ts
export interface SeatDTO {
    showSeatId: number;
    seatId: number;
    rowLabel: string;      // "A"
    colLabel: string;      // "1"
    type: string;          // "NORMAL"
    status: string;        // "AVAILABLE" | "LOCKED" | "SOLD"
}

export const getSeatMap = (showtimeId: number) =>
    request.get(`/showtimes/${showtimeId}/seats`);

export const lockSeats = (showtimeId: number, seatIds: number[]) =>
    request.post(`/seats/lock`, { showtimeId, seatIds });

export const releaseSeats = (showtimeId: number, seatIds: number[]) =>
    request.post(`/seats/release`, { showtimeId, seatIds });
```

> `lockSeats` / `releaseSeats` 当前不再被任何组件引用（SeatDialog 改为 `createOrder` 直接提交），可作清理候选。

### 66.2 SeatMap.vue — 座位图组件

**Props / Emits**：

```ts
const props = defineProps<{
    seats: SeatDTO[];
    selectedIds: number[];
}>();
const emit = defineEmits<{
    (e: "update:selectedIds", ids: number[]): void;
}>();
```

**核心逻辑**：

```ts
function seatClass(seat: SeatDTO) {
    if (props.selectedIds.includes(seat.seatId)) return "selected";
    if (seat.status !== "AVAILABLE") return "sold";
    return "available";
}

function toggleSeat(seat: SeatDTO) {
    if (seat.status !== "AVAILABLE") return;
    const ids = [...props.selectedIds];
    const idx = ids.indexOf(seat.seatId);
    if (idx >= 0) ids.splice(idx, 1);
    else ids.push(seat.seatId);
    emit("update:selectedIds", ids);
}
```

**座位颜色映射**：

| 状态 | CSS class | 颜色 |
|------|-----------|------|
| 可选 | `.available` | 白色背景 + 灰色边框 |
| 已选 | `.selected` | 黄色 |
| 已售/已锁 | `.sold` | 灰色 |

> **为什么 LOCKED 和 SOLD 不分颜色？** 用户只需要知道"哪些能选、哪些不能选"，灰色统一表示不可选就够了，区分已锁和已售对用户无意义，图例也只保留「可选」「已选」「已售」三项。

### 66.3 SeatDialog.vue — 弹窗式选座（简化版）

旧版 SeatDialog 包含锁定+倒计时+支付完整流程。新版只负责选座+创建订单：

```mermaid
flowchart TD
    A[弹窗打开] --> B[fetch getSeatMap]
    B --> C[渲染 SeatMap]
    C --> D{用户操作}
    D -- 点击座位 --> E[toggle 选中]
    D -- 确认选座 --> F[POST /api/orders/create]
    F -- 成功 --> G[emit order-created 关闭弹窗]
    F -- 失败 --> H[ElMessage 提示]
```

```ts
async function handleCreateOrder() {
    if (!selectedIds.value.length) return;
    creating.value = true;
    try {
        const res = await createOrder(props.showtimeId, selectedIds.value);
        ElMessage.success("订单已创建，请尽快完成支付");
        emit("order-created", res.data.data);
        emit("update:visible", false);
    } catch (err: any) {
        ElMessage.error(err.response?.data?.message || "创建订单失败，请重试");
    } finally { creating.value = false; }
}
```

> **子组件怎么通知父组件更新的**：Vue 的组件通信规矩是 **props 向下流，events 向上流**。SeatMap 和父组件 SeatDialog 之间用 `v-model` 简写模式（`:selected-ids` + `@update:selected-ids`）。SeatDialog 和父组件 MovieDetail 之间用 `emit("order-created", order)`。

---

## 67. 可视化选座 — 开发中的问题与修复

### 67.1 500 内部错误

**表现**：点击电影详情报 500。

**根因**：后端进程是旧代码，文件保存后忘了重启。没有 DevTools，保存 ≠ 生效。

**修复**：杀掉旧进程，重新启动。

> **教训**：后端改动后先确认进程是否重启了，再怀疑代码逻辑。

### 67.2 购票按钮不见了

**表现**：详情页能打开但没有购票入口。

**根因**：新设计直接显示场次列表替换了独立按钮，但用户期望保持原来的大按钮样式。

**修复**：恢复大按钮「🎫 选座购票」，点击先弹场次选择弹窗，再弹选座弹窗。

### 67.3 座位数据为空

**表现**：选择场次后座位图为空。

**根因**：影厅有 hall 记录但 `seat` 表一条记录都没有。`HallService.create()` 只保存了 hall 元数据，没有生成具体座位。

**修复**：`HallService.create()` 建影厅时自动生成 seat 记录。

### 67.4 独立页面 vs 弹窗

**需求变化**：场次选择和座位选择不应跳转独立页面，应该在详情页内以弹窗形式完成。

**改动**：
- 新建 `SeatDialog.vue` 弹窗组件
- MovieDetail.vue 增加两个弹窗：场次选择弹窗 + 座位选择弹窗
- 删除 `ShowtimeSelection.vue`、`SeatSelection.vue` 和对应路由

---

## 68. 模块 7 最终状态

| 组件 | 状态 | 说明 |
|------|------|------|
| 后端 SeatService | ✅ 简化 | 删除懒清理，保留定时任务 |
| 后端 HallService | ✅ 增强 | 新建影厅自动生成座位 |
| 后端 SecurityConfig | ✅ 收紧 | 详情/场次需登录 |
| ShowSeatRepository | ✅ 批量原子操作 | 6 个原子 UPDATE 方法，淘汰 @Version |
| SeatMap.vue | ✅ 完成 | 三色状态 + 图例 |
| SeatDialog.vue | ✅ 简化 | 选座→createOrder→emit，不含支付 |
| MovieDetail.vue | ✅ 重写 | 大按钮 + 弹窗链 |
| seat.ts API | ⚠️ 有死代码 | lockSeats/releaseSeats 未被引用 |
| 路由 | ✅ 清理 | 删除了独立页路由，新增 /payment/:id /profile |

---

# 模块 8：订单 + 模拟支付 + 退款审批

---

## 69. 订单模块整体流程

### 69.1 双状态机耦合图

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
    end

    S2 --- O1
    S3 --- O2
    S3 --- O3
```

**状态合法性矩阵**：

| 座位\订单 | PENDING | PAID | REFUNDING | CANCELLED |
|-----------|---------|------|-----------|-----------|
| AVAILABLE | ❌ | ❌ | ❌ | ✅ 取消释放 |
| LOCKED | ✅ 刚下单 | ❌ | ❌ | ❌ |
| SOLD | ❌ | ✅ 锁定座位 | ✅ 审核保留 | ❌ 退款释放 |

> **核心原则**：一个座位的 SOLD 状态必须且只能对应一个 PAID 或 REFUNDING 订单。REFUNDING 期间座位保持 SOLD，防止审批期间被二次预订导致数据不一致。

### 69.2 用户操作链

```mermaid
flowchart TD
    subgraph 选座下单
        A[选座确认] --> B[createOrder]
        B --> C[原子操作: batchLockAvailable + INSERT Order + INSERT OrderItem]
        C --> D[订单状态: PENDING + 座位 LOCKED]
    end

    subgraph 支付
        D --> E[POST /api/orders/{id}/pay]
        E --> F[Phase1: 校验 PENDING+未过期]
        F --> G[Phase2: mockPay sleep(2s)]
        G --> H[Phase3: confirmPayment @Transactional]
        H --> I{batchMarkSold 全成功?}
        I -- 是 --> J[markPaid → PAID + SOLD]
        I -- 否 --> K[补偿: batchReleaseSold + cancelPending + deleteOrderItem]
        J --> L[支付成功]
        K --> M[自动退款 + 订单 CANCELLED]
    end

    subgraph 退款
        J --> N[用户申请退款]
        N --> O[markRefunding: PAID→REFUNDING, 座位保持SOLD]
        O --> P{管理员审批}
        P -- 同意 --> Q[batchReleaseSold + cancelPaid → CANCELLED]
        P -- 拒绝 --> R[rejectRefund → 恢复 PAID]
    end
```

---

## 70. 后端 — 订单数据层

### 70.1 Order 实体

```java
@Table(name = "orders")
public class Order {
    private Long id;
    private String orderNo;     // "MS" + yyyyMMddHHmmss + 3位随机数
    private Long userId;
    private Long showtimeId;
    private Double totalPrice;
    private String status;      // PENDING → PAID → REFUNDING → CANCELLED
    private LocalDateTime paidAt;
    private String remark;      // 取消/退款原因
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
```

### 70.2 OrderItem 实体

```java
@Table(name = "order_item",
       uniqueConstraints = @UniqueConstraint(columnNames = "show_seat_id"))
public class OrderItem {
    private Long id;
    private Long orderId;
    private Long showSeatId;    // UNIQUE：一个座位只能出现在一个有效订单中
}
```

> **`show_seat_id` UNIQUE 约束**：确保同一个座位无法同时存在于两个未取消的订单中。订单取消时物理删除 OrderItem 记录，释放约束允许重新预订。

### 70.3 OrderRepository — 7 个原子 UPDATE

```java
// PENDING → PAID（支付成功确认）
int markPaid(Long id, LocalDateTime paidAt, LocalDateTime now);

// PENDING → CANCELLED（用户取消 / 超时）
int cancelPending(Long id, String remark, LocalDateTime now);

// PAID/REFUNDING → CANCELLED（管理员退款）
int cancelPaid(Long id, String remark, LocalDateTime now);

// PAID → REFUNDING（用户申请退款）
int markRefunding(Long id, String remark, LocalDateTime now);

// REFUNDING → PAID（管理员拒绝退款）
int rejectRefund(Long id, LocalDateTime now);

// 通过 ShowSeatId 批量取消 PENDING 订单（定时任务使用）
int cancelByShowSeatIds(List<Long> showSeatIds, String remark, LocalDateTime now);
```

> **每个原子操作都是幂等的**：`WHERE status='PENDING'` 条件不满足（并发导致状态已变）→ `updated` 返回 0 → 业务层检测到后抛异常回滚。同一个条件满足不可能执行两次——SQL 层面天然保证。

### 70.4 OrderItemRepository

```java
List<OrderItem> findByOrderId(Long orderId);
void deleteByOrderId(Long orderId);               // 取消订单时删除 items
int deleteByShowSeatIdIn(Collection<Long> ids);   // 定时清理
```

---

## 71. 后端 — OrderService 核心业务

### 71.1 createOrder — 原子创建订单

```java
@Transactional
public OrderDTO createOrder(Long userId, Long showtimeId, List<Long> seatIds) {
    // ① 校验场次存在
    Showtime showtime = showtimeRepository.findById(showtimeId).orElseThrow(...);
    // ② 原子批量锁定
    int locked = showSeatRepository.batchLockAvailable(showtimeId, seatIds, now, userId);
    if (locked != seatIds.size())
        throw new IllegalArgumentException("部分座位已被锁定或售出，请重新选座");
    //      ↑ 原子 UPDATE 返回行数 ≠ 预期 → 抛异常回滚，不会残留部分锁定
    // ③ 保存订单 + 订单项
    order.setOrderNo(generateOrderNo());
    order.setStatus("PENDING");
    orderRepository.save(order);
    orderItemRepository.saveAll(items);
}
```

### 71.2 payOrder — 三段式支付（TCC 模式）

```java
// Phase 1: 校验（事务外，不占用连接）
Order order = orderRepository.findById(orderId).orElseThrow(...);
if (!"PENDING".equals(order.getStatus())) throw ...;
if (已过期) throw ...;

// Phase 2: 模拟支付（事务外，sleep 2s）
boolean paid = paymentService.mockPay(order.getTotalPrice());
if (!paid) return PayResult.failure("支付失败");

// Phase 3: 确认支付（@Transactional，通过 @Lazy 自注入走代理）
return self.confirmPayment(orderId, userId);
```

**`confirmPayment` 事务内逻辑**：

```mermaid
flowchart TD
    A[进入 confirmPayment] --> B[查订单]
    B --> C{订单状态仍是 PENDING?}
    C -- 否,已被取消 --> D[补偿: batchReleaseSold 释放 mockPay 标记]
    D --> E[返回 FAILURE "订单已失效"]
    C -- 是 --> F[batchMarkSold 批量标记 SOLD]
    F --> G{全部标记成功?}
    G -- 是 --> H[markPaid → 支付成功]
    G -- 否,部分被抢 --> I[补偿: batchReleaseSold + cancelPending + deleteOrderItem]
    I --> J[返回 FAILURE "部分座位已被他人抢购"]
```

> **三段式优势**：`mockPay sleep(2s)` 不在事务内，不占用数据库连接。HikariCP pool=1 时，如果把 sleep 包在事务内，整个系统 2 秒内无法处理其他请求。

### 71.3 并发场景应对

**场景 1 — 两人同时选同一座位**：

```
用户 A: batchLockAvailable(A1, A3) → WHERE seatId IN (1,3) AND status='AVAILABLE'
用户 B: batchLockAvailable(A1, A4) → WHERE seatId IN (1,4) AND status='AVAILABLE'
                                    → A1 已被 A 锁，只锁了 A4 → return 1 ≠ 2
                                    → 抛 IllegalArgumentException
```

防御：WHERE `status='AVAILABLE'` + 检查 return 值 = 预期值，不需要分布式锁。

**场景 2 — 支付确认时订单已被取消**：

```
confirmPayment @Transactional 进入后:
  findById → 订单 status = CANCELLED（并发取消）
  → 补偿: batchReleaseSold(幂等) → 返回 FAILURE
```

防御：`confirmPayment` 是独立事务，进入后重新查订单状态，不是沿用调用前的缓存。

**场景 3 — 定时清理 vs 并发支付**：

```
定时任务: findExpiredShowSeatIds 快照 → batchReleaseExpired → cancelByShowSeatIds
并发支付: mockPay ✓ → confirmPayment
关键: cancelByShowSeatIds 有 WHERE o.status='PENDING'
      如果订单已在支付中变更为 PAID，不会被误取消
```

防御：`cancelByShowSeatIds` 的 UPDATE 包含 `AND o.status = 'PENDING'`，已 PAID 的订单不受影响。

**场景 4 — @Transactional 自调用**：

```java
// ❌ this.confirmPayment() 不走 AOP 代理，事务不生效
// ✅ self.confirmPayment() 通过 @Lazy 自注入走代理，事务生效
@Lazy @Autowired private OrderService self;
```

### 71.4 cancelExpiredOrders — 超时清理

```java
@Transactional
public void cancelExpiredOrders() {
    LocalDateTime threshold = LocalDateTime.now().minusMinutes(LOCK_DURATION_MINUTES);
    // 释放超时 LOCKED 座位
    showSeatRepository.batchReleaseExpired(threshold);
    // 取消超时 PENDING 订单 + 删除 order_item
    List<Order> expiredOrders = orderRepository.findPendingBefore(threshold);
    for (Order order : expiredOrders) {
        orderItemRepository.deleteByOrderId(order.getId());
        orderRepository.cancelPending(order.getId(), "超时未支付，自动取消", LocalDateTime.now());
    }
}
```

---

## 72. 后端 — OrderController

### 72.1 9 个端点

| 方法 | 路径 | 说明 | 所属 |
|------|------|------|------|
| POST | `/api/orders/create` | 创建订单（锁定+下单） | 用户端 |
| POST | `/api/orders/{id}/pay` | 支付（三段式） | 用户端 |
| DELETE | `/api/orders/{id}` | 取消订单（PENDING） | 用户端 |
| GET | `/api/orders/my` | 我的订单列表 | 用户端 |
| GET | `/api/orders/{id}` | 订单详情 | 用户端 |
| POST | `/api/orders/{id}/refund-request` | 申请退款 | 用户端 |
| GET | `/api/admin/orders` | 所有订单（ADMIN） | 管理端 |
| POST | `/api/admin/orders/{id}/refund` | 同意退款（ADMIN） | 管理端 |
| POST | `/api/admin/orders/{id}/reject-refund` | 拒绝退款（ADMIN） | 管理端 |

### 72.2 OrderDTO

```java
public class OrderDTO {
    private Long id; private String orderNo;
    private Double totalPrice; private String status;
    private LocalDateTime paidAt; private String remark;
    private LocalDateTime createTime;
    // 展示字段（Service 层填充）
    private String movieTitle; private String hallName;
    private String showDate; private String showTime;
    private List<String> seats;         // ["A3", "A4"]
    private int remainingSeconds;       // PENDING 订单剩余支付秒数
}
```

**`remainingSeconds` 由服务端实时计算**：

```java
long remaining = Duration.between(LocalDateTime.now(),
    order.getCreateTime().plusMinutes(LOCK_DURATION_MINUTES)).getSeconds();
```

> **服务器时间是唯一时间权威**。前端倒计时仅 UI 提示，后端在 `payOrder` 校验时用 `Duration.between()` 做最终判断。倒计时还包含 5s 缓冲（`EXPIRY_BUFFER_SECONDS`），防止时钟偏差导致用户被误判过期。

---

## 73. 前端 — 订单页面

### 73.1 order.ts — API 封装

```ts
export interface OrderDTO {
    id: number; orderNo: string; totalPrice: number;
    status: "PENDING" | "PAID" | "REFUNDING" | "CANCELLED";
    movieTitle: string; hallName: string;
    showDate: string; showTime: string;
    seats: string[]; remainingSeconds: number;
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

### 73.2 PaymentPage.vue — 支付页

**功能**：显示订单信息 + 倒计时 + 支付按钮 + 结果展示。

| 订单状态 | 页面显示 |
|---------|---------|
| PENDING | 倒计时 + 支付按钮 |
| PAID | 支付成功 + 订单详情 |
| REFUNDING | "退款审核中" |
| CANCELLED | "已取消" |

### 73.3 Orders.vue — 订单列表

| 订单状态 | 可操作 |
|---------|--------|
| PENDING | 去支付、取消订单 |
| PAID | 查看详情、申请退款 |
| REFUNDING | 查看详情 |
| CANCELLED | 查看详情 |

### 73.4 Profile.vue — 个人中心

标签页设计：

| 标签 | 内容 |
|------|------|
| 个人资料 | 彩色圆形头像 + 昵称 + 用户名 + 角色 |
| 历史订单 | 完整订单列表（与 Orders.vue 相同功能） |
| 我的评论 | 占位（"评论功能即将上线"） |

### 73.5 OrderManage.vue — 管理端

| 状态筛选 | 管理员操作 |
|---------|-----------|
| 全部 | — |
| PENDING | — |
| PAID | 退款 |
| REFUNDING | **同意退款** / **拒绝退款** |
| CANCELLED | — |

---

## 74. 模块 8 设计决策总结

| 决策 | 选择 | 原因 |
|------|------|------|
| 订单状态数 | 4 个（PENDING/PAID/REFUNDING/CANCELLED） | 无独立 REFUNDED 状态，remark 记录原因 |
| 退款模式 | 中间态 REFUNDING + 管理员审批 | 座位审核期保持 SOLD，防止并发重订 |
| 支付事务 | 三段式：校验→mockPay→confirmPayment(@Transactional) | mockPay sleep 不占连接；@Lazy 自注入解决自调用 |
| 状态变更 | 原子 UPDATE + WHERE 条件检查 | 淘汰 @Version 乐观锁，天然幂等 |
| order_item 生命周期 | 取消时物理删除 | 释放 UNIQUE 约束，允许重新预订 |
| 剩余时间计算 | 服务端 `remainingSeconds` | 服务器为唯一时间权威 |
| 锁时长 | 10 分钟 + 5s 缓冲 | 充足时间 + 防止时钟偏差 |

---

# 项目全貌

---

## 75. 项目路线图

### ✅ 已完成（9/12 模块）

| 模块 | 内容 | 状态 |
|------|------|:----:|
| 1 — 脚手架搭建 | Spring Boot + Vue 3 前后端连通，代理配置 | ✅ |
| 2 — 数据库实体 | User, Movie, Hall, Showtime JPA 实体 + Repository | ✅ |
| 3 — JWT 认证 | 登录/注册、Spring Security、JWT 拦截器、路由守卫 | ✅ |
| 4 — 电影浏览搜索 | 首页电影卡片、详情页、分页/搜索/筛选、豆瓣数据导入 | ✅ |
| 5 — 管理端电影管理 | 电影 CRUD 表格、新增/编辑弹窗、海报上传 | ✅ |
| 6 — 影厅 + 排片管理 | Hall/Showtime 完整 CRUD、关联查询、日期筛选、E2E 测试 | ✅ |
| 7 — 可视化选座 | SeatMap 组件、弹窗式选座、原子锁定/释放、定时清理 | ✅ |
| 8 — 订单 + 模拟支付 + 退款 | 三段式 TCC 支付、退款审批、个人空间、管理员订单管理 | ✅ |
| 11 — 个人中心 | 个人空间（资料+订单+评论占位）、彩色 DJB2 头像 | ✅ |

### ⏳ 待实现（3 个模块）

| 模块 | 内容 | 依赖 | 难度 |
|------|------|------|:----:|
| 9 — 电影评论评分 | 评论区、评分组件、聚合统计 | 模块 4 | ⭐ |
| 10 — 数据统计大屏 | ECharts 票房/热门/分类图表 | 模块 8 订单数据 | ⭐⭐ |
| 12 — 收尾增强 | 暗黑模式、响应式适配、简历文案 | 独立 | ⭐ |

### 执行路线

```
✅ 1 → ✅ 2 → ✅ 3 → ✅ 4 → ✅ 5 → ✅ 6 → ✅ 7 → ✅ 8 → ⏳ 9 → ✅ 11 → ⏳ 10 → ⏳ 12
                                                                  ⬆ 下一个
```

> **下一步推荐**：模块 9（电影评论/评分）—— Profile.vue 中"我的评论"标签页目前是占位符。评论模块可为数据大屏（模块 10）提供数据源。

---

## 76. 完整项目结构

```
movie-system/
├── tests/                      # Python Playwright E2E 测试
│   ├── conftest.py
│   ├── pytest.ini
│   ├── test_admin_login.py
│   ├── test_hall_manage.py
│   └── test_showtime_manage.py
│
├── frontend/                   # Vue 3 + TypeScript + Element Plus
│   └── src/
│       ├── api/
│       │   ├── admin/
│       │   │   ├── hall.ts
│       │   │   └── showtime.ts
│       │   ├── auth.ts
│       │   ├── movie.ts
│       │   ├── order.ts            # 9 个订单接口
│       │   ├── request.ts
│       │   └── seat.ts             # 含死代码 lockSeats/releaseSeats
│       ├── components/
│       │   ├── BannerCarousel.vue
│       │   ├── MovieCard.vue
│       │   ├── SeatDialog.vue      # 简化版（只选座下单）
│       │   └── SeatMap.vue
│       ├── layouts/
│       │   ├── AdminLayout.vue
│       │   └── UserLayout.vue      # 彩色 DJB2 头像
│       ├── router/index.ts         # 含 /payment/:id /profile
│       ├── stores/auth.ts
│       ├── styles/global.scss
│       ├── types/
│       │   ├── api.ts
│       │   └── movie.ts
│       ├── utils/
│       │   ├── format.ts
│       │   └── token.ts
│       └── views/
│           ├── admin/
│           │   ├── Dashboard.vue
│           │   ├── HallManage.vue
│           │   ├── MovieManage.vue
│           │   ├── OrderManage.vue  # 含退款审批
│           │   ├── ShowtimeManage.vue
│           │   └── UserManage.vue
│           ├── auth/
│           │   ├── Login.vue
│           │   └── Register.vue
│           └── user/
│               ├── Home.vue
│               ├── MovieDetail.vue
│               ├── Orders.vue
│               ├── PaymentPage.vue # 支付页
│               └── Profile.vue     # 标签页：资料/订单/评论
│
└── backend/                      # Spring Boot 3 + JPA + SQLite
    └── src/main/java/com/movie/system/
        ├── common/               # Result, PageResult
        ├── config/               # SecurityConfig
        ├── controller/
        │   ├── admin/
        │   │   ├── HallController.java
        │   │   └── ShowtimeController.java
        │   ├── AuthController.java
        │   ├── MovieController.java
        │   ├── OrderController.java   # 9 个端点
        │   └── SeatController.java
        ├── dto/
        │   ├── request/          # Login, Register, Hall, Showtime
        │   └── response/         # Movie, Hall, Showtime, Order(含remainingSeconds), Seat
        ├── entity/
        │   ├── Hall.java
        │   ├── Movie.java
        │   ├── Order.java            # 4 状态
        │   ├── OrderItem.java        # UNIQUE show_seat_id
        │   ├── Seat.java
        │   ├── ShowSeat.java         # 3 状态机
        │   ├── Showtime.java
        │   └── User.java
        ├── exception/
        │   ├── GlobalExceptionHandler.java  # 含 IllegalArgumentException→400
        │   └── JwtAuthenticationEntryPoint.java
        ├── repository/
        │   ├── HallRepository.java
        │   ├── MovieRepository.java
        │   ├── OrderItemRepository.java
        │   ├── OrderRepository.java       # 7 个原子操作
        │   ├── SeatRepository.java
        │   ├── ShowSeatRepository.java    # 6 个原子操作
        │   ├── ShowtimeRepository.java
        │   └── UserRepository.java
        ├── security/
        │   ├── JwtAuthFilter.java
        │   └── JwtUtil.java
        ├── service/
        │   ├── AuthService.java
        │   ├── HallService.java
        │   ├── MovieService.java
        │   ├── OrderService.java          # 三段式 TCC 支付
        │   ├── PaymentService.java        # 仅剩 mockPay()
        │   ├── SeatService.java
        │   └── ShowtimeService.java
        └── task/
            └── SeatLockCleanupTask.java   # 30s 定时清理
```

---

## 77. 常见问题

### 修改后端后不生效
没有 DevTools，保存 ≠ 生效。需手动重启进程或在 VSCode Ctrl+S 触发编译。

### 请求报 401
token 无效或过期（24h 过期）。`JwtAuthenticationEntryPoint` 返回 `{"code":401,"message":"未登录或token无效"}`。

### 请求报 403
管理员接口需要 `ROLE_ADMIN`。检查用户 role 是否为 `ADMIN`，并重新登录获取新 token。

### 请求报 500
先确认后端进程是否重启。检查 `logs/app.log` 看堆栈跟踪。

### 数据库
SQLite，HikariCP max-pool-size=1，JPA ddl-auto=update。日志写入 `logs/app.log`，10MB 切分，保留 7 天。

### 前端 API 路径
`request.ts` 中 `baseURL = '/api'`，前端请求路径不应再以 `/api` 开头。
