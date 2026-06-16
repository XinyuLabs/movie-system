<template>
	<el-dialog
		:model-value="visible"
		@update:model-value="$emit('update:visible', $event)"
		title="选择座位"
		width="700px"
		:close-on-click-modal="false"
		@close="handleRelease"
		destroy-on-close
	>
		<div v-if="loading" class="loading-wrap">
			<el-skeleton :rows="8" animated />
		</div>

		<template v-else-if="seats.length">
			<SeatMap
				v-model:selected-ids="selectedIds"
				:seats="seats"
				:disabled="locked"
			/>

			<div v-if="selectedIds.length" class="bottom-bar">
				<div class="selected-info">
					已选：
					<span v-for="id in selectedIds" :key="id" class="selected-tag">
						{{ labelMap[id] }}
					</span>
				</div>
				<div class="bottom-actions">
					<template v-if="locked">
						<span class="countdown">{{ remaining }}</span>
						<el-button @click="handleRelease">取消</el-button>
					</template>
					<el-button
						v-else
						type="primary"
						:loading="locking"
						@click="handleLock"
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
import { getSeatMap, lockSeats, releaseSeats } from "@/api/seat";
import type { SeatDTO } from "@/api/seat";
import SeatMap from "@/components/SeatMap.vue";

const props = defineProps<{
	visible: boolean;
	showtimeId: number;
}>();

const emit = defineEmits<{
	"update:visible": [value: boolean];
}>();

const seats = ref<SeatDTO[]>([]);
const selectedIds = ref<number[]>([]);
const loading = ref(false);
const locking = ref(false);
const locked = ref(false);
const labelMap = ref<Record<number, string>>({});

// 锁定倒计时
const remaining = ref("");
let expiresAt = 0;
let timer: ReturnType<typeof setInterval> | null = null;

watch(
	() => props.visible,
	async (val) => {
		if (val) {
			await loadSeats();
		} else {
			cleanup();
		}
	}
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
	clearTimer();
	selectedIds.value = [];
	locked.value = false;
	expiresAt = 0;
}

function clearTimer() {
	if (timer) {
		clearInterval(timer);
		timer = null;
	}
}

async function handleLock() {
	if (!selectedIds.value.length) return;
	locking.value = true;
	try {
		const res = await lockSeats(props.showtimeId, selectedIds.value);
		expiresAt = res.data.data;
		locked.value = true;
		updateRemaining();
		timer = setInterval(updateRemaining, 1000);
		ElMessage.success("选座成功，请在 10 分钟内完成支付");
	} catch (err: any) {
		ElMessage.error(err.response?.data?.message || "选座失败，请重试");
	} finally {
		locking.value = false;
	}
}

async function handleRelease() {
	clearTimer();
	await releaseSeats(props.showtimeId, selectedIds.value);
	selectedIds.value = [];
	locked.value = false;
	expiresAt = 0;
	ElMessage.info("已取消选座");
}

function updateRemaining() {
	const diff = expiresAt - Date.now();
	if (diff <= 0) {
		remaining.value = "00:00";
		clearTimer();
		releaseSeats(props.showtimeId, selectedIds.value);
		selectedIds.value = [];
		locked.value = false;
		ElMessage.warning("选座已超时，请重新选座");
		return;
	}
	const m = Math.floor(diff / 60000);
	const s = Math.floor((diff % 60000) / 1000);
	remaining.value = `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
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

.bottom-actions {
	display: flex;
	align-items: center;
	gap: 16px;
}

.countdown {
	font-size: 18px;
	font-weight: 700;
	color: var(--blue);
	font-variant-numeric: tabular-nums;
}
</style>
