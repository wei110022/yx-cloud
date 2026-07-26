<template>
  <div class="dashboard-container">
    <!-- 第一行：统计卡片 -->
    <el-row :gutter="16">
      <el-col :span="24">
        <StatsCard :stats="statsData" :loading="statsLoading" />
      </el-col>
    </el-row>

    <!-- 第二行：左右两栏 -->
    <el-row :gutter="16">
      <!-- 左侧：待办任务 + 审批趋势 -->
      <el-col :xs="24" :lg="14">
        <div class="dashboard-column">
          <TodoList :list="todoData" :loading="todoLoading" />
          <TrendChart
            :data="trendData"
            :loading="trendLoading"
            @change="handleTrendChange"
            @retry="handleTrendRetry"
          />
        </div>
      </el-col>

      <!-- 右侧：快捷入口 + 审批动态 + 系统公告 -->
      <el-col :xs="24" :lg="10">
        <div class="dashboard-column">
          <QuickEntry />
          <ActivityTimeline :list="activityData" :loading="activityLoading" />
          <NoticePanel :list="noticeData" :loading="noticeLoading" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import useUserStore from '@/store/modules/user'
import { getCategoryStats, getTrendStats, getRecentActivities } from '@/api/approval/stats'
import { getTodoCards } from '@/api/approval/cards'
import { listNotice } from '@/api/system/notice'
import StatsCard from './dashboard/StatsCard.vue'
import TodoList from './dashboard/TodoList.vue'
import TrendChart from './dashboard/TrendChart.vue'
import QuickEntry from './dashboard/QuickEntry.vue'
import ActivityTimeline from './dashboard/ActivityTimeline.vue'
import NoticePanel from './dashboard/NoticePanel.vue'

const userStore = useUserStore()
const userId = computed(() => userStore.name)

// 统计卡片
const statsData = ref<any[]>([])
const statsLoading = ref(false)

// 待办任务
const todoData = ref<any[]>([])
const todoLoading = ref(false)

// 审批趋势
const trendData = ref<any[] | null>(null)
const trendLoading = ref(false)
const trendDays = ref(7)

// 审批动态
const activityData = ref<any[]>([])
const activityLoading = ref(false)

// 系统公告
const noticeData = ref<any[]>([])
const noticeLoading = ref(false)

/** 加载统计卡片数据 */
const fetchStats = async () => {
  statsLoading.value = true
  try {
    const res = await getCategoryStats(userId.value)
    statsData.value = res.data || []
  } catch {
    statsData.value = []
  } finally {
    statsLoading.value = false
  }
}

/** 加载待办任务数据 */
const fetchTodo = async () => {
  todoLoading.value = true
  try {
    const res = await getTodoCards({ userId: userId.value, pageNum: 1, pageSize: 5 })
    todoData.value = res.rows || []
  } catch {
    todoData.value = []
  } finally {
    todoLoading.value = false
  }
}

/** 加载审批趋势数据 */
const fetchTrend = async (days?: number) => {
  if (days !== undefined) {
    trendDays.value = days
  }
  trendLoading.value = true
  try {
    const res = await getTrendStats(userId.value, trendDays.value)
    trendData.value = res.data || []
  } catch {
    trendData.value = null
  } finally {
    trendLoading.value = false
  }
}

/** 加载审批动态数据 */
const fetchActivity = async () => {
  activityLoading.value = true
  try {
    const res = await getRecentActivities(userId.value, 10)
    activityData.value = res.data || []
  } catch {
    activityData.value = []
  } finally {
    activityLoading.value = false
  }
}

/** 加载系统公告数据 */
const fetchNotice = async () => {
  noticeLoading.value = true
  try {
    const res = await listNotice({ status: '0', pageNum: 1, pageSize: 5 } as any)
    noticeData.value = res.rows || []
  } catch {
    noticeData.value = []
  } finally {
    noticeLoading.value = false
  }
}

/** 趋势图切换天数 */
const handleTrendChange = (days: number) => {
  fetchTrend(days)
}

/** 趋势图重试 */
const handleTrendRetry = () => {
  fetchTrend()
}

onMounted(() => {
  Promise.allSettled([
    fetchStats(),
    fetchTodo(),
    fetchTrend(),
    fetchActivity(),
    fetchNotice()
  ])
})
</script>

<style scoped>
.dashboard-container {
  padding: 20px;
  background-color: var(--el-bg-color-page);
  min-height: calc(100vh - 84px);
}

.dashboard-column {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
</style>
