<template>
	<div class="page-container">
		<div v-if="loading" class="loading-wrap">
			<el-skeleton :rows="6" animated />
		</div>

		<div v-else-if="order" class="payment-card">
			<!-- 头部 -->
			<div class="card-header">
				<h2>订单支付</h2>
				<el-tag v-if="order.status === 'PENDING'" type="warning">待支付</el-tag>
				<el-tag v-else-if="order.status === 'PAID'" type="success">已支付</el-tag>
				<el-tag v-else-if="order.status === 'COMPLETED'" type="success">已完成</el-tag>
				<el-tag v-else-if="order.status === 'REFUNDING'" type="danger">退款中</el-tag>
				<el-tag v-else type="info">已取消</el-tag>
			</div>

			<!-- 基本信息 -->
			<div class="info-section">
				<div class="info-row">
					<span class="label">订单编号</span>
					<span class="value">{{ order.orderNo }}</span>
				</div>
				<div class="info-row">
					<span class="label">影片</span>
					<span class="value">{{ order.movieTitle }}</span>
				</div>
				<div class="info-row">
					<span class="label">影厅</span>
					<span class="value">{{ order.hallName }}</span>
				</div>
				<div class="info-row">
					<span class="label">场次</span>
					<span class="value">{{ order.showDate }} {{ order.showTime }}</span>
				</div>
				<div class="info-row">
					<span class="label">座位</span>
					<span class="value">{{ order.seats.join("、") }}</span>
				</div>
			</div>

			<!-- 金额 -->
			<div class="amount-section">
				<span class="amount-label">应付金额</span>
				<span class="amount">¥{{ order.totalPrice }}</span>
			</div>

			<!-- 操作区 -->
			<div v-if="order.status === 'PENDING'" class="action-section">
				<div v-if="remaining > 0" class="countdown">
					剩余支付时间：<span class="countdown-time">{{ formatTime(remaining) }}</span>
				</div>
				<div v-else class="expired-msg">订单已超时，无法支付</div>
				<div class="action-buttons">
					<el-button :disabled="remaining <= 0" type="primary" size="large" :loading="paying" @click="handlePay">
						确认支付 ¥{{ order.totalPrice }}
					</el-button>
					<el-button :disabled="paying" @click="handleCancel">取消订单</el-button>
				</div>
			</div>

			<!-- 退款中 -->
			<div v-if="order.status === 'REFUNDING'" class="action-section">
				<el-tag type="danger" size="large">退款审核中</el-tag>
				<p style="margin-top: 8px; color: var(--text-secondary); font-size: 14px;">
					退款申请已提交，等待管理员处理
				</p>
			</div>

			<!-- 支付结果 -->
			<div v-if="payResult" class="pay-result" :class="payResult.success ? 'success' : 'failure'">
				<p>{{ payResult.message }}</p>
			</div>

		</div>

		<div v-else class="empty-wrap">
			<p class="text-secondary">订单不存在或已被删除</p>
		</div>
	</div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { getOrderDetail, payOrder, cancelOrder } from "@/api/order";
import type { OrderDTO } from "@/api/order";

const route = useRoute();
const router = useRouter();

const loading = ref(true);
const order = ref<OrderDTO | null>(null);

const paying = ref(false);
const payResult = ref<{ success: boolean; message: string } | null>(null);

// 本地倒计时（以后端返回的 remainingSeconds 为基准）
const remaining = ref(0);
let timer: ReturnType<typeof setInterval> | null = null;

onMounted(async () => {
	await fetchOrder();
});

onUnmounted(() => {
	clearTimer();
});

async function fetchOrder() {
	loading.value = true;
	try {
		const orderId = Number(route.params.id);
		const res = await getOrderDetail(orderId);
		order.value = res.data.data;
		startCountdown(res.data.data.remainingSeconds);
	} catch {
		order.value = null;
	} finally {
		loading.value = false;
	}
}

function startCountdown(secs: number) {
	remaining.value = Math.max(0, secs);
	clearTimer();
	if (remaining.value > 0) {
		timer = setInterval(() => {
			remaining.value--;
			if (remaining.value <= 0) {
				clearTimer();
			}
		}, 1000);
	}
}

function clearTimer() {
	if (timer) {
		clearInterval(timer);
		timer = null;
	}
}

function formatTime(sec: number): string {
	const m = Math.floor(sec / 60);
	const s = sec % 60;
	return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

async function handlePay() {
	paying.value = true;
	payResult.value = null;
	try {
		const res = await payOrder(order.value!.id);
		const result = res.data.data;
		payResult.value = { success: result.success, message: result.message };
		// 支付成功 → 刷新订单
		if (result.success) {
			ElMessage.success("支付成功！");
			await fetchOrder();
		}
	} catch (err: any) {
		const msg = err.response?.data?.message || "支付失败，请重试";
		payResult.value = { success: false, message: msg };
	} finally {
		paying.value = false;
	}
}

async function handleCancel() {
	try {
		await ElMessageBox.confirm("确定取消该订单吗？", "确认取消");
	} catch {
		return;
	}
	try {
		await cancelOrder(order.value!.id);
		ElMessage.success("订单已取消");
		await fetchOrder();
	} catch (err: any) {
		ElMessage.error(err.response?.data?.message || "取消失败");
	}
}

</script>

<style scoped>
.payment-card {
	max-width: 600px;
	margin: 0 auto;
	background: var(--bg-card);
	border: 1px solid var(--border-color);
	border-radius: var(--border-radius);
	padding: 32px;
}

.card-header {
	display: flex;
	align-items: center;
	justify-content: space-between;
	margin-bottom: 24px;
}

.card-header h2 {
	font-size: 20px;
	font-weight: 600;
	color: var(--text-primary);
}

.info-section {
	border-bottom: 1px solid var(--border-color);
	padding-bottom: 16px;
	margin-bottom: 16px;
}

.info-row {
	display: flex;
	padding: 8px 0;
	font-size: 15px;
}

.label {
	color: var(--text-secondary);
	width: 100px;
	flex-shrink: 0;
}

.value {
	color: var(--text-primary);
}

.amount-section {
	display: flex;
	align-items: center;
	justify-content: space-between;
	padding: 16px 0;
	border-bottom: 1px solid var(--border-color);
	margin-bottom: 24px;
}

.amount-label {
	font-size: 16px;
	color: var(--text-regular);
}

.amount {
	font-size: 24px;
	font-weight: 700;
	color: var(--blue);
}

.action-section {
	text-align: center;
}

.countdown {
	font-size: 15px;
	color: var(--text-secondary);
	margin-bottom: 16px;
}

.countdown-time {
	font-size: 20px;
	font-weight: 700;
	color: var(--blue);
	font-variant-numeric: tabular-nums;
}

.expired-msg {
	font-size: 14px;
	color: var(--red);
	margin-bottom: 16px;
}

.action-buttons {
	display: flex;
	justify-content: center;
	gap: 16px;
}

.pay-result {
	margin-top: 16px;
	padding: 12px 16px;
	border-radius: var(--border-radius);
	font-size: 15px;
	text-align: center;
}

.pay-result.success {
	background: #f0f9eb;
	color: #67c23a;
}

.pay-result.failure {
	background: #fef0f0;
	color: #f56c6c;
}


.loading-wrap {
	max-width: 600px;
	margin: 0 auto;
	padding: 40px 0;
}

.empty-wrap {
	text-align: center;
	padding: 80px 0;
}
</style>
