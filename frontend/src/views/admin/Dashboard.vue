<template>
  <div class="dashboard">
    <h2 class="page-title">数据大屏</h2>

    <!-- 加载中 -->
    <div v-if="loading" class="loading-wrap">
      <el-skeleton :rows="10" animated />
    </div>

    <!-- 错误 -->
    <div v-else-if="error" class="error-wrap">
      <p>{{ error }}</p>
      <el-button type="primary" @click="fetchData">重新加载</el-button>
    </div>

    <!-- Dashboard 内容 -->
    <template v-else-if="data">
      <!-- Row 1: KPI Cards -->
      <div class="kpi-row">
        <div class="kpi-card" style="--accent: #409eff">
          <div class="kpi-icon">💰</div>
          <div class="kpi-value">{{ formatMoney(data.kpi.totalRevenue) }}</div>
          <div class="kpi-label">总票房</div>
        </div>
        <div class="kpi-card" style="--accent: #67c23a">
          <div class="kpi-icon">🎫</div>
          <div class="kpi-value">{{ data.kpi.totalOrders.toLocaleString() }}</div>
          <div class="kpi-label">总订单</div>
        </div>
        <div class="kpi-card" style="--accent: #e6a23c">
          <div class="kpi-icon">👤</div>
          <div class="kpi-value">{{ data.kpi.totalUsers.toLocaleString() }}</div>
          <div class="kpi-label">总用户</div>
        </div>
        <div class="kpi-card" style="--accent: #b37feb">
          <div class="kpi-icon">⭐</div>
          <div class="kpi-value">{{ data.kpi.avgRating.toFixed(1) }}</div>
          <div class="kpi-label">全站均评</div>
        </div>
      </div>

      <!-- Row 2: Two Charts -->
      <div class="charts-row">
        <div class="chart-card">
          <h3 class="chart-title">票房趋势（近30天）</h3>
          <VChart class="chart" :option="revenueOption" autoresize />
        </div>
        <div class="chart-card">
          <h3 class="chart-title">新增订单趋势（近30天）</h3>
          <VChart class="chart" :option="orderOption" autoresize />
        </div>
      </div>

      <!-- Row 3: Rating Distribution -->
      <div class="chart-card full">
        <h3 class="chart-title">评分分布</h3>
        <VChart class="chart" :option="ratingOption" autoresize />
      </div>

      <!-- Row 4: Two Tables -->
      <div class="tables-row">
        <div class="table-card">
          <h3 class="chart-title">票房 Top 10</h3>
          <el-table :data="data.boxOfficeTop10" stripe size="small" style="width: 100%">
            <el-table-column label="#" width="60" align="center">
              <template #default="{ $index }">
                <span v-if="$index === 0" class="rank-medal gold">🥇</span>
                <span v-else-if="$index === 1" class="rank-medal silver">🥈</span>
                <span v-else-if="$index === 2" class="rank-medal bronze">🥉</span>
                <span v-else>{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="movieTitle" label="电影名称" show-overflow-tooltip />
            <el-table-column label="票房（元）" width="140" align="right">
              <template #default="{ row }">
                {{ formatMoney(row.revenue) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="table-card">
          <h3 class="chart-title">评分 Top 5</h3>
          <el-table :data="data.topRated5" stripe size="small" style="width: 100%">
            <el-table-column label="#" width="60" align="center">
              <template #default="{ $index }">{{ $index + 1 }}</template>
            </el-table-column>
            <el-table-column prop="movieTitle" label="电影名称" show-overflow-tooltip />
            <el-table-column label="均分" width="80" align="center">
              <template #default="{ row }">
                <span class="rating-star">⭐ {{ row.avgRating.toFixed(1) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="评价数" width="100" align="center">
              <template #default="{ row }">{{ row.count }} 条</template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { getDashboard, type DashboardDTO } from '@/api/dashboard'

use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent])

const loading = ref(true)
const error = ref('')
const data = ref<DashboardDTO | null>(null)

async function fetchData() {
  loading.value = true
  error.value = ''
  try {
    const res = await getDashboard()
    data.value = res.data.data
  } catch (e: any) {
    error.value = e?.message || '加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(fetchData)

// ─── 格式化 ───
function formatMoney(val: number): string {
  return '¥' + val.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// ─── 票房趋势图 ───
const revenueOption = computed(() => {
  if (!data.value) return {}
  return {
    tooltip: { trigger: 'axis', valueFormatter: (v: number) => formatMoney(v) },
    grid: { left: 60, right: 20, bottom: 30, top: 20 },
    xAxis: {
      type: 'category',
      data: data.value.revenueTrend.map(d => d.date.slice(5)),
      axisLabel: { rotate: 45, fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      axisLabel: { formatter: (v: number) => '¥' + (v >= 10000 ? (v / 10000).toFixed(0) + 'w' : v) }
    },
    series: [{
      type: 'line',
      data: data.value.revenueTrend.map(d => d.value),
      smooth: true,
      lineStyle: { color: '#409eff', width: 2 },
      areaStyle: { color: 'rgba(64, 158, 255, 0.1)' },
      showSymbol: false
    }]
  }
})

// ─── 新增订单趋势图 ───
const orderOption = computed(() => {
  if (!data.value) return {}
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, bottom: 30, top: 20 },
    xAxis: {
      type: 'category',
      data: data.value.orderTrend.map(d => d.date.slice(5)),
      axisLabel: { rotate: 45, fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1
    },
    series: [{
      type: 'line',
      data: data.value.orderTrend.map(d => d.value),
      smooth: true,
      lineStyle: { color: '#67c23a', width: 2 },
      areaStyle: { color: 'rgba(103, 194, 58, 0.1)' },
      showSymbol: false
    }]
  }
})

// ─── 评分分布图 ───
const ratingOption = computed(() => {
  if (!data.value) return {}
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, bottom: 30, top: 20 },
    xAxis: {
      type: 'category',
      data: data.value.ratingDistribution.map(d => d.rating + '分')
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'bar',
      data: data.value.ratingDistribution.map(d => ({
        value: d.count,
        itemStyle: { color: '#e6a23c' }
      })),
      barWidth: '50%',
      label: {
        show: true,
        position: 'top',
        formatter: (p: any) => p.value || ''
      }
    }]
  }
})
</script>

<style scoped>
.dashboard {
  max-width: 1200px;
}

.page-title {
  margin-bottom: 20px;
  font-size: 20px;
  font-weight: 600;
}

.loading-wrap,
.error-wrap {
  padding: 60px 0;
  text-align: center;
}

.error-wrap p {
  color: var(--el-color-danger);
  margin-bottom: 12px;
}

/* ─── KPI Cards ─── */
.kpi-row {
  display: flex;
  gap: 16px;
  margin-bottom: 20px;
}

.kpi-card {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  border-left: 4px solid var(--accent);
}

.kpi-icon {
  font-size: 22px;
  margin-bottom: 8px;
}

.kpi-value {
  font-size: 24px;
  font-weight: 700;
  color: var(--accent);
  margin-bottom: 4px;
}

.kpi-label {
  font-size: 13px;
  color: #909399;
}

/* ─── Chart Cards ─── */
.charts-row {
  display: flex;
  gap: 16px;
  margin-bottom: 20px;
}

.chart-card {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.chart-card.full {
  flex: none;
  width: 100%;
  margin-bottom: 20px;
}

.chart-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 12px;
  color: #303133;
}

.chart {
  width: 100%;
  height: 300px;
}

.chart-card.full .chart {
  height: 280px;
}

/* ─── Table Cards ─── */
.tables-row {
  display: flex;
  gap: 16px;
}

.table-card {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.rank-medal {
  font-size: 16px;
}

.rating-star {
  font-size: 13px;
  white-space: nowrap;
}

/* ─── Responsive ─── */
@media (max-width: 900px) {
  .kpi-row,
  .charts-row,
  .tables-row {
    flex-wrap: wrap;
  }
  .kpi-card,
  .chart-card,
  .table-card {
    flex: none;
    width: 100%;
  }
}
</style>
