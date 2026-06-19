<template>
	<div class="admin-layout">
		<el-aside width="220px" class="admin-sidebar">
			<div class="sidebar-logo">🎬 管理后台</div>
			<el-menu
				:router="true"
				:default-active="route.path"
				background-color="var(--bg-sidebar)"
				text-color="#bfcbd9"
				active-text-color="var(--blue)"
			>
				<el-menu-item index="/admin/dashboard">
					<el-icon><DataAnalysis /></el-icon>
					<span>数据大屏</span>
				</el-menu-item>
				<el-menu-item index="/admin/movies">
					<el-icon><Film /></el-icon>
					<span>电影管理</span>
				</el-menu-item>
				<el-menu-item index="/admin/halls">
					<el-icon><HomeFilled /></el-icon>
					<span>影厅管理</span>
				</el-menu-item>
				<el-menu-item index="/admin/showtimes">
					<el-icon><Clock /></el-icon>
					<span>排片管理</span>
				</el-menu-item>
				<el-menu-item index="/admin/orders">
					<el-icon><List /></el-icon>
					<span>订单管理</span>
				</el-menu-item>
			<el-menu-item index="/admin/reviews">
				<el-icon><ChatLineSquare /></el-icon>
				<span>评论管理</span>
			</el-menu-item>
			<el-menu-item index="/admin/users">
				<el-icon><User /></el-icon>
				<span>用户管理</span>
			</el-menu-item>
			</el-menu>
			<div class="sidebar-footer">
				<el-button class="logout-btn" text @click="handleLogout">
					<span class="logout-text">退出登录</span>
				</el-button>
			</div>
		</el-aside>
		<el-main class="admin-main">
			<router-view />
		</el-main>
	</div>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import {
	DataAnalysis,
	Film,
	HomeFilled,
	Clock,
	List,
	ChatLineSquare,
	User,
} from "@element-plus/icons-vue";

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

function handleLogout() {
	authStore.logout();
	router.push("/login");
}
</script>

<style scoped>
.admin-layout {
	display: flex;
	height: 100vh;
}

.admin-sidebar {
	background: var(--bg-sidebar);
	display: flex;
	flex-direction: column;
}

.sidebar-logo {
	height: 60px;
	flex-shrink: 0;
	display: flex;
	align-items: center;
	justify-content: center;
	color: var(--white);
	font-size: 16px;
	font-weight: 600;
}

.el-menu {
	flex: 1;
	overflow-y: auto;
	border-right: none;
}

.sidebar-footer {
	flex-shrink: 0;
	border-top: 1px solid rgba(255, 255, 255, 0.1);
	padding: 12px;
}

.logout-btn {
	width: 100%;
	color: #bfcbd9;
	justify-content: center;
}

.logout-btn:hover {
	color: var(--blue);
}

.logout-text {
	font-size: 14px;
}

.admin-main {
	flex: 1;
	background: var(--bg-body);
	overflow-y: auto;
}
</style>
