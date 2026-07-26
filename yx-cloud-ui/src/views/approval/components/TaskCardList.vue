<template>
  <div class="task-card-list">
    <!-- 初始加载骨架屏 -->
    <div v-if="loading && taskList.length === 0" class="loading-container">
      <el-skeleton :rows="5" animated />
    </div>

    <!-- 空状态 -->
    <div v-else-if="!loading && taskList.length === 0 && !loadError" class="empty-container">
      <el-empty description="暂无数据" />
    </div>

    <!-- 初始加载失败 -->
    <div v-else-if="!loading && taskList.length === 0 && loadError" class="empty-container">
      <div class="load-error" @click="loadTasks()">
        <el-icon><WarningFilled /></el-icon>
        <span>加载失败，点击重试</span>
      </div>
    </div>

    <!-- 卡片列表 -->
    <div v-else class="card-list">
      <TaskCard
        v-for="task in taskList"
        :key="task.id"
        :task="task"
        :selected="selectedTask?.id === task.id"
        :is-draft="approvalStore.currentCategory === CategoryType.MY_DRAFT"
        @click="handleTaskClick(task)"
      />

      <!-- 底部状态区域 -->
      <div class="list-footer">
        <!-- 加载中 -->
        <div v-if="loadingMore" class="footer-loading">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>加载中...</span>
        </div>

        <!-- 加载失败 -->
        <div v-else-if="loadError" class="load-error" @click="loadMore">
          <el-icon><WarningFilled /></el-icon>
          <span>加载失败，点击重试</span>
        </div>

        <!-- 没有更多数据 -->
        <div v-else-if="!hasMore && taskList.length > 0" class="no-more">
          <el-divider>没有更多数据</el-divider>
        </div>

        <!-- IntersectionObserver 哨兵元素 -->
        <div v-show="hasMore && !loadingMore && !loadError" ref="sentinelRef" class="sentinel" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useApprovalStore } from '../store/approval'
import { CategoryType } from '../types/approval'
import type { TaskCardVO } from '../types/approval'
import TaskCard from './TaskCard.vue'
import { getTodoCards, getDoneCards, getMyStartedCards, getCcCards, getDraftCards } from '@/api/approval/cards'
import useUserStore from '@/store/modules/user'
import { Loading, WarningFilled } from '@element-plus/icons-vue'

const approvalStore = useApprovalStore()
const userStore = useUserStore()

const taskList = ref<TaskCardVO[]>([])
const loading = ref(false)
const loadingMore = ref(false)
const loadError = ref(false)
const pageNum = ref(1)
const pageSize = 20
const total = ref(0)

// IntersectionObserver 哨兵元素
const sentinelRef = ref<HTMLElement>()
let observer: IntersectionObserver | null = null

// 选中的任务
const selectedTask = computed(() => approvalStore.selectedTask)

// 是否还有更多数据
const hasMore = computed(() => taskList.value.length < total.value)

// 获取 API 方法
const getApiMethod = () => {
  switch (approvalStore.currentCategory) {
    case CategoryType.TODO:
      return getTodoCards
    case CategoryType.DONE:
      return getDoneCards
    case CategoryType.MY_STARTED:
      return getMyStartedCards
    case CategoryType.CC:
      return getCcCards
    case CategoryType.MY_DRAFT:
      return getDraftCards
    default:
      return getTodoCards
  }
}

// 加载任务列表（首次加载或切换分类时）
const loadTasks = async () => {
  // processKey 未就绪时不加载，等 Navigator 设置好后 watch 会触发
  if (approvalStore.currentProcessKey === undefined) return

  loading.value = true
  loadError.value = false
  pageNum.value = 1
  taskList.value = []
  total.value = 0

  try {
    const userId = userStore.name
    const apiMethod = getApiMethod()

    const response = await apiMethod({
      userId,
      processDefinitionKey: approvalStore.currentProcessKey,
      pageNum: pageNum.value,
      pageSize,
      ...approvalStore.filterParams
    })

    const rows = response.rows || []
    total.value = response.total || 0
    taskList.value = rows

    // 默认选中第一条
    if (rows.length > 0) {
      approvalStore.selectTask(rows[0])
    } else {
      approvalStore.selectTask(undefined as any)
    }
  } catch (error) {
    console.error('加载任务列表失败:', error)
    loadError.value = true
  } finally {
    loading.value = false
  }
}

// 加载更多（无限滚动触发）
const loadMore = async () => {
  if (!hasMore.value || loadingMore.value) return

  loadingMore.value = true
  loadError.value = false
  pageNum.value++

  try {
    const userId = userStore.name
    const apiMethod = getApiMethod()

    const response = await apiMethod({
      userId,
      processDefinitionKey: approvalStore.currentProcessKey,
      pageNum: pageNum.value,
      pageSize,
      ...approvalStore.filterParams
    })

    const rows = response.rows || []
    total.value = response.total || 0
    taskList.value.push(...rows)
  } catch (error) {
    console.error('加载更多失败:', error)
    // 加载失败时回退页码，下次重试时使用正确的页码
    pageNum.value--
    loadError.value = true
  } finally {
    loadingMore.value = false
  }
}

// 初始化 IntersectionObserver
const initObserver = () => {
  destroyObserver()

  observer = new IntersectionObserver(
    (entries) => {
      if (entries[0].isIntersecting && !loading.value && !loadingMore.value && hasMore.value && !loadError.value) {
        loadMore()
      }
    },
    { threshold: 0.1 }
  )

  if (sentinelRef.value) {
    observer.observe(sentinelRef.value)
  }
}

// 销毁 IntersectionObserver
const destroyObserver = () => {
  if (observer) {
    observer.disconnect()
    observer = null
  }
}

// 点击任务
const handleTaskClick = (task: TaskCardVO) => {
  approvalStore.selectTask(task)
}

// 监听哨兵元素挂载，绑定 observer
watch(sentinelRef, (el) => {
  if (el && observer) {
    observer.observe(el)
  }
})

// 监听分类和流程 Key 变化，重新加载
watch(
  () => [approvalStore.currentCategory, approvalStore.currentProcessKey, approvalStore.filterParams],
  () => {
    loadTasks()
  },
  { immediate: true }
)

// 监听刷新触发器
watch(
  () => approvalStore.refreshTrigger,
  () => {
    // 刷新时强制加载，不检查 processKey
    if (approvalStore.currentProcessKey !== undefined) {
      loadTasks()
    }
  }
)

// 初始化
onMounted(() => {
  initObserver()
})

onBeforeUnmount(() => {
  destroyObserver()
})
</script>

<style scoped>
.task-card-list {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.loading-container,
.empty-container {
  padding: 40px 20px;
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.card-list::-webkit-scrollbar {
  width: 6px;
}

.card-list::-webkit-scrollbar-track {
  background: transparent;
}

.card-list::-webkit-scrollbar-thumb {
  background: var(--el-border-color);
  border-radius: 3px;
}

.card-list::-webkit-scrollbar-thumb:hover {
  background: var(--el-border-color-darker);
}

.list-footer {
  padding: 16px;
  text-align: center;
}

.footer-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.load-error {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--el-color-danger);
  font-size: 13px;
  cursor: pointer;
  padding: 8px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.load-error:hover {
  background-color: var(--el-fill-color-light);
}

.no-more {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

/* 哨兵元素，不可见但占位触发 IntersectionObserver */
.sentinel {
  height: 1px;
}
</style>
