<template>
	<div>
		<h2 style="margin-bottom: 16px">评论管理</h2>

		<!-- 过滤条件 -->
		<div
			style="display: flex; gap: 12px; margin-bottom: 20px; align-items: center"
		>
			<el-input
				v-model="filterMovieTitle"
				placeholder="电影标题搜索"
				style="width: 200px"
				clearable
				@change="handleFilter"
			/>
			<el-button type="primary" @click="handleFilter">筛选</el-button>
			<el-button @click="resetFilter">重置</el-button>
		</div>

		<!-- 表格 -->
		<el-table
			:data="reviews"
			v-loading="loading"
			stripe
			border
			style="width: 100%"
		>
			<el-table-column label="电影" min-width="160" show-overflow-tooltip>
				<template #default="{ row }">
					<span>{{ row.movieTitle }}</span>
				</template>
			</el-table-column>
			<el-table-column label="用户" width="120">
				<template #default="{ row }">
					<span>{{ row.nickname || row.username }}</span>
				</template>
			</el-table-column>
			<el-table-column label="评分" width="130">
				<template #default="{ row }">
					<el-rate
						:model-value="row.rating / 2"
						disabled
						allow-half
						:max="5"
						size="small"
					/>
				</template>
			</el-table-column>
			<el-table-column
				prop="content"
				label="内容"
				min-width="200"
				show-overflow-tooltip
			/>
			<el-table-column prop="createTime" label="时间" width="120">
				<template #default="{ row }">
					{{ formatTime(row.createTime) }}
				</template>
			</el-table-column>
			<el-table-column label="操作" width="100" fixed="right">
				<template #default="{ row }">
					<el-popconfirm
						title="确定删除该评论？"
						confirm-button-text="删除"
						@confirm="handleDelete(row)"
					>
						<template #reference>
							<el-button
								type="danger"
								size="small"
								:loading="deletingId === row.id"
								>删除</el-button
							>
						</template>
					</el-popconfirm>
				</template>
			</el-table-column>
		</el-table>

		<!-- 分页 -->
		<div style="margin-top: 20px; display: flex; justify-content: center">
			<el-pagination
				v-model:current-page="page"
				:page-size="pageSize"
				:total="total"
				layout="prev, pager, next, total"
				@current-change="fetchReviews"
			/>
		</div>
	</div>
</template>

<script setup lang="ts">
import { ref, onMounted } from "vue";
import { ElMessage } from "element-plus";
import { getAdminReviews, adminDeleteReview } from "@/api/review";
import type { ReviewDTO } from "@/api/review";

const loading = ref(false);
const reviews = ref<ReviewDTO[]>([]);
const page = ref(1);
const pageSize = 20;
const total = ref(0);
const filterMovieTitle = ref("");
const deletingId = ref<number | null>(null);

onMounted(() => {
	fetchReviews();
});

function handleFilter() {
	page.value = 1;
	fetchReviews();
}

function resetFilter() {
	filterMovieTitle.value = "";
	page.value = 1;
	fetchReviews();
}

async function fetchReviews() {
	loading.value = true;
	try {
		const res = await getAdminReviews({
			movieTitle: filterMovieTitle.value || undefined,
			page: page.value,
			pageSize: pageSize,
		});
		reviews.value = res.data.data.list;
		total.value = res.data.data.total;
	} catch {
		reviews.value = [];
		total.value = 0;
	} finally {
		loading.value = false;
	}
}

async function handleDelete(review: ReviewDTO) {
	deletingId.value = review.id;
	try {
		await adminDeleteReview(review.id);
		ElMessage.success("评论已删除");
		await fetchReviews();
	} catch (err: any) {
		ElMessage.error(err.response?.data?.message || "删除失败");
	} finally {
		deletingId.value = null;
	}
}

function formatTime(t: string) {
	if (!t) return "";
	return t.substring(0, 10);
}
</script>
