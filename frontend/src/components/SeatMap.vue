<template>
	<div class="seat-map">
		<div class="screen">🎬 银幕</div>

		<div class="seat-grid">
			<div class="row-labels">
				<div v-for="row in rows" :key="row" class="row-label">{{ row }}</div>
			</div>

			<div class="grid-body">
				<div class="col-labels">
					<div v-for="col in cols" :key="col" class="col-label">{{ col }}</div>
				</div>

				<div v-for="row in rows" :key="row" class="seat-row">
					<div
						v-for="seat in getRowSeats(row)"
						:key="seat.seatId"
						class="seat"
						:class="seatClass(seat)"
						@click="toggleSeat(seat)"
					/>
				</div>
			</div>
		</div>

		<div class="legend">
			<span class="legend-item"><span class="dot available" /> 可选</span>
			<span class="legend-item"><span class="dot sold" /> 已售</span>
		</div>
	</div>
</template>

<script setup lang="ts">
import { computed } from "vue";

export interface SeatDTO {
	showSeatId: number;
	seatId: number;
	rowLabel: string;
	colLabel: string;
	type: string;
	status: string;
}

const props = defineProps<{
	seats: SeatDTO[];
	selectedIds: number[];
	disabled?: boolean;
}>();

const emit = defineEmits<{
	(e: "update:selectedIds", ids: number[]): void;
}>();

const rows = computed(() => {
	const set = new Set<string>();
	props.seats.forEach((s) => set.add(s.rowLabel));
	return Array.from(set).sort();
});

const cols = computed(() => {
	const set = new Set<string>();
	props.seats.forEach((s) => set.add(s.colLabel));
	return Array.from(set).sort((a, b) => Number(a) - Number(b));
});

function getRowSeats(row: string) {
	return props.seats.filter((s) => s.rowLabel === row);
}

function seatClass(seat: SeatDTO) {
	if (props.selectedIds.includes(seat.seatId)) return "selected";
	if (seat.status === "SOLD") return "sold";
	if (seat.status === "LOCKED") return "locked";
	return "available";
}

function toggleSeat(seat: SeatDTO) {
	if (props.disabled || seat.status !== "AVAILABLE") return;
	const ids = [...props.selectedIds];
	const idx = ids.indexOf(seat.seatId);
	if (idx >= 0) {
		ids.splice(idx, 1);
	} else {
		ids.push(seat.seatId);
	}
	emit("update:selectedIds", ids);
}
</script>

<style scoped>
.seat-map {
	max-width: 600px;
	margin: 0 auto;
}

.screen {
	text-align: center;
	font-size: 14px;
	color: var(--text-secondary);
	background: var(--bg-card);
	border: 1px solid var(--border-color);
	border-radius: var(--border-radius);
	padding: 8px 0;
	margin-bottom: 32px;
	letter-spacing: 4px;
}

.seat-grid {
	display: flex;
	gap: 8px;
	justify-content: center;
}

.row-labels {
	display: flex;
	flex-direction: column;
	gap: 6px;
	padding-top: 24px;
}

.row-label {
	height: 36px;
	display: flex;
	align-items: center;
	justify-content: center;
	width: 20px;
	font-size: 13px;
	color: var(--text-secondary);
}

.grid-body {
	flex: 1;
}

.col-labels {
	display: flex;
	gap: 6px;
	margin-bottom: 6px;
	justify-content: center;
}

.col-label {
	width: 36px;
	text-align: center;
	font-size: 13px;
	color: var(--text-secondary);
}

.seat-row {
	display: flex;
	gap: 6px;
	margin-bottom: 6px;
	justify-content: center;
}

.seat {
	width: 36px;
	height: 36px;
	border-radius: 6px;
	cursor: pointer;
	transition: all 0.15s;
	border: 1px solid transparent;
}

.seat.available {
	background: var(--white);
	border-color: var(--border-color);
}

.seat.available:hover {
	border-color: var(--blue);
	transform: scale(1.1);
}

.seat.selected {
	background: var(--yellow);
	border-color: var(--yellow);
}

.seat.locked {
	background: #e6a23c;
	border-color: #e6a23c;
	cursor: default;
}

.seat.sold {
	background: var(--border-color);
	border-color: var(--border-color);
	cursor: default;
}

.legend {
	display: flex;
	justify-content: center;
	gap: 24px;
	margin-top: 28px;
}

.legend-item {
	display: flex;
	align-items: center;
	gap: 6px;
	font-size: 13px;
	color: var(--text-secondary);
}

.dot {
	width: 14px;
	height: 14px;
	border-radius: 3px;
	display: inline-block;
}

.dot.available {
	background: var(--white);
	border: 1px solid var(--border-color);
}

.dot.locked {
	background: #e6a23c;
}

.dot.sold {
	background: var(--border-color);
}
</style>
