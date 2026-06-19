<template>
	<div class="page-container" v-if="movie">
		<div class="detail-layout">
			<!-- 海报 -->
			<div class="detail-poster">
				<img :src="movie.posterUrl" :alt="movie.title" />
			</div>

			<!-- 信息 -->
			<div class="detail-info">
				<h1 class="detail-title">{{ movie.title }}</h1>
				<div class="detail-rating">
					<span class="rating-score">{{ movie.rating }}</span>
					<span class="rating-votes">{{ movie.votes }} 人评分</span>
				</div>
				<div class="detail-meta">
					<p><span class="meta-label">类型：</span>{{ movie.genres }}</p>
					<p><span class="meta-label">导演：</span>{{ formatList(movie.directors) }}</p>
					<p><span class="meta-label">演员：</span>{{ formatList(movie.actors) }}</p>
					<p><span class="meta-label">地区：</span>{{ movie.region }}</p>
					<p><span class="meta-label">语言：</span>{{ movie.language }}</p>
					<p><span class="meta-label">片长：</span>{{ movie.runtime }}</p>
					<p><span class="meta-label">上映：</span>{{ movie.releaseDate }}</p>
				</div>
				<el-button
					type="primary"
					size="large"
					class="buy-btn"
					:disabled="movie.status !== 'SHOWING'"
					:title="movie.status !== 'SHOWING' ? '该影片暂未上映' : ''"
					@click="openShowtimeDialog"
				>🎫 选座购票</el-button>
			</div>
		</div>

		<!-- 剧情简介 -->
		<div class="detail-section">
			<h3 class="section-title">剧情简介</h3>
			<p class="detail-summary">{{ movie.summary }}</p>
		</div>

		<!-- 评论区 -->
		<div class="detail-section">
			<h3 class="section-title">用户评论</h3>
			<ReviewList :movie-id="movieId" />
		</div>
	</div>

	<!-- 场次选择弹窗 -->
	<el-dialog
		v-model="showtimeVisible"
		title="选择场次"
		width="520px"
		destroy-on-close
	>
		<div v-if="showtimeLoading" class="loading-wrap">
			<el-skeleton :rows="3" animated />
		</div>

		<div v-else-if="showtimes.length === 0" class="empty-wrap">
			<p class="text-secondary">暂无场次信息</p>
		</div>

		<div v-else class="showtime-list">
			<div
				v-for="st in showtimes"
				:key="st.id"
				class="showtime-card"
				:class="{ ended: st.status !== 'SHOWING' }"
				@click="selectShowtime(st)"
			>
				<div class="showtime-date">{{ st.showDate }}</div>
				<div class="showtime-time">{{ st.showTime }}</div>
				<div class="showtime-hall">{{ st.hallName }}</div>
				<div class="showtime-price">¥{{ st.price }}</div>
				<el-button
					size="small"
					type="primary"
					:disabled="st.status !== 'SHOWING'"
				>
					{{ st.status === "SHOWING" ? "选座" : "已结束" }}
				</el-button>
			</div>
		</div>
	</el-dialog>

	<!-- 座位选择弹窗 -->
	<SeatDialog
		v-model:visible="seatVisible"
		:showtime-id="selectedShowtimeId"
		:price="selectedPrice"
		@order-created="handleOrderCreated"
	/>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { getMovieById, getMovieShowtimes } from "@/api/movie";
import type { ShowtimeInfo } from "@/api/movie";
import type { Movie } from "@/types/movie";
import type { OrderDTO } from "@/api/order";
import SeatDialog from "@/components/SeatDialog.vue";
import ReviewList from "@/components/ReviewList.vue";

const route = useRoute();
const router = useRouter();
const movie = ref<Movie | null>(null);
const movieId = computed(() => Number(route.params.id));

// 场次弹窗
const showtimeVisible = ref(false);
const showtimeLoading = ref(false);
const showtimes = ref<ShowtimeInfo[]>([]);

// 座位弹窗
const seatVisible = ref(false);
const selectedShowtimeId = ref(0);
const selectedPrice = ref(0);

onMounted(async () => {
	const id = Number(route.params.id);
	const res = await getMovieById(id);
	movie.value = res.data.data;
});

function formatList(jsonStr: string): string {
	try {
		const arr = JSON.parse(jsonStr);
		return Array.isArray(arr) ? arr.join(" / ") : jsonStr;
	} catch {
		return jsonStr;
	}
}

async function openShowtimeDialog() {
	showtimeVisible.value = true;
	if (showtimes.value.length) return; // 已有缓存
	showtimeLoading.value = true;
	try {
		const id = Number(route.params.id);
		const res = await getMovieShowtimes(id);
		showtimes.value = res.data.data;
	} catch {
		showtimes.value = [];
	} finally {
		showtimeLoading.value = false;
	}
}

function selectShowtime(st: ShowtimeInfo) {
	if (st.status !== "SHOWING") return;
	selectedShowtimeId.value = st.id;
	selectedPrice.value = st.price;
	showtimeVisible.value = false;
	seatVisible.value = true;
}

function handleOrderCreated(order: OrderDTO) {
	router.push(`/payment/${order.id}`);
}
</script>

<style scoped>
.detail-layout {
	display: flex;
	gap: 40px;
	margin-bottom: 40px;
}

.detail-poster {
	flex-shrink: 0;
	width: 300px;
	border-radius: var(--border-radius);
	overflow: hidden;
	box-shadow: var(--shadow-card);
}

.detail-poster img {
	width: 100%;
	display: block;
}

.detail-info {
	flex: 1;
	min-width: 0;
}

.detail-title {
	font-size: 28px;
	font-weight: 700;
	color: var(--text-primary);
	margin-bottom: 16px;
}

.detail-rating {
	display: flex;
	align-items: center;
	gap: 12px;
	margin-bottom: 24px;
}

.rating-score {
	font-size: 36px;
	font-weight: 700;
	color: var(--yellow);
}

.rating-votes {
	font-size: 14px;
	color: var(--text-secondary);
}

.detail-meta {
	font-size: 15px;
	line-height: 2;
	color: var(--text-regular);
	margin-bottom: 24px;
}

.meta-label {
	color: var(--text-secondary);
}

.buy-btn {
	font-size: 16px;
	padding: 12px 36px;
}

.detail-section {
	border-top: 1px solid var(--border-color);
	padding-top: 24px;
	margin-bottom: 24px;
}

.section-title {
	font-size: 18px;
	font-weight: 600;
	margin-bottom: 16px;
	color: var(--text-primary);
}

.detail-summary {
	font-size: 15px;
	line-height: 1.8;
	color: var(--text-regular);
}

.text-secondary {
	color: var(--text-secondary);
}

/* 弹窗内样式 */
.loading-wrap {
	min-height: 120px;
}

.empty-wrap {
	text-align: center;
	padding: 40px 0;
}

.showtime-list {
	display: flex;
	flex-direction: column;
	gap: 10px;
}

.showtime-card {
	display: flex;
	align-items: center;
	gap: 16px;
	padding: 12px 16px;
	background: var(--bg-card);
	border: 1px solid var(--border-color);
	border-radius: var(--border-radius);
	cursor: pointer;
	transition: all 0.2s;
}

.showtime-card:hover {
	border-color: var(--blue);
	box-shadow: var(--shadow-hover);
}

.showtime-card.ended {
	opacity: 0.5;
	cursor: default;
}

.showtime-card.ended:hover {
	border-color: var(--border-color);
	box-shadow: none;
}

.showtime-date {
	font-size: 14px;
	color: var(--text-secondary);
	min-width: 80px;
}

.showtime-time {
	font-size: 20px;
	font-weight: 700;
	color: var(--text-primary);
	min-width: 60px;
}

.showtime-hall {
	font-size: 14px;
	color: var(--text-regular);
	min-width: 80px;
}

.showtime-price {
	font-size: 18px;
	font-weight: 700;
	color: var(--blue);
	min-width: 70px;
}
</style>
