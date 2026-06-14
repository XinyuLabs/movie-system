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
        >🎫 选座购票</el-button>
      </div>
    </div>

    <!-- 剧情简介 -->
    <div class="detail-section">
      <h3 class="section-title">剧情简介</h3>
      <p class="detail-summary">{{ movie.summary }}</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from "vue"
import { useRoute } from "vue-router"
import { getMovieById } from "@/api/movie"
import type { Movie } from "@/types/movie"

const route = useRoute()
const movie = ref<Movie | null>(null)

onMounted(async () => {
  const id = Number(route.params.id)
  const res = await getMovieById(id)
  movie.value = res.data.data
})

function formatList(jsonStr: string): string {
  try {
    const arr = JSON.parse(jsonStr)
    return Array.isArray(arr) ? arr.join(" / ") : jsonStr
  } catch {
    return jsonStr
  }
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
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--text-primary);
}

.detail-summary {
  font-size: 15px;
  line-height: 1.8;
  color: var(--text-regular);
}
</style>
