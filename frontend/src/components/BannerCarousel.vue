<template>
  <div class="banner-carousel">
    <el-carousel height="400px" trigger="click">
      <el-carousel-item v-for="movie in movies" :key="movie.id">
        <div class="banner-item">
          <div
            class="banner-bg"
            :style="{ backgroundImage: `url(${movie.posterUrl})` }"
          ></div>
          <div class="banner-content">
            <img class="banner-poster" :src="movie.posterUrl" :alt="movie.title" />
            <div class="banner-info">
              <h2 class="banner-title">{{ movie.title }}</h2>
              <div class="banner-meta">
                <span class="banner-rating">⭐ {{ movie.rating }}</span>
                <span class="banner-year">{{ movie.year }}</span>
                <span class="banner-genres">{{ movie.genres }}</span>
              </div>
              <p class="banner-desc">导演：{{ formatList(movie.directors) }}</p>
              <p class="banner-desc">演员：{{ formatList(movie.actors) }}</p>
            </div>
          </div>
        </div>
      </el-carousel-item>
    </el-carousel>
  </div>
</template>

<script setup lang="ts">
import type { Movie } from "@/types/movie"

defineProps<{
  movies: Movie[]
}>()

function formatList(jsonStr: string): string {
  try {
    const arr = JSON.parse(jsonStr)
    return Array.isArray(arr) ? arr.join(' / ') : jsonStr
  } catch {
    return jsonStr
  }
}
</script>

<style scoped>
.banner-carousel {
  border-radius: var(--border-radius);
  overflow: hidden;
  margin-bottom: 24px;
}

.banner-item {
  width: 100%;
  height: 100%;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}

.banner-bg {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  filter: blur(20px);
  transform: scale(1.1);
}

.banner-bg::after {
  content: '';
  position: absolute;
  inset: 0;
  background: rgba(var(--black-rgb), 0.55);
}

.banner-content {
  position: relative;
  display: flex;
  align-items: center;
  gap: 32px;
  width: 80%;
  max-width: 900px;
  z-index: 1;
}

.banner-poster {
  height: 300px;
  width: auto;
  border-radius: var(--border-radius-sm);
  box-shadow: 0 8px 24px rgba(var(--black-rgb), 0.4);
  flex-shrink: 0;
}

.banner-info {
  color: var(--white);
  flex: 1;
  min-width: 0;
}

.banner-title {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 12px;
}

.banner-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 14px;
  margin-bottom: 10px;
}

.banner-rating {
  color: var(--yellow);
  font-weight: 600;
}

.banner-desc {
  font-size: 13px;
  opacity: 0.8;
  margin-top: 4px;
}
</style>
