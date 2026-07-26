<template>
  <div class="approval-navigator">
    <div class="navigator-header">
      <h3>审批中心</h3>
    </div>

    <el-menu
      :default-active="activeIndex"
      :default-openeds="defaultOpeneds"
      class="navigator-menu"
      @select="handleSelect"
      @open="handleSubMenuOpen"
    >
      <el-sub-menu
        v-for="cat in categories"
        :key="cat.key"
        :index="cat.key"
      >
        <template #title>
          <span class="category-name">{{ cat.name }}</span>
          <span v-if="cat.count > 0" class="category-count">({{ cat.count }})</span>
        </template>

        <!-- 加载中状态 -->
        <el-menu-item
          v-if="cat.loading"
          :index="cat.key + ':__loading__'"
          disabled
        >
          <el-icon class="is-loading"><Loading /></el-icon>
          <span class="group-name">加载中...</span>
        </el-menu-item>

        <!-- 二级分类：流程名称 + 数量 -->
        <el-menu-item
          v-for="group in cat.groups"
          :key="group.processDefinitionKey"
          :index="cat.key + ':' + group.processDefinitionKey"
        >
          <span class="group-name">{{ group.processName }}</span>
          <span class="group-count">({{ group.count }})</span>
        </el-menu-item>

        <!-- 空状态 -->
        <el-menu-item
          v-if="!cat.loading && cat.groups.length === 0 && cat.loaded"
          :index="cat.key + ':__empty__'"
          disabled
        >
          <span class="group-name group-empty">暂无数据</span>
        </el-menu-item>
      </el-sub-menu>
    </el-menu>
  </div>
</template>

<script setup lang="ts">
import { Loading } from '@element-plus/icons-vue'
import { useApprovalStore } from '../store/approval'
import { CategoryType } from '../types/approval'
import type { ProcessGroupVO } from '../types/approval'
import { getCategoryStats, getGroupStats } from '@/api/approval/stats'
import useUserStore from '@/store/modules/user'

const approvalStore = useApprovalStore()
const userStore = useUserStore()

interface CategoryItem {
  key: CategoryType
  name: string
  count: number
  groups: ProcessGroupVO[]
  loading: boolean
  loaded: boolean
}

const categories = ref<CategoryItem[]>([
  { key: CategoryType.TODO, name: '待办任务', count: 0, groups: [], loading: false, loaded: false },
  { key: CategoryType.DONE, name: '已办任务', count: 0, groups: [], loading: false, loaded: false },
  { key: CategoryType.CC, name: '抄送我的', count: 0, groups: [], loading: false, loaded: false },
  { key: CategoryType.MY_STARTED, name: '我发起的', count: 0, groups: [], loading: false, loaded: false },
  { key: CategoryType.MY_DRAFT, name: '我的草稿', count: 0, groups: [], loading: false, loaded: false }
])

const defaultOpeneds = ref<string[]>([CategoryType.TODO])

const activeIndex = computed(() => {
  const cat = approvalStore.currentCategory
  const processKey = approvalStore.currentProcessKey
  if (processKey) return cat + ':' + processKey
  // 没有选中具体分组时，尝试选中第一个分组
  const category = categories.value.find(c => c.key === cat)
  if (category && category.groups.length > 0) {
    return cat + ':' + category.groups[0].processDefinitionKey
  }
  return ''
})

const loadCategoryStats = async () => {
  try {
    const userId = userStore.name
    const response = await getCategoryStats(userId)
    const stats = response.data || []
    stats.forEach((stat: any) => {
      const category = categories.value.find(c => c.key === stat.type)
      if (category) {
        category.count = stat.totalCount
        if (stat.groups && stat.groups.length > 0) {
          category.groups = stat.groups
          category.loaded = true
        } else {
          category.groups = []
        }
      }
    })
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const loadGroupStats = async (categoryKey: string) => {
  const category = categories.value.find(c => c.key === categoryKey)
  if (!category || category.loading || category.loaded) return

  category.loading = true
  try {
    const userId = userStore.name
    const response = await getGroupStats(categoryKey, userId)
    const groups = response.data || []
    category.groups = groups
    category.loaded = true
  } catch (error) {
    console.error(`加载 ${categoryKey} 分组数据失败:`, error)
    category.groups = []
  } finally {
    category.loading = false
  }
}

const handleSubMenuOpen = async (index: string) => {
  approvalStore.setCategory(index as CategoryType)
  await loadGroupStats(index)
  // 自动选中第一个分组
  const category = categories.value.find(c => c.key === index)
  if (category && category.groups.length > 0) {
    const firstGroup = category.groups[0]
    approvalStore.setProcessKey(firstGroup.processDefinitionKey)
  } else {
    // 没有分组时清空 processKey，但仍加载全部列表
    approvalStore.setProcessKey('')
  }
}

const handleSelect = (index: string) => {
  const parts = index.split(':')
  if (parts.length < 2) return
  const categoryKey = parts[0]
  const processKey = parts.slice(1).join(':')
  if (processKey === '__loading__' || processKey === '__empty__') return
  if (approvalStore.currentCategory !== categoryKey) {
    approvalStore.setCategory(categoryKey as CategoryType)
  }
  approvalStore.setProcessKey(processKey)
}

const refreshGroups = async () => {
  categories.value.forEach(cat => { cat.loaded = false; cat.groups = [] })
  await loadCategoryStats()
  await loadGroupStats(approvalStore.currentCategory)
}

defineExpose({ refreshGroups })

onMounted(async () => {
  await loadCategoryStats()
  await loadGroupStats(CategoryType.TODO)
  // 自动选中待办的第一个分组
  const todoCategory = categories.value.find(c => c.key === CategoryType.TODO)
  if (todoCategory && todoCategory.groups.length > 0) {
    approvalStore.setProcessKey(todoCategory.groups[0].processDefinitionKey)
  }
})

// 监听刷新触发器，重新加载统计数据
watch(
  () => approvalStore.refreshTrigger,
  async () => {
    // 重置状态以便重新加载
    categories.value.forEach(cat => { cat.loaded = false; cat.groups = [] })
    await loadCategoryStats()
    await loadGroupStats(approvalStore.currentCategory)
  }
)
</script>

<style scoped>
.approval-navigator {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.navigator-header {
  padding: 12px 16px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.navigator-header h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.navigator-menu {
  border-right: none;
  flex: 1;
  overflow-y: auto;
  --el-menu-hover-bg-color: var(--el-fill-color-light);
  --el-menu-bg-color: transparent;
  --el-menu-text-color: var(--el-text-color-regular);
  --el-menu-hover-text-color: var(--el-text-color-primary);
  --el-menu-active-color: var(--el-color-primary);
}

.navigator-menu :deep(.el-sub-menu__title) {
  height: 40px;
  line-height: 40px;
  font-size: 14px;
}

.navigator-menu :deep(.el-menu-item) {
  height: 36px;
  line-height: 36px;
  font-size: 13px;
}

.navigator-menu :deep(.el-menu-item.is-active) {
  background-color: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
}

.category-name {
  color: var(--el-text-color-primary);
}

.category-count {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  margin-left: 4px;
}

.group-name {
  font-size: 13px;
  color: var(--el-text-color-regular);
}

.group-name.group-empty {
  color: var(--el-text-color-secondary);
  font-style: italic;
}

.group-count {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  margin-left: 4px;
}

/* 暗黑模式 */
html.dark .navigator-menu :deep(.el-menu-item.is-active) {
  background-color: rgba(64, 158, 255, 0.15);
  color: var(--el-color-primary);
}
</style>
