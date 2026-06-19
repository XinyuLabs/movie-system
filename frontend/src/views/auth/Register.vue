<template>
	<div class="register-page">
		<el-card class="register-card">
			<h2 class="register-title">注册</h2>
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
					<el-input
						v-model="form.confirmPassword"
						type="password"
						placeholder="确认密码"
						show-password
					/>
				</el-form-item>
				<el-form-item>
					<el-button
						type="primary"
						size="large"
						style="width: 100%"
						:loading="loading"
						@click="handleRegister"
					>
						{{ loading ? "注册中..." : "注册" }}
					</el-button>
				</el-form-item>
			</el-form>
			<div class="register-footer">
				已有账号？<router-link to="/login">立即登录</router-link>
			</div>
		</el-card>
	</div>
</template>

<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { registerApi } from "@/api/auth";

const router = useRouter();
const authStore = useAuthStore();

const form = reactive({
	username: "",
	password: "",
	confirmPassword: "",
});

const loading = ref(false);

const handleRegister = async () => {
	if (!form.username || !form.password) {
		ElMessage.warning("请输入用户名和密码");
		return;
	}

	if (form.password !== form.confirmPassword) {
		ElMessage.error("两次输入的密码不一致");
		return;
	}

	try {
		const res = await registerApi({
			username: form.username,
			password: form.password,
		});
		const { user } = res.data.data;

		// token 由后端 HttpOnly cookie 管理，前端只存用户信息
		authStore.login(user);

		ElMessage.success("注册成功，正在跳转首页");

		// 跳转到首页
		router.push("/");
	} catch (e: any) {
		// 错误已经在 request.ts 拦截器里弹过一次了，这里就不弹了
	} finally {
		loading.value = false;
	}
};
</script>

<style scoped>
.register-page {
	height: 100vh;
	display: flex;
	align-items: center;
	justify-content: center;
	background: var(--gradient-auth);
}
.register-card {
	width: 400px;
}
.register-title {
	text-align: center;
	margin-bottom: 24px;
	font-size: 24px;
}
.register-footer {
	text-align: center;
	font-size: 14px;
	color: var(--text-secondary);
}
.register-footer a {
	color: var(--blue);
}
</style>
