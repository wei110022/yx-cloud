<template>
  <el-card class="notice-panel-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">系统公告</span>
        <el-link type="primary" :underline="false" @click="goToAll">
          查看全部
        </el-link>
      </div>
    </template>

    <!-- 加载状态 -->
    <div v-if="loading" class="notice-skeleton">
      <el-skeleton v-for="i in 3" :key="i" :rows="1" animated style="margin-bottom: 16px" />
    </div>

    <!-- 空状态 -->
    <el-empty v-else-if="!list || list.length === 0" description="暂无公告" :image-size="80" />

    <!-- 公告列表 -->
    <div v-else class="notice-items">
      <div
        v-for="item in list"
        :key="item.noticeId"
        class="notice-item"
      >
        <div class="notice-item__main">
          <span class="notice-item__title" @click="showDetail(item)">{{ item.noticeTitle || '--' }}</span>
          <el-tag
            :type="item.noticeType === '1' ? '' : 'warning'"
            size="small"
            class="notice-item__tag"
          >
            {{ item.noticeType === '1' ? '通知' : '公告' }}
          </el-tag>
        </div>
        <div class="notice-item__time">{{ formatTime(item.createTime) }}</div>
      </div>
    </div>

    <!-- 公告详情对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="currentNotice?.noticeTitle || '公告详情'"
      width="600px"
      destroy-on-close
    >
      <div class="notice-detail" v-html="currentNotice?.noticeContent"></div>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
const router = useRouter()

defineProps<{
  list: any[]
  loading: boolean
}>()

const dialogVisible = ref(false)
const currentNotice = ref<any>(null)

/** 格式化时间，只显示日期部分 */
const formatTime = (time: string): string => {
  if (!time) return '--'
  return time.length > 10 ? time.substring(0, 10) : time
}

/** 跳转到公告管理页面 */
const goToAll = () => {
  router.push('/system/notice')
}

/** 显示公告详情 */
const showDetail = (item: any) => {
  currentNotice.value = item
  dialogVisible.value = true
}
</script>

<style scoped>
.notice-panel-card {
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
}

.notice-panel-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.notice-panel-card :deep(.el-card__body) {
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

.notice-skeleton {
  padding: 8px 0;
}

.notice-items {
  display: flex;
  flex-direction: column;
}

.notice-item {
  padding: 12px 0;
  border-bottom: 1px solid var(--el-border-color-extra-light);
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-item__main {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.notice-item__title {
  font-size: 14px;
  color: var(--el-text-color-primary);
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.notice-item__title:hover {
  color: var(--el-color-primary);
}

.notice-item__tag {
  flex-shrink: 0;
}

.notice-item__time {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.notice-detail {
  padding: 8px 0;
  line-height: 1.8;
  font-size: 14px;
  color: var(--el-text-color-regular);
}

.notice-detail :deep(img) {
  max-width: 100%;
  height: auto;
}
</style>
