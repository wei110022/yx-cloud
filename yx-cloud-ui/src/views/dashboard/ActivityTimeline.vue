<template>
  <el-card class="activity-timeline-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">审批动态</span>
      </div>
    </template>

    <!-- 加载状态 -->
    <div v-if="loading" class="activity-skeleton">
      <el-skeleton v-for="i in 3" :key="i" :rows="1" animated style="margin-bottom: 16px" />
    </div>

    <!-- 空状态 -->
    <el-empty v-else-if="!list || list.length === 0" description="暂无审批动态" :image-size="80" />

    <!-- 审批动态时间线 -->
    <el-timeline v-else>
      <el-timeline-item
        v-for="(item, index) in list"
        :key="index"
        :color="getActionColor(item.actionType)"
      >
        <div class="activity-item">
          <div class="activity-item__content">
            <span class="activity-item__operator">{{ item.operatorName || '--' }}</span>
            <span class="activity-item__action" :style="{ color: getActionColor(item.actionType) }">
              {{ getActionLabel(item.actionType) }}
            </span>
            <span class="activity-item__process">{{ item.processName || '--' }}</span>
          </div>
          <div class="activity-item__time">{{ formatTime(item.operateTime) }}</div>
        </div>
      </el-timeline-item>
    </el-timeline>
  </el-card>
</template>

<script setup lang="ts">
defineProps<{
  list: any[]
  loading: boolean
}>()

/** actionType 到颜色的映射 */
const actionColorMap: Record<string, string> = {
  approve: '#67C23A',
  reject: '#F56C6C',
  start: '#409EFF',
  withdraw: '#E6A23C'
}

/** actionType 到中文标签的映射 */
const actionLabelMap: Record<string, string> = {
  approve: '通过',
  reject: '驳回',
  start: '发起',
  withdraw: '撤回'
}

/** 获取操作类型对应的颜色 */
const getActionColor = (actionType: string): string => {
  return actionColorMap[actionType] || '#909399'
}

/** 获取操作类型对应的中文标签 */
const getActionLabel = (actionType: string): string => {
  return actionLabelMap[actionType] || actionType || '--'
}

/** 格式化时间 */
const formatTime = (time: string): string => {
  if (!time) return '--'
  // 如果包含秒，截取到分钟
  return time.length > 16 ? time.substring(0, 16) : time
}
</script>

<style scoped>
.activity-timeline-card {
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
}

.activity-timeline-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.activity-timeline-card :deep(.el-card__body) {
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

.activity-skeleton {
  padding: 8px 0;
}

.activity-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.activity-item__content {
  font-size: 14px;
  color: var(--el-text-color-primary);
  line-height: 1.5;
}

.activity-item__operator {
  font-weight: 500;
  margin-right: 4px;
}

.activity-item__action {
  font-weight: 500;
  margin-right: 4px;
}

.activity-item__process {
  color: var(--el-text-color-regular);
}

.activity-item__time {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}
</style>
