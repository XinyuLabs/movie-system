<template>
	<el-container class="user-layout">
		<el-header class="user-header">
			<div class="header-left">
				<router-link class="brand-link" to="/">
					<p v-if="isHome" class="logo">🎬 Movie Ticket</p>
					<span v-else class="back-btn">← 返回首页</span>
				</router-link>
			</div>
			<div class="header-right">
				<template v-if="authStore.isLoggedIn()">
					<el-dropdown>
						<span class="user-avatar" :style="{ background: avatarColor }">{{
							avatarLetter
						}}</span>
						<template #dropdown>
							<el-dropdown-menu>
								<el-dropdown-item v-if="!isProfile" @click="router.push('/profile')">
									个人空间
								</el-dropdown-item>
								<el-dropdown-item divided @click="handleLogout">
									退出登录
								</el-dropdown-item>
							</el-dropdown-menu>
						</template>
					</el-dropdown>
				</template>
				<template v-else>
					<router-link class="login-link" to="/login">登录</router-link>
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
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const isHome = computed(() => route.path === "/");
const isProfile = computed(() => route.path === "/profile");

const avatarLetter = computed(() => {
	return (authStore.user?.nickname || authStore.user?.username || "?").charAt(0).toUpperCase();
});

const avatarColors = [
	"#409eff", "#67c23a", "#e6a23c", "#f56c6c", "#909399",
	"#b37feb", "#5cdbd3", "#ff85c0", "#ffc069", "#95de64",
];
const avatarColor = computed(() => {
	const name = authStore.user?.username || "";
	let hash = 0;
	for (let i = 0; i < name.length; i++) {
		hash = name.charCodeAt(i) + ((hash << 5) - hash);
	}
	return avatarColors[Math.abs(hash) % avatarColors.length];
});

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
	background: var(--bg-header);
	border-bottom: 1px solid var(--border-color);
	position: sticky;
	top: 0;
	z-index: 100;
}
.logo {
	font-size: 20px;
	font-weight: 700;
	color: var(--blue);
	white-space: nowrap;
}
.header-left {
	display: flex;
}
.brand-link {
	text-decoration: none;
}
.back-btn {
	color: var(--blue);
	font-size: 16px;
	font-weight: 500;
	cursor: pointer;
	white-space: nowrap;
}
.back-btn:hover {
	color: var(--blue-light);
}
.header-right {
	display: flex;
	align-items: center;
	gap: 16px;
}
.login-link {
	color: var(--text-regular);
	font-size: 14px;
}
.login-link:hover {
	color: var(--blue);
}
.register-btn {
	background: var(--blue);
	color: var(--white) !important;
	padding: 6px 16px;
	border-radius: var(--border-radius-sm);
	font-size: 14px;
}
.register-btn:hover {
	background: var(--blue-light);
}
.user-avatar {
	width: 36px;
	height: 36px;
	border-radius: 50%;
	display: flex;
	align-items: center;
	justify-content: center;
	color: #fff;
	font-size: 16px;
	font-weight: 600;
	cursor: pointer;
	user-select: none;
	flex-shrink: 0;
}
.user-main {
	flex: 1;
}
</style>
