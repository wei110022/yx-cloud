<template>
  <el-popover
    placement="bottom"
    :width="380"
    trigger="click"
    popper-class="message-bell-popover"
    @show="onPopoverShow"
  >
    <template #reference>
      <div class="message-bell-wrapper">
        <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
          <svg-icon icon-class="bell" class="bell-icon" />
        </el-badge>
      </div>
    </template>

    <!-- 下拉面板 -->
    <div class="message-panel">
      <div class="message-panel-header">
        <span class="panel-title">消息通知</span>
        <span v-if="unreadCount > 0" class="unread-tip">{{ unreadCount }} 条未读</span>
      </div>

      <div class="message-panel-body">
        <div v-if="recentMessages.length === 0" class="message-empty">
          暂无消息
        </div>
        <div
          v-for="item in recentMessages"
          :key="item.id"
          class="message-item"
          :class="{ 'is-unread': item.isRead === 0 }"
          @click="handleClickMessage(item)"
        >
          <div class="message-item-header">
            <el-tag
              :type="getTagType(item.msgType)"
              :color="getCustomColor(item.msgType)"
              :style="getCustomStyle(item.msgType)"
              size="small"
              effect="plain"
            >
              {{ getMsgTypeLabel(item.msgType) }}
            </el-tag>
            <span class="message-time">{{ formatMsgTime(item.createTime) }}</span>
          </div>
          <div class="message-item-title">
            <span v-if="item.isRead === 0" class="unread-dot"></span>
            <span class="title-text">{{ item.title }}</span>
          </div>
        </div>
      </div>

      <div class="message-panel-footer">
        <el-button type="primary" link size="small" @click="handleMarkAllRead">全部已读</el-button>
        <el-button type="primary" link size="small" @click="handleViewAll">查看全部</el-button>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import useMessageStore from '@/store/modules/message'
import type { MessageVO } from '@/store/modules/message'
import { parseTime } from '@/utils/yx'

const router = useRouter()
const messageStore = useMessageStore()

const unreadCount = computed(() => messageStore.unreadCount)
const recentMessages = computed(() => messageStore.recentMessages)

/** 消息类型 → 中文标签 */
function getMsgTypeLabel(msgType: string): string {
  const map: Record<string, string> = {
    todo_arrived: '待办',
    rejected: '退回',
    approved: '通过',
    cc_received: '抄送',
    urged: '催办',
    process_ended: '结束',
    system_notice: '公告'
  }
  return map[msgType] || msgType
}

/** 消息类型 → Element Plus Tag type（标准类型） */
function getTagType(msgType: string): string {
  const map: Record<string, string> = {
    todo_arrived: 'primary',
    rejected: 'danger',
    approved: 'success',
    urged: 'warning',
    process_ended: 'info'
  }
  return map[msgType] || ''
}

/** 消息类型 → 自定义颜色（仅用于 cc_received 和 system_notice） */
function getCustomColor(msgType: string): string | undefined {
  if (msgType === 'cc_received') return '#F3E8FF'
  if (msgType === 'system_notice') return '#FFFBE6'
  return undefined
}

/** 消息类型 → 自定义样式（仅用于 cc_received 和 system_notice） */
function getCustomStyle(msgType: string): Record<string, string> {
  if (msgType === 'cc_received') {
    return { color: '#722ED1', borderColor: '#D3ADF7' }
  }
  if (msgType === 'system_notice') {
    return { color: '#FAAD14', borderColor: '#FFE58F' }
  }
  return {}
}

/** 格式化消息时间 */
function formatMsgTime(time: string): string {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = (now.getTime() - date.getTime()) / 1000

  if (diff < 60) return '刚刚'
  if (diff < 3600) return Math.floor(diff / 60) + '分钟前'
  if (diff < 86400) return Math.floor(diff / 3600) + '小时前'
  if (diff < 172800) return '昨天'
  return parseTime(date, '{m}-{d} {h}:{i}') || ''
}

/** 消息类型 → 跳转路由 */
function getMessageRoute(item: MessageVO): string {
  switch (item.msgType) {
    case 'todo_arrived':
      return `/approval/center?category=todo`
    case 'rejected':
    case 'approved':
    case 'process_ended':
      return '/approval/center?category=myStarted'
    case 'cc_received':
      return '/approval/center?category=cc'
    case 'urged':
      return '/approval/center?category=todo'
    case 'system_notice':
    default:
      return '/message/center'
  }
}

/** 点击消息：标记已读 + 跳转 */
async function handleClickMessage(item: MessageVO) {
  if (item.isRead === 0) {
    await messageStore.markRead(item.id)
  }
  const route = getMessageRoute(item)
  router.push(route)
}

/** 全部已读 */
async function handleMarkAllRead() {
  try {
    await messageStore.markAllRead()
  } catch (e) {
    console.error('[MessageBell] 全部已读失败', e)
  }
}

/** 查看全部 → 跳转消息中心 */
function handleViewAll() {
  router.push('/message/center')
}

/** Popover 展开时的回调：拉取最近消息 */
function onPopoverShow() {
  messageStore.fetchRecentMessages()
}
</script>

<style scoped>
.message-bell-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 36px;
  padding: 0 10px;
  cursor: pointer;
  border-radius: 6px;
  transition: background 0.3s;
  color: #5a5e66;
}

.message-bell-wrapper .bell-icon {
  font-size: 18px;
}

.message-bell-wrapper :deep(.el-badge) {
  display: flex;
  align-items: center;
  justify-content: center;
}

.message-bell-wrapper :deep(.el-badge__content) {
  font-size: 10px;
}

.message-bell-wrapper:hover {
  background: #F0F1F5;
}

html.dark .message-bell-wrapper:hover {
  background: #2A2A2A;
}

.message-panel {
  display: flex;
  flex-direction: column;
}

.message-panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter, #f0f0f0);
}

.panel-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}

.unread-tip {
  font-size: 12px;
  color: var(--el-color-danger, #f56c6c);
}

.message-panel-body {
  max-height: 400px;
  overflow-y: auto;
  padding: 4px 0;
}

.message-empty {
  text-align: center;
  padding: 40px 0;
  color: var(--el-text-color-placeholder, #a8abb2);
  font-size: 14px;
}

.message-item {
  padding: 10px 8px;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.2s;
}

.message-item:hover {
  background: var(--el-fill-color-light, #f5f7fa);
}

.message-item.is-unread .title-text {
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}

.message-item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.message-time {
  font-size: 12px;
  color: var(--el-text-color-placeholder, #a8abb2);
}

.message-item-title {
  display: flex;
  align-items: center;
  gap: 6px;
}

.unread-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--el-color-danger, #f56c6c);
  flex-shrink: 0;
}

.title-text {
  font-size: 13px;
  color: var(--el-text-color-regular, #606266);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-panel-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color-lighter, #f0f0f0);
}
</style>
