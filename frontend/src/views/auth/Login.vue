<template>
	<div class="login-page">
		<el-card class="login-card">
			<h2 class="login-title">登录</h2>
			<el-form :model="form" label-width="0">
				<el-form-item>
					<el-input v-model="form.username" placeholder="用户名" />
				</el-form-item>
				<el-form-item>
					<el-input
						v-model="form.password"
						type="password"
						placeholder="密码"
						show-password
					/>
				</el-form-item>
				<el-form-item>
					<el-button
						type="primary"
						size="large"
						style="width: 100%"
						:loading="loading"
						@click="handleLogin"
					>
						{{ loading ? "登录中..." : "登录" }}
					</el-button>
				</el-form-item>
			</el-form>
			<div class="login-footer">
				还没有账号？<router-link to="/register">立即注册</router-link>
			</div>
		</el-card>
	</div>
</template>

<script setup lang="ts">
import { reactive, ref } from "vue";
import { useRouter, useRoute } from "vue-router";
import { ElMessage } from "element-plus";
import { useAuthStore } from "@/stores/auth";
import { loginApi } from "@/api/auth";

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();

const form = reactive({
	username: "",
	password: "",
});

const loading = ref(false); // 登录按钮加载状态

const handleLogin = async () => {

	if (!form.username || !form.password) {
		ElMessage.warning("请输入用户名和密码");
		return;
	}

	loading.value = true;

	try {
		const res = await loginApi({
			username: form.username,
			password: form.password,
		});
		const { token, user } = res.data.data;

		// 存到Pinia，会同步到localStorage
		authStore.login(token, user);

		ElMessage.success("登录成功");

		// 优先跳回来源页（路由守卫带的 redirect 参数）
		const redirect = route.query.redirect as string | undefined
		if (redirect) {
			router.push(redirect)
		} else if (user.role === "ADMIN") {
			router.push("/admin");
		} else {
			router.push("/");
		}
	} catch (e: any) {
		// 错误已经在 request.ts 拦截器里弹过一次了，这里就不弹了
	} finally {
		loading.value = false;
	}
};
</script>

<style scoped>
.login-page {
	height: 100vh;
	display: flex;
	align-items: center;
	justify-content: center;
	background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
	width: 400px;
}
.login-title {
	text-align: center;
	margin-bottom: 24px;
	font-size: 24px;
}
.login-footer {
	text-align: center;
	font-size: 14px;
	color: #999;
}
.login-footer a {
	color: #409eff;
}
</style>
