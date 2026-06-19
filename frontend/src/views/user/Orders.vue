<template>
	<div class="page-container">
		<h2>我的订单</h2>

		<div v-if="loading" class="loading-wrap">
			<el-skeleton :rows="4" animated />
		</div>

		<div v-else-if="orders.length === 0" class="empty-wrap">
			<p class="text-secondary">暂无订单</p>
		</div>

		<div v-else class="order-list">
			<div v-for="order in orders" :key="order.id" class="order-card">
				<div class="order-header">
					<span class="order-no">{{ order.orderNo }}</span>
					<el-tag v-if="order.status === 'PENDING'" type="warning" size="small">待支付</el-tag>
					<el-tag v-else-if="order.status === 'PAID'" type="success" size="small">已支付</el-tag>
					<el-tag v-else-if="order.status === 'COMPLETED'" type="success" size="small">已完成</el-tag>
					<el-tag v-else-if="order.status === 'REFUNDING'" type="danger" size="small">退款中</el-tag>
					<el-tag v-else type="info" size="small">已取消</el-tag>
				</div>

				<div class="order-body">
					<div class="order-info">
						<div class="info-item">
							<span class="label">影片</span>
							<span class="value">{{ order.movieTitle }}</span>
						</div>
						<div class="info-item">
							<span class="label">影厅</span>
							<span class="value">{{ order.hallName }}</span>
						</div>
						<div class="info-item">
							<span class="label">场次</span>
							<span class="value">{{ order.showDate }} {{ order.showTime }}</span>
						</div>
						<div class="info-item">
							<span class="label">座位</span>
							<span class="value">{{ order.seats.join("、") }}</span>
						</div>
					</div>
					<div class="order-amount">¥{{ order.totalPrice }}</div>
				</div>

				<div v-if="order.status === 'PENDING'" class="order-actions">
					<el-button type="primary" size="small" @click="goPay(order.id)">
						支付
					</el-button>
					<el-button size="small" @click="handleCancel(order)">
						取消
					</el-button>
				</div>

				<div v-if="order.status === 'PAID'" class="order-actions">
					<el-button size="small" @click="goDetail(order.id)">
						查看详情
					</el-button>
					<el-button type="danger" size="small" @click="handleRequestRefund(order)">
						申请退款
					</el-button>
				</div>

				<div v-if="order.status === 'REFUNDING'" class="order-actions">
					<el-button size="small" @click="goDetail(order.id)">
						查看详情
					</el-button>
				</div>

				<div v-if="order.status === 'COMPLETED'" class="order-actions">
					<el-button size="small" @click="goDetail(order.id)">
						查看详情
					</el-button>
					<el-button type="primary" size="small" @click="openReviewDialog(order)">
						写影评
					</el-button>
				</div>

				<div v-if="order.remark" class="order-remark">
					{{ order.remark }}
				</div>
			</div>
		</div>

		<!-- 写影评弹窗 -->
		<ReviewDialog
			v-model="reviewDialogVisible"
			:movie-id="reviewMovieId"
			:movie-title="reviewMovieTitle"
			@submitted="fetchOrders"
		/>
	</div>
</template>

<script setup lang="ts">
import { ref, onMounted } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { getMyOrders, cancelOrder, requestRefund } from "@/api/order";
import type { OrderDTO } from "@/api/order";
import ReviewDialog from "@/components/ReviewDialog.vue";

const router = useRouter();
const loading = ref(true);
const orders = ref<OrderDTO[]>([]);

// 写影评
const reviewDialogVisible = ref(false);
const reviewMovieId = ref(0);
const reviewMovieTitle = ref("");

onMounted(async () => {
	await fetchOrders();
});

async function fetchOrders() {
	loading.value = true;
	try {
		const res = await getMyOrders();
		orders.value = res.data.data;
	} catch {
		orders.value = [];
	} finally {
		loading.value = false;
	}
}

function goPay(orderId: number) {
	router.push(`/payment/${orderId}`);
}

async function handleCancel(order: OrderDTO) {
	try {
		await ElMessageBox.confirm("确定取消该订单吗？座位将被释放。", "确认取消");
	} catch {
		return;
	}
	try {
		await cancelOrder(order.id);
		ElMessage.success("订单已取消");
		await fetchOrders();
	} catch (err: any) {
		ElMessage.error(err.response?.data?.message || "取消失败");
	}
}

async function handleRequestRefund(order: OrderDTO) {
	try {
		await ElMessageBox.confirm(
			`申请对订单 ${order.orderNo}（¥${order.totalPrice}）退款？需管理员审核。`,
			"申请退款",
			{ confirmButtonText: "申请退款", cancelButtonText: "取消", type: "warning" },
		);
	} catch {
		return;
	}
	try {
		await requestRefund(order.id);
		ElMessage.success("退款申请已提交，等待管理员审核");
		await fetchOrders();
	} catch (err: any) {
		ElMessage.error(err.response?.data?.message || "申请失败");
	}
}

function goDetail(orderId: number) {
	router.push(`/payment/${orderId}`);
}

function openReviewDialog(order: OrderDTO) {
	reviewMovieId.value = order.movieId;
	reviewMovieTitle.value = order.movieTitle;
	reviewDialogVisible.value = true;
}
</script>

<style scoped>
.loading-wrap {
	padding: 40px 0;
}

.empty-wrap {
	text-align: center;
	padding: 80px 0;
}

.order-list {
	display: flex;
	flex-direction: column;
	gap: 16px;
	margin-top: 24px;
}

.order-card {
	background: var(--bg-card);
	border: 1px solid var(--border-color);
	border-radius: var(--border-radius);
	padding: 20px;
	transition: box-shadow 0.2s;
}

.order-card:hover {
	box-shadow: var(--shadow-hover);
}

.order-header {
	display: flex;
	align-items: center;
	justify-content: space-between;
	margin-bottom: 16px;
	padding-bottom: 12px;
	border-bottom: 1px solid var(--border-color);
}

.order-no {
	font-size: 14px;
	color: var(--text-secondary);
	font-family: monospace;
}

.order-body {
	display: flex;
	justify-content: space-between;
	align-items: flex-start;
	margin-bottom: 16px;
}

.order-info {
	display: flex;
	flex-direction: column;
	gap: 8px;
}

.info-item {
	display: flex;
	font-size: 15px;
}

.info-item .label {
	color: var(--text-secondary);
	width: 60px;
	flex-shrink: 0;
}

.info-item .value {
	color: var(--text-primary);
}

.order-amount {
	font-size: 20px;
	font-weight: 700;
	color: var(--blue);
	flex-shrink: 0;
	margin-left: 24px;
}

.order-actions {
	display: flex;
	gap: 12px;
	padding-top: 12px;
	border-top: 1px solid var(--border-color);
}

.order-remark {
	margin-top: 8px;
	font-size: 13px;
	color: var(--text-secondary);
	font-style: italic;
}
</style>
