<template>
  <div 
    class="task-card"
    :class="{ 'is-selected': selected }"
    @click="$emit('click')"
  >
    <div class="card-header">
      <h4 class="process-name">{{ task.processName || task.processDefinitionName || '-' }}</h4>
      <el-tag v-if="!isDraft" :type="getStatusType(task.status)" size="small">
        {{ getStatusText(task.status) }}
      </el-tag>
      <el-tag v-else type="info" size="small">草稿</el-tag>
    </div>
    
    <div class="card-body">
      <div class="info-row" v-if="!isDraft && (task.taskName || task.currentTaskName)">
        <span class="label">当前节点：</span>
        <span class="value">{{ task.taskName || task.currentTaskName }}</span>
      </div>
      
      <div class="info-row">
        <span class="label">{{ isDraft ? '提交人：' : '发起人：' }}</span>
        <span class="value">{{ task.initiatorName || task.initiator || task.startUserName || '-' }}</span>
      </div>
      
      <div class="info-row">
        <span class="label">{{ isDraft ? '保存时间：' : '发起时间：' }}</span>
        <span class="value">{{ formatTime(task.startTime) }}</span>
      </div>
      
      <div class="info-row" v-if="task.description">
        <span class="label">描述：</span>
        <span class="value ellipsis">{{ task.description }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { TaskCardVO, TaskStatus } from '../types/approval'
import { getStatusType, getStatusText } from '../utils/statusHelper'

const props = defineProps<{
  task: TaskCardVO
  selected: boolean
  isDraft?: boolean
}>()

defineEmits<{
  (e: 'click'): void
}>()

// 格式化时间
const formatTime = (time: any) => {
  if (!time) return '-'
  if (typeof time === 'string') return time
  if (typeof time === 'number') {
    return new Date(time).toLocaleString('zh-CN')
  }
  if (time instanceof Date) {
    return time.toLocaleString('zh-CN')
  }
  return String(time)
}
</script>

<style scoped>
/* 统一卡片样式：圆角 8px，hover 使用 border-color 变化 */
.task-card {
  padding: 16px;
  margin-bottom: 12px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
}

.task-card:hover {
  border-color: var(--el-color-primary);
  box-shadow: var(--el-box-shadow);
}

.task-card.is-selected {
  border-color: var(--el-color-primary);
  background: var(--el-fill-color-light);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.process-name {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-row {
  display: flex;
  font-size: 13px;
  line-height: 1.5;
}

.label {
  color: var(--el-text-color-secondary);
  min-width: 70px;
  flex-shrink: 0;
}

.value {
  color: var(--el-text-color-regular);
  flex: 1;
}

.value.ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
