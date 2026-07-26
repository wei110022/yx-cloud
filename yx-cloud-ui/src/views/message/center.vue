<template>
  <div class="app-container message-center">
    <!-- 顶部操作栏 -->
    <div class="message-center-header">
      <div class="header-left">
        <h3 class="page-title">消息中心</h3>
      </div>
      <div class="header-right">
        <el-button type="primary" plain icon="Check" @click="handleMarkAllRead">全部标记已读</el-button>
        <el-button type="danger" plain icon="Delete" :disabled="selectedIds.length === 0" @click="handleBatchDelete">批量删除</el-button>
      </div>
    </div>

    <!-- 消息类型标签页 -->
    <el-tabs v-model="activeTab" @tab-change="handleTabChange" class="message-tabs">
      <el-tab-pane
        v-for="tab in tabList"
        :key="tab.value"
        :label="tab.label"
        :name="tab.value"
      />
    </el-tabs>

    <!-- 消息列表 -->
    <el-table
      v-loading="loading"
      :data="messageList"
      @selection-change="handleSelectionChange"
      row-class-name="message-row"
      :row-style="getRowStyle"
      style="width: 100%"
    >
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="类型" width="100" align="center">
        <template #default="{ row }">
          <el-tag
            :type="getTagType(row.msgType)"
            :color="getCustomColor(row.msgType)"
            :style="getCustomStyle(row.msgType)"
            size="small"
            effect="plain"
          >
            {{ getMsgTypeLabel(row.msgType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="标题" min-width="200" :show-overflow-tooltip="true">
        <template #default="{ row }">
          <div class="message-title-cell" @click="handleClickMessage(row)">
            <span v-if="row.isRead === 0" class="unread-dot"></span>
            <span class="message-title" :class="{ 'is-unread': row.isRead === 0 }">{{ row.title }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="内容摘要" min-width="260" :show-overflow-tooltip="true">
        <template #default="{ row }">
          <span class="message-content">{{ truncateContent(row.content) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="发送人" width="120" align="center" prop="senderName">
        <template #default="{ row }">
          <span>{{ row.senderName || '系统' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="时间" width="180" align="center">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.isRead === 1 ? 'info' : 'danger'" size="small" effect="light">
            {{ row.isRead === 1 ? '已读' : '未读' }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>

    <!-- 空状态 -->
    <el-empty v-if="!loading && messageList.length === 0" description="暂无消息" />

    <!-- 消息详情对话框 -->
    <el-dialog
      v-model="detailVisible"
      :title="detailMessage?.title || '消息详情'"
      width="600px"
      destroy-on-close
    >
      <div class="message-detail" v-if="detailMessage">
        <div class="detail-meta">
          <el-tag
            :type="getTagType(detailMessage.msgType)"
            :color="getCustomColor(detailMessage.msgType)"
            :style="getCustomStyle(detailMessage.msgType)"
            size="small"
            effect="plain"
          >
            {{ getMsgTypeLabel(detailMessage.msgType) }}
          </el-tag>
          <span class="detail-time">{{ parseTime(detailMessage.createTime) }}</span>
          <span class="detail-sender" v-if="detailMessage.senderName">发送人：{{ detailMessage.senderName }}</span>
        </div>
        <el-divider />
        <div class="detail-content" v-html="detailMessage.content"></div>
      </div>
    </el-dialog>

    <!-- 分页 -->
    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listMessage, deleteMessage } from '@/api/system/message'
import useMessageStore from '@/store/modules/message'
import type { MessageVO } from '@/store/modules/message'
import { parseTime } from '@/utils/yx'

const { proxy } = getCurrentInstance()
const router = useRouter()
const messageStore = useMessageStore()

/** 标签页配置 */
const tabList = [
  { label: '全部', value: '' },
  { label: '待办到达', value: 'todo_arrived' },
  { label: '被退回', value: 'rejected' },
  { label: '审批通过', value: 'approved' },
  { label: '被抄送', value: 'cc_received' },
  { label: '被催办', value: 'urged' },
  { label: '流程结束', value: 'process_ended' },
  { label: '系统公告', value: 'system_notice' }
]

const activeTab = ref<string>('')
const loading = ref<boolean>(false)
const messageList = ref<MessageVO[]>([])
const total = ref<number>(0)
const selectedIds = ref<string[]>([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  msgType: undefined as string | undefined,
  isRead: undefined as number | undefined
})

/** 详情对话框状态 */
const detailVisible = ref<boolean>(false)
const detailMessage = ref<MessageVO | null>(null)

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

/** 截断内容摘要（去除 HTML 标签） */
function truncateContent(content: string): string {
  if (!content) return ''
  // 去除 HTML 标签，只展示纯文本
  const plainText = content.replace(/<[^>]+>/g, '').replace(/&nbsp;/g, ' ').trim()
  return plainText.length > 60 ? plainText.substring(0, 60) + '...' : plainText
}

/** 未读行样式 */
function getRowStyle({ row }: { row: MessageVO }): Record<string, string> {
  if (row.isRead === 0) {
    return { background: 'var(--el-color-primary-light-9, #ecf5ff)' }
  }
  return {}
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
      return ''
  }
}

/** 查询消息列表 */
function getList() {
  loading.value = true
  listMessage(queryParams).then((response: any) => {
    messageList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 标签页切换 */
function handleTabChange(tab: string) {
  queryParams.msgType = tab || undefined
  queryParams.pageNum = 1
  getList()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: MessageVO[]) {
  selectedIds.value = selection.map(item => item.id)
}

/** 点击消息：标记已读 + 跳转或查看详情 */
async function handleClickMessage(row: MessageVO) {
  if (row.isRead === 0) {
    await messageStore.markRead(row.id)
    row.isRead = 1
  }
  // 系统公告：弹出详情对话框
  if (row.msgType === 'system_notice') {
    detailVisible.value = true
    detailMessage.value = row
    return
  }
  const route = getMessageRoute(row)
  if (route) {
    router.push(route)
  }
}

/** 全部标记已读 */
async function handleMarkAllRead() {
  try {
    await messageStore.markAllRead()
    proxy.$modal.msgSuccess('已全部标记为已读')
    getList()
  } catch (e) {
    // 错误已在 store 中处理
  }
}

/** 批量删除 */
function handleBatchDelete() {
  if (selectedIds.value.length === 0) return
  proxy.$modal.confirm('是否确认删除选中的 ' + selectedIds.value.length + ' 条消息？').then(() => {
    const ids = selectedIds.value.join(',')
    return deleteMessage(ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('删除成功')
    selectedIds.value = []
  }).catch(() => {})
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.message-center {
  padding: 20px;
}

.message-center-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.page-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}

.header-right {
  display: flex;
  gap: 12px;
}

.message-tabs {
  margin-bottom: 16px;
}

.message-tabs :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.message-title-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}

.message-title-cell:hover .message-title {
  color: var(--el-color-primary, #409eff);
}

.unread-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--el-color-danger, #f56c6c);
  flex-shrink: 0;
}

.message-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--el-text-color-regular, #606266);
  transition: color 0.2s;
}

.message-title.is-unread {
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}

.message-content {
  color: var(--el-text-color-secondary, #909399);
  font-size: 13px;
}

.message-detail {
  padding: 0 4px;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
  color: var(--el-text-color-secondary, #909399);
}

.detail-time {
  color: var(--el-text-color-placeholder, #a8abb2);
}

.detail-sender {
  color: var(--el-text-color-regular, #606266);
}

.detail-content {
  line-height: 1.8;
  font-size: 14px;
  color: var(--el-text-color-primary, #303133);
  word-break: break-word;
}

.detail-content :deep(p) {
  margin: 8px 0;
}

.detail-content :deep(img) {
  max-width: 100%;
  border-radius: 4px;
}
</style>
