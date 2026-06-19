<template>
  <div class="review-list">
    <!-- 评分概要 -->
    <div v-if="rating" class="rating-summary">
      <span class="rating-score">{{ rating.avgRating.toFixed(1) }}</span>
      <el-rate :model-value="rating.avgRating / 2" disabled allow-half :max="5" />
      <span class="rating-count">{{ rating.count }} 人评分</span>
    </div>

    <!-- 排序 -->
    <div class="sort-bar">
      <span
        v-for="opt in sortOptions"
        :key="opt.value"
        class="sort-btn"
        :class="{ active: activeSort === opt.value }"
        @click="switchSort(opt.value)"
      >{{ opt.label }}</span>
    </div>

    <!-- 加载中 -->
    <div v-if="loading" class="loading-wrap" style="padding: 40px 0;">
      <el-skeleton :rows="3" animated />
    </div>

    <!-- 评论列表 -->
    <div v-else-if="reviews.length === 0" class="empty-wrap" style="padding: 40px 0; text-align: center;">
      <p class="text-secondary">暂无评论，来写第一条吧</p>
    </div>

    <template v-else>
      <div v-for="review in reviews" :key="review.id" class="review-card">
        <div class="review-header">
          <span class="review-avatar">{{ review.nickname?.charAt(0)?.toUpperCase() || '?' }}</span>
          <span class="review-nickname">{{ review.nickname || review.username }}</span>
          <el-rate :model-value="review.rating / 2" disabled allow-half :max="5" size="small" />
          <span class="review-time">{{ formatTime(review.createTime) }}</span>
        </div>
        <div class="review-content">{{ review.content }}</div>
      </div>

      <div class="pagination-wrap" style="margin-top: 20px; text-align: center;">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          small
          @current-change="fetchReviews"
        />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from "vue";
import { getMovieReviews, getMovieRating } from "@/api/review";
import type { ReviewDTO, MovieRatingDTO } from "@/api/review";

const props = defineProps<{ movieId: number }>();

const loading = ref(false);
const reviews = ref<ReviewDTO[]>([]);
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const sortBy = ref("createTime");
const sortDir = ref("desc");
const activeSort = ref("createTime"); // 跟踪当前高亮选项（唯一 value）
const rating = ref<MovieRatingDTO | null>(null);

const sortOptions = [
  { label: "最新", value: "createTime" },
  { label: "评分最高", value: "rating_desc", sortBy: "rating", dir: "desc" },
  { label: "评分最低", value: "rating_asc", sortBy: "rating", dir: "asc" },
];

onMounted(async () => {
  await Promise.all([fetchRating(), fetchReviews()]);
});

watch(() => props.movieId, () => {
  page.value = 1;
  Promise.all([fetchRating(), fetchReviews()]);
});

function switchSort(value: string) {
  activeSort.value = value;
  const opt = sortOptions.find(o => o.value === value);
  if (opt) {
    sortBy.value = opt.sortBy || opt.value;
    sortDir.value = opt.dir || "desc";
  }
  page.value = 1;
  fetchReviews();
}

async function fetchRating() {
  try {
    const res = await getMovieRating(props.movieId);
    rating.value = res.data.data;
  } catch {
    rating.value = null;
  }
}

async function fetchReviews() {
  loading.value = true;
  try {
    const res = await getMovieReviews(props.movieId, {
      page: page.value,
      pageSize,
      sortBy: sortBy.value,
      sortDir: sortDir.value,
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

function formatTime(t: string) {
  if (!t) return "";
  return t.substring(0, 10);
}
</script>

<style scoped>
.rating-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 16px;
  background: var(--bg-card);
  border-radius: 8px;
}
.rating-score {
  font-size: 32px;
  font-weight: 700;
  color: var(--text-primary);
}
.rating-count {
  font-size: 13px;
  color: var(--text-secondary);
}
.sort-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
.sort-btn {
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 13px;
  cursor: pointer;
  color: var(--text-regular);
  border: 1px solid var(--border-color);
}
.sort-btn.active {
  color: var(--blue);
  border-color: var(--blue);
  background: rgba(64, 158, 255, 0.06);
}
.review-card {
  padding: 16px 0;
  border-bottom: 1px solid var(--border-color);
}
.review-card:last-child {
  border-bottom: none;
}
.review-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.review-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--blue);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}
.review-nickname {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}
.review-time {
  margin-left: auto;
  font-size: 12px;
  color: var(--text-secondary);
}
.review-content {
  font-size: 14px;
  line-height: 1.6;
  color: var(--text-regular);
  white-space: pre-wrap;
}
</style>
