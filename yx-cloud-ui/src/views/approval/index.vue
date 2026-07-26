<template>
  <div class="approval-center">
    <!-- 左侧导航区 -->
    <div class="approval-navigator">
      <ApprovalNavigator />
    </div>
    
    <!-- 中间列表区 -->
    <div class="approval-list">
      <div class="list-header">
        <h3 class="list-title">{{ currentCategoryName }}</h3>
        <FilterPanel />
      </div>
      <TaskCardList />
    </div>
    
    <!-- 右侧详情区 -->
    <div class="approval-detail" v-show="detailPanelVisible">
      <TaskDetailPanel />
    </div>
  </div>
</template>

<script setup lang="ts">
import { useApprovalStore } from './store/approval'
import { CategoryType } from './types/approval'
import ApprovalNavigator from './components/ApprovalNavigator.vue'
import TaskCardList from './components/TaskCardList.vue'
import TaskDetailPanel from './components/TaskDetailPanel.vue'
import FilterPanel from './components/FilterPanel.vue'
import useSettingsStore from '@/store/modules/settings'

const route = useRoute()
const approvalStore = useApprovalStore()
const settingsStore = useSettingsStore()

// 当前分类名称
const currentCategoryName = computed(() => {
  const names: Record<CategoryType, string> = {
    [CategoryType.TODO]: '待办任务',
    [CategoryType.DONE]: '已办任务',
    [CategoryType.CC]: '抄送我的',
    [CategoryType.MY_STARTED]: '我发起的',
    [CategoryType.MY_DRAFT]: '我的草稿'
  }
  return names[approvalStore.currentCategory]
})

// 详情面板可见性
const detailPanelVisible = computed(() => approvalStore.detailPanelVisible)

// 从 URL query 参数初始化分类（首页跳转带 ?category=todo 等）
const applyRouteCategory = () => {
  const category = route.query.category as string
  if (category && Object.values(CategoryType).includes(category as CategoryType)) {
    approvalStore.setCategory(category as CategoryType)
  }
}

onMounted(() => {
  settingsStore.initTheme()
  applyRouteCategory()
})

// keep-alive 激活时也处理路由参数
onActivated(() => {
  applyRouteCategory()
})
</script>

<style scoped>
.approval-center {
  display: flex;
  height: calc(100vh - 120px);
  background: var(--el-fill-color-lighter);
  gap: 16px;
  padding: 16px;
}

/* 左侧导航区 */
.approval-navigator {
  width: 220px;
  flex-shrink: 0;
  background: var(--el-bg-color);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  overflow: hidden;
}

/* 中间列表区 */
.approval-list {
  width: 360px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--el-bg-color);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  overflow: hidden;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.list-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

/* 右侧详情区 */
.approval-detail {
  flex: 1;
  min-width: 0;
  background: var(--el-bg-color);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  overflow: hidden;
}

/* 响应式布局 */
@media (max-width: 1199px) {
  .approval-detail {
    display: none;
  }
}

@media (max-width: 767px) {
  .approval-navigator {
    display: none;
  }
  
  .approval-center {
    padding: 8px;
    gap: 8px;
  }
}
</style>
