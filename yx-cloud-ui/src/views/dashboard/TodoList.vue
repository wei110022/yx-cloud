<template>
  <el-card class="todo-list-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">待办任务</span>
        <el-link type="primary" :underline="false" @click="goToAll">
          查看全部
        </el-link>
      </div>
    </template>

    <!-- 加载状态 -->
    <div v-if="loading" class="todo-skeleton">
      <el-skeleton v-for="i in 3" :key="i" :rows="1" animated style="margin-bottom: 16px" />
    </div>

    <!-- 空状态 -->
    <el-empty v-else-if="!list || list.length === 0" description="暂无待办任务" :image-size="80" />

    <!-- 待办列表 -->
    <div v-else class="todo-items">
      <div
        v-for="item in list"
        :key="item.taskId || item.processInstanceId"
        class="todo-item"
        @click="goToDetail(item)"
      >
        <div class="todo-item__main">
          <span class="todo-item__name">{{ item.processName || item.processDefinitionName || '--' }}</span>
          <span class="todo-item__time">{{ formatTime(item.startTime) }}</span>
        </div>
        <div class="todo-item__sub">
          <span class="todo-item__initiator">{{ item.initiatorName || item.startUserName || '--' }}</span>
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
const router = useRouter()

defineProps<{
  list: any[]
  loading: boolean
}>()

/** 格式化时间，只显示日期部分 */
const formatTime = (time: string): string => {
  if (!time) return '--'
  // 如果包含时间部分，只取日期
  return time.length > 10 ? time.substring(0, 10) : time
}

/** 跳转到审批中心待办页面 */
const goToAll = () => {
  router.push('/approval?category=todo')
}

/** 跳转到审批详情 */
const goToDetail = (item: any) => {
  if (item.taskId) {
    router.push('/approval/detail?taskId=' + item.taskId + '&category=todo')
  }
}
</script>

<style scoped>
.todo-list-card {
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
}

.todo-list-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.todo-list-card :deep(.el-card__body) {
  padding: 12px 20px;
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

.todo-skeleton {
  padding: 8px 0;
}

.todo-items {
  display: flex;
  flex-direction: column;
}

.todo-item {
  padding: 12px 0;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  cursor: pointer;
  transition: background-color 0.2s;
  margin: 0 -20px;
  padding-left: 20px;
  padding-right: 20px;
}

.todo-item:last-child {
  border-bottom: none;
}

.todo-item:hover {
  background-color: var(--el-fill-color-light);
}

.todo-item__main {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.todo-item__name {
  font-size: 14px;
  color: var(--el-text-color-primary);
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  margin-right: 12px;
}

.todo-item__time {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  flex-shrink: 0;
}

.todo-item__sub {
  display: flex;
  align-items: center;
}

.todo-item__initiator {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
