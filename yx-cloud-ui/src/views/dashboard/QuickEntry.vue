<template>
  <el-card class="quick-entry-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">快捷入口</span>
      </div>
    </template>

    <el-row :gutter="16">
      <el-col
        v-for="entry in entries"
        :key="entry.path"
        :xs="12"
        :sm="6"
      >
        <div class="entry-item" @click="handleClick(entry.path)">
          <div class="entry-icon" :style="{ background: entry.bgColor }">
            <el-icon :size="24" :color="entry.color">
              <component :is="entry.icon" />
            </el-icon>
          </div>
          <span class="entry-label">{{ entry.name }}</span>
        </div>
      </el-col>
    </el-row>
  </el-card>
</template>

<script setup lang="ts">
import { EditPen, Document, Share, Stamp } from '@element-plus/icons-vue'

const router = useRouter()

const entries = [
  {
    name: '发起申请',
    icon: EditPen,
    path: '/approval/launch',
    color: '#409EFF',
    bgColor: 'rgba(64, 158, 255, 0.1)'
  },
  {
    name: '表单管理',
    icon: Document,
    path: '/form/index',
    color: '#67C23A',
    bgColor: 'rgba(103, 194, 58, 0.1)'
  },
  {
    name: '流程管理',
    icon: Share,
    path: '/flowable/model',
    color: '#E6A23C',
    bgColor: 'rgba(230, 162, 60, 0.1)'
  },
  {
    name: '审批中心',
    icon: Stamp,
    path: '/approval',
    color: '#F56C6C',
    bgColor: 'rgba(245, 108, 108, 0.1)'
  }
]

/** 点击入口跳转 */
const handleClick = (path: string) => {
  router.push(path)
}
</script>

<style scoped>
.quick-entry-card {
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
}

.quick-entry-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.quick-entry-card :deep(.el-card__body) {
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

.entry-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.entry-item:hover {
  background-color: var(--el-fill-color-light);
}

.entry-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 8px;
}

.entry-label {
  font-size: 13px;
  color: var(--el-text-color-primary);
  text-align: center;
}

/* 暗黑模式 */
html.dark .entry-item:hover {
  background-color: var(--el-fill-color);
}
</style>
