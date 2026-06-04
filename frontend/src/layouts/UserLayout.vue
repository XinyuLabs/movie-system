<template>
	<el-container class="user-layout">
		<el-header class="user-header">
			<div class="header-left">
				<p class="logo">🎬 Movie Ticket</p>
				<router-link class="home-link" to="/">首页</router-link>
				<el-input class="search-input" placeholder="搜索电影"></el-input>
			</div>
			<div class="header-right">
				<template v-if="authStore.isLoggedIn()">
					<el-dropdown>
						<span class="user-name">{{
							authStore.user?.nickname || authStore.user?.username
						}}</span>
						<template #dropdown>
							<el-dropdown-menu>
								<el-dropdown-item @click="router.push('/profile')"
									>个人中心</el-dropdown-item
								>
								<el-dropdown-item @click="handleLogout"
									>退出登录</el-dropdown-item
								>
							</el-dropdown-menu>
						</template>
					</el-dropdown>
				</template>
				<template v-else>
					<router-link class = "login-link"to="/login">登录</router-link>
					<router-link to="/register" class="register-btn">注册</router-link>
				</template>
			</div>
		</el-header>
		<main class="user-main">
			<router-view />
		</main>
	</el-container>
</template>

<script setup lang="ts">
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const router = useRouter();
const authStore = useAuthStore();

function handleLogout() {
	authStore.logout();
	router.push("/login");
}
</script>

<style scoped>
.user-layout {
	height: 100vh;
	display: flex;
	flex-direction: column;
}
.user-header {
	display: flex;
	align-items: center;
	justify-content: space-between;
	background: #fff;
	border-bottom: 1px solid #eee;
	position: sticky;
	top: 0;
	z-index: 100;
}
.logo {
	font-size: 20px;
	font-weight: 700;
	color: #409eff;
	white-space: nowrap;
}
.header-left {
	display: flex;
}
.home-link {
	color: #333;
	font-size: 20px;
	margin-left: 40px;
}
.home-link:hover {
	color: #409eff;
}
.search-input {
	width: 300px;
	height: 30px;
	margin-left: 40px;
}
.header-right {
	display: flex;
	align-items: center;
	gap: 16px;
}
.login-link {
	color: #666;
	font-size: 14px;
}
.login-link:hover {
	color: #409eff;
}
.register-btn {
	background: #409eff;
	color: #fff !important;
	padding: 6px 16px;
	border-radius: 4px;
	font-size: 14px;
}
.register-btn:hover {
	background: #66b1ff;
}
.user-name {
	cursor: pointer;
	color: #333;
	font-size: 20px;
}
.user-main {
	flex: 1;
}
</style>
