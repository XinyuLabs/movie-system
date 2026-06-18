<template>
	<div>
		<div class="header-bar">
			<h2>订单管理</h2>
			<el-select v-model="statusFilter" placeholder="状态筛选" style="width: 140px" @change="fetchOrders">
				<el-option label="全部" value="" />
				<el-option label="待支付" value="PENDING" />
				<el-option label="已支付" value="PAID" />
				<el-option label="退款中" value="REFUNDING" />
				<el-option label="已取消" value="CANCELLED" />
			</el-select>
		</div>

		<div v-if="loading" class="loading-wrap">
			<el-skeleton :rows="6" animated />
		</div>

		<div v-else-if="orders.length === 0" class="empty-wrap">
			<p class="text-secondary">暂无订单</p>
		</div>

		<el-table v-else :data="filteredOrders" stripe style="width: 100%">
			<el-table-column prop="orderNo" label="订单号" width="200" />
			<el-table-column prop="movieTitle" label="影片" min-width="160" />
			<el-table-column label="场次" min-width="160">
				<template #default="{ row }">
					{{ row.showDate }} {{ row.showTime }}
				</template>
			</el-table-column>
			<el-table-column prop="hallName" label="影厅" width="100" />
			<el-table-column label="座位" min-width="120">
				<template #default="{ row }">
					{{ row.seats.join("、") }}
				</template>
			</el-table-column>
			<el-table-column prop="totalPrice" label="金额" width="100">
				<template #default="{ row }">
					¥{{ row.totalPrice }}
				</template>
			</el-table-column>
			<el-table-column label="状态" width="100">
				<template #default="{ row }">
					<el-tag v-if="row.status === 'PENDING'" type="warning" size="small">待支付</el-tag>
					<el-tag v-else-if="row.status === 'PAID'" type="success" size="small">已支付</el-tag>
					<el-tag v-else-if="row.status === 'REFUNDING'" type="danger" size="small">退款中</el-tag>
					<el-tag v-else type="info" size="small">已取消</el-tag>
				</template>
			</el-table-column>
			<el-table-column label="操作" width="180" fixed="right">
				<template #default="{ row }">
					<template v-if="row.status === 'REFUNDING'">
						<el-button type="success" size="small" @click="handleRefund(row)">
							同意退款
						</el-button>
						<el-button size="small" @click="handleRejectRefund(row)">
							拒绝
						</el-button>
					</template>
					<el-button v-else-if="row.status === 'PAID'" type="danger" size="small" @click="handleRefund(row)">
						退款
					</el-button>
					<span v-else class="text-secondary">—</span>
				</template>
			</el-table-column>
		</el-table>
	</div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { getAdminOrders, adminRefund, adminRejectRefund } from "@/api/order";
import type { OrderDTO } from "@/api/order";

const loading = ref(true);
const orders = ref<OrderDTO[]>([]);
const statusFilter = ref("");

const filteredOrders = computed(() => {
	if (!statusFilter.value) return orders.value;
	return orders.value.filter((o) => o.status === statusFilter.value);
});

onMounted(async () => {
	await fetchOrders();
});

async function fetchOrders() {
	loading.value = true;
	try {
		const res = await getAdminOrders();
		orders.value = res.data.data;
	} catch {
		orders.value = [];
	} finally {
		loading.value = false;
	}
}

async function handleRefund(order: OrderDTO) {
	try {
		await ElMessageBox.confirm(
			`确认对订单 ${order.orderNo}（¥${order.totalPrice}）执行退款？座位将被释放。`,
			"确认退款",
			{ confirmButtonText: "确认退款", cancelButtonText: "取消", type: "warning" },
		);
	} catch {
		return;
	}
	try {
		await adminRefund(order.id);
		ElMessage.success("退款成功，订单已取消");
		await fetchOrders();
	} catch (err: any) {
		ElMessage.error(err.response?.data?.message || "退款失败");
	}
}

async function handleRejectRefund(order: OrderDTO) {
	try {
		await ElMessageBox.confirm(
			`拒绝订单 ${order.orderNo} 的退款申请？订单将恢复为已支付状态。`,
			"拒绝退款",
			{ confirmButtonText: "拒绝退款", cancelButtonText: "取消", type: "info" },
		);
	} catch {
		return;
	}
	try {
		await adminRejectRefund(order.id);
		ElMessage.success("已拒绝退款申请，订单恢复已支付");
		await fetchOrders();
	} catch (err: any) {
		ElMessage.error(err.response?.data?.message || "操作失败");
	}
}
</script>

<style scoped>
.header-bar {
	display: flex;
	align-items: center;
	justify-content: space-between;
	margin-bottom: 24px;
}

.loading-wrap {
	padding: 40px 0;
}

.empty-wrap {
	text-align: center;
	padding: 80px 0;
}

.text-secondary {
	color: var(--text-secondary);
}
</style>
