<template>
  <div class="stats-card-container">
    <!-- 加载状态 -->
    <el-row v-if="loading" :gutter="16">
      <el-col v-for="i in 4" :key="i" :xs="12" :sm="12" :md="6">
        <div class="stat-card">
          <el-skeleton :rows="1" animated />
        </div>
      </el-col>
    </el-row>

    <!-- 正常状态 -->
    <el-row v-else :gutter="16">
      <el-col
        v-for="item in displayCards"
        :key="item.type"
        :xs="12"
        :sm="12"
        :md="6"
      >
        <div
          class="stat-card"
          :class="'stat-card--' + item.type"
          @click="handleClick(item.type)"
        >
          <div class="stat-card__icon" :style="{ background: item.bgColor }">
            <el-icon :size="24" :color="item.color">
              <component :is="item.icon" />
            </el-icon>
          </div>
          <div class="stat-card__content">
            <div class="stat-card__value">{{ getCount(item.type) }}</div>
            <div class="stat-card__label">{{ item.label }}</div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { EditPen, CircleCheck, Promotion, Message } from '@element-plus/icons-vue'

const router = useRouter()

const props = defineProps<{
  stats: any[]
  loading: boolean
}>()

// 卡片配置（排除 myDraft）
const displayCards = [
  {
    type: 'todo',
    label: '待办',
    icon: EditPen,
    color: '#409EFF',
    bgColor: 'rgba(64, 158, 255, 0.1)'
  },
  {
    type: 'done',
    label: '已办',
    icon: CircleCheck,
    color: '#67C23A',
    bgColor: 'rgba(103, 194, 58, 0.1)'
  },
  {
    type: 'myStarted',
    label: '我发起',
    icon: Promotion,
    color: '#E6A23C',
    bgColor: 'rgba(230, 162, 60, 0.1)'
  },
  {
    type: 'cc',
    label: '抄送',
    icon: Message,
    color: '#909399',
    bgColor: 'rgba(144, 147, 153, 0.1)'
  }
]

/** 获取指定分类的统计数量 */
const getCount = (type: string): string | number => {
  if (!props.stats || props.stats.length === 0) return '--'
  const stat = props.stats.find((s: any) => s.type === type)
  return stat ? stat.totalCount : '--'
}

/** 点击卡片跳转到审批中心对应分类 */
const handleClick = (type: string) => {
  router.push('/approval?category=' + type)
}
</script>

<style scoped>
.stats-card-container {
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 20px;
  background: var(--el-bg-color);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  cursor: pointer;
  transition: all 0.3s ease;
}

.stat-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  transform: translateY(-2px);
}

.stat-card__icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-card__content {
  margin-left: 16px;
  min-width: 0;
}

.stat-card__value {
  font-size: 24px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  line-height: 1.2;
}

.stat-card__label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
}

/* 暗黑模式 */
html.dark .stat-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}
</style>
