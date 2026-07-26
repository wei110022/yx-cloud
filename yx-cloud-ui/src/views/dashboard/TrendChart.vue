<template>
  <el-card class="trend-chart-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">审批趋势</span>
        <el-radio-group v-model="selectedDays" size="small" @change="handleDaysChange">
          <el-radio-button :value="7">近7天</el-radio-button>
          <el-radio-button :value="30">近30天</el-radio-button>
        </el-radio-group>
      </div>
    </template>

    <!-- 错误状态：data 为 null/undefined 且非 loading -->
    <div v-if="!data && !loading" class="trend-error">
      <span class="trend-error__text">数据加载失败</span>
      <el-button type="primary" link @click="handleRetry">重试</el-button>
    </div>

    <!-- 图表容器 -->
    <div v-else ref="chartRef" class="trend-chart"></div>
  </el-card>
</template>

<script setup lang="ts">
import * as echarts from 'echarts'

const props = defineProps<{
  data: any[]
  loading: boolean
}>()

const emit = defineEmits<{
  (e: 'change', days: number): void
  (e: 'retry'): void
}>()

const selectedDays = ref<number>(7)
const chartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null

/** 切换天数 */
const handleDaysChange = (days: number) => {
  emit('change', days)
}

/** 重试 */
const handleRetry = () => {
  emit('retry')
}

/** 初始化图表 */
const initChart = () => {
  if (!chartRef.value) return
  if (chartInstance) {
    chartInstance.dispose()
  }
  chartInstance = echarts.init(chartRef.value)
  updateChart()
}

/** 更新图表数据 */
const updateChart = () => {
  if (!chartInstance) return

  // loading 状态
  if (props.loading) {
    chartInstance.showLoading({
      text: '加载中...',
      color: '#409EFF',
      maskColor: 'rgba(255, 255, 255, 0.8)'
    })
    return
  }

  chartInstance.hideLoading()

  if (!props.data || props.data.length === 0) return

  const dates = props.data.map((item: any) => item.date)
  const counts = props.data.map((item: any) => item.count)

  chartInstance.setOption({
    tooltip: {
      trigger: 'axis',
      formatter: '{b}<br/>审批完成：{c} 件'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '10px',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: dates,
      axisLabel: {
        fontSize: 12,
        color: '#909399'
      },
      axisLine: {
        lineStyle: { color: '#E4E7ED' }
      }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: {
        fontSize: 12,
        color: '#909399'
      },
      splitLine: {
        lineStyle: { color: '#E4E7ED', type: 'dashed' }
      }
    },
    series: [
      {
        type: 'line',
        data: counts,
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: {
          width: 2,
          color: '#409EFF'
        },
        itemStyle: {
          color: '#409EFF'
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(64, 158, 255, 0.3)' },
            { offset: 1, color: 'rgba(64, 158, 255, 0.05)' }
          ])
        }
      }
    ]
  })
}

/** 处理窗口 resize */
const handleResize = () => {
  try {
    if (chartInstance && !chartInstance.isDisposed()) {
      chartInstance.resize()
    }
  } catch (e) {
    // 图表已销毁，忽略 resize
  }
}

// 监听 data 变化更新图表
watch(() => props.data, () => {
  if (chartInstance) {
    updateChart()
  } else {
    nextTick(() => initChart())
  }
})

// 监听 loading 变化
watch(() => props.loading, () => {
  if (chartInstance) {
    updateChart()
  }
})

onMounted(() => {
  nextTick(() => initChart())
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})
</script>

<style scoped>
.trend-chart-card {
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
}

.trend-chart-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.trend-chart-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.trend-chart {
  width: 100%;
  height: 300px;
}

.trend-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 300px;
  gap: 12px;
}

.trend-error__text {
  font-size: 14px;
  color: var(--el-text-color-secondary);
}
</style>
