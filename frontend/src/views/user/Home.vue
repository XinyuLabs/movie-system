<template>
	<div class="page-container">
		<BannerCarousel :movies="topMovies" />

		<!-- 搜索框 -->
		<div class="search-bar">
			<el-input
				v-model="keyword"
				placeholder="搜索电影名称..."
				clearable
				@keyup.enter="onSearch"
				@clear="onSearch"
			>
				<template #prefix>
					<el-icon><Search /></el-icon>
				</template>
			</el-input>
			<el-button type="primary" @click="onSearch">搜索</el-button>
		</div>

		<!-- 分类标签 -->
		<div class="genre-tags">
			<span
				v-for="genre in genres"
				:key="genre"
				class="genre-tag"
				:class="{ active: activeGenre === genre }"
				@click="switchGenre(genre)"
			>
				{{ genre }}
			</span>
		</div>

		<!-- 正在热映 -->
		<h2 class="section-title">正在热映</h2>

		<!-- 电影网格 -->
		<div class="movie-grid">
			<MovieCard v-for="movie in movies" :key="movie.id" :movie="movie" />
		</div>

		<!-- 分页 -->
		<div class="pagination-wrap">
			<el-pagination
				v-model:current-page="page"
				:page-size="pageSize"
				:total="total"
				layout="prev, pager, next"
				@current-change="onPageChange"
			/>
		</div>
	</div>
</template>

<script setup lang="ts">
import { ref, onMounted } from "vue";
import { Search } from "@element-plus/icons-vue";
import { getTopMovies, getMovies } from "@/api/movie";
import type { Movie } from "@/types/movie";
import BannerCarousel from "@/components/BannerCarousel.vue";
import MovieCard from "@/components/MovieCard.vue";

const genres = [
	"全部",
	"剧情",
	"喜剧",
	"动作",
	"爱情",
	"科幻",
	"悬疑",
	"动画",
	"犯罪",
];

const topMovies = ref<Movie[]>([]);
const movies = ref<Movie[]>([]);
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const activeGenre = ref("全部");
const keyword = ref("");

onMounted(async () => {
	const [topRes, listRes] = await Promise.all([
		getTopMovies(),
		getMovies({ page: page.value, pageSize }),
	]);
	topMovies.value = topRes.data.data;
	movies.value = listRes.data.data.list;
	total.value = listRes.data.data.total;
});

function switchGenre(genre: string) {
	activeGenre.value = genre;
	page.value = 1;
	fetchMovies();
}

function onPageChange(newPage: number) {
	page.value = newPage;
	fetchMovies();
}

function onSearch() {
	page.value = 1;
	fetchMovies();
}

async function fetchMovies() {
	const params: {
		page: number;
		pageSize: number;
		genre?: string;
		keyword?: string;
	} = {
		page: page.value,
		pageSize,
	};
	if (activeGenre.value !== "全部") {
		params.genre = activeGenre.value;
	}
	if (keyword.value.trim()) {
		params.keyword = keyword.value.trim();
	}
	const res = await getMovies(params);
	movies.value = res.data.data.list;
	total.value = res.data.data.total;
}
</script>

<style scoped>
.search-bar {
	display: flex;
	gap: 12px;
	margin-bottom: 20px;
}

.search-bar .el-input {
	max-width: 420px;
}

.section-title {
	font-size: 20px;
	font-weight: 600;
	margin-bottom: 16px;
	color: var(--text-primary);
}

.genre-tags {
	display: flex;
	flex-wrap: wrap;
	gap: 10px;
	margin-bottom: 20px;
}

.genre-tag {
	padding: 6px 18px;
	border-radius: 20px;
	font-size: 14px;
	background: var(--bg-card);
	color: var(--text-regular);
	cursor: pointer;
	border: 1px solid var(--border-color);
	transition: all 0.2s;
}

.genre-tag:hover {
	color: var(--blue);
	border-color: var(--blue);
}

.genre-tag.active {
	background: var(--blue);
	color: var(--white);
	border-color: var(--blue);
}

.movie-grid {
	display: grid;
	grid-template-columns: repeat(5, 1fr);
	gap: 20px;
	margin-bottom: 30px;
}

.pagination-wrap {
	display: flex;
	justify-content: center;
	padding-bottom: 30px;
}
</style>
