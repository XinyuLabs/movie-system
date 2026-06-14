<template>
  <div class="movie-card" @click="goDetail">
    <div class="card-poster">
      <img :src="movie.posterUrl" :alt="movie.title" />
      <span class="card-rating">{{ movie.rating }}</span>
      <span class="card-status" :class="'status-' + movie.status.toLowerCase()">{{ statusText }}</span>
      <div class="card-overlay">
        <h3 class="card-title">{{ movie.title }}</h3>
        <div class="card-meta">
          <span class="card-year">{{ movie.year }}</span>
          <span class="card-genres">{{ movie.genres }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue"
import { useRouter } from "vue-router"
import type { Movie } from "@/types/movie"

const props = defineProps<{
  movie: Movie
}>()

const router = useRouter()

const statusText = computed(() => {
  const map: Record<string, string> = {
    SHOWING: "正在热映",
    COMING_SOON: "即将上映",
    ENDED: "已下架",
    CANCELLED: "已取消",
  }
  return map[props.movie.status] || props.movie.status
})

function goDetail() {
  router.push(`/movie/${props.movie.id}`)
}
</script>

<style scoped>
.movie-card {
  border-radius: var(--border-radius);
  overflow: hidden;
  box-shadow: var(--shadow-card);
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.movie-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-hover);
}

.card-poster {
  position: relative;
  width: 100%;
  aspect-ratio: 2 / 3;
  overflow: hidden;
  background: var(--bg-body);
}

.card-poster img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.card-status {
  position: absolute;
  top: 8px;
  left: 8px;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: var(--border-radius-sm);
}

.status-showing {
  background: rgba(var(--blue-rgb), 0.85);
  color: var(--white);
}

.status-coming_soon {
  background: rgba(var(--yellow-rgb), 0.85);
  color: var(--white);
}

.status-ended,
.status-cancelled {
  background: rgba(var(--black-rgb), 0.55);
  color: #ccc;
}

.card-rating {
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(var(--black-rgb), 0.65);
  color: var(--yellow);
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: var(--border-radius-sm);
}

.card-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 30px 10px 10px;
  background: linear-gradient(transparent, rgba(var(--black-rgb), 0.8));
  color: var(--white);
}

.card-title {
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-bottom: 4px;
}

.card-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  opacity: 0.85;
}

.card-year {
  flex-shrink: 0;
}

.card-genres {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>