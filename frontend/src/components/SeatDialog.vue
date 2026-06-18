<template>
	<el-dialog
		:model-value="visible"
		@update:model-value="$emit('update:visible', $event)"
		title="选择座位"
		width="700px"
		:close-on-click-modal="false"
		@close="handleDialogClose"
		destroy-on-close
	>
		<div v-if="loading" class="loading-wrap">
			<el-skeleton :rows="8" animated />
		</div>

		<template v-else-if="seats.length">
		<SeatMap
			v-model:selected-ids="selectedIds"
			:seats="seats"
		/>

			<div v-if="selectedIds.length" class="bottom-bar">
				<div class="selected-info">
					已选：
					<span v-for="id in selectedIds" :key="id" class="selected-tag">
						{{ labelMap[id] }}
					</span>
					<span class="total-price">¥{{ price * selectedIds.length }}</span>
				</div>
				<div class="bottom-actions">
					<el-button
						type="primary"
						:loading="creating"
						@click="handleCreateOrder"
					>
						确认选座
					</el-button>
				</div>
			</div>
		</template>

		<el-empty v-else description="暂无座位数据" />
	</el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { getSeatMap } from "@/api/seat";
import { createOrder } from "@/api/order";
import type { SeatDTO } from "@/api/seat";
import type { OrderDTO } from "@/api/order";
import SeatMap from "@/components/SeatMap.vue";

const props = defineProps<{
	visible: boolean;
	showtimeId: number;
	price: number;
}>();

const emit = defineEmits<{
	"update:visible": [value: boolean];
	"order-created": [order: OrderDTO];
}>();

const seats = ref<SeatDTO[]>([]);
const selectedIds = ref<number[]>([]);
const loading = ref(false);
const creating = ref(false);
const labelMap = ref<Record<number, string>>({});

watch(
	() => props.visible,
	async (val) => {
		if (val) {
			await loadSeats();
		} else {
			cleanup();
		}
	},
);

async function loadSeats() {
	loading.value = true;
	try {
		const res = await getSeatMap(props.showtimeId);
		seats.value = res.data.data;
		seats.value.forEach((s) => {
			labelMap.value[s.seatId] = s.rowLabel + s.colLabel;
		});
	} catch {
		ElMessage.error("获取座位失败");
	} finally {
		loading.value = false;
	}
}

function cleanup() {
	selectedIds.value = [];
}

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
	} finally {
		creating.value = false;
	}
}

function handleDialogClose() {
	// 未下单直接关闭弹窗 → 无操作（座位未被锁定）
	cleanup();
}
</script>

<style scoped>
.loading-wrap {
	min-height: 300px;
}

.bottom-bar {
	margin-top: 20px;
	display: flex;
	align-items: center;
	justify-content: space-between;
	padding: 12px 0;
	border-top: 1px solid var(--border-color);
}

.selected-info {
	font-size: 14px;
	color: var(--text-regular);
	display: flex;
	align-items: center;
	gap: 6px;
	flex-wrap: wrap;
}

.selected-tag {
	background: var(--yellow);
	color: var(--white);
	padding: 2px 8px;
	border-radius: 4px;
	font-size: 13px;
}

.total-price {
	font-size: 16px;
	font-weight: 700;
	color: var(--blue);
	margin-left: 8px;
}

.bottom-actions {
	display: flex;
	align-items: center;
	gap: 16px;
}
</style>
