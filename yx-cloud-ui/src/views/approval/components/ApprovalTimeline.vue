<template>
  <div class="approval-timeline">
    <!-- 流程节点模式 -->
    <template v-if="currentMode === 'nodes'">
      <el-timeline v-if="nodes && nodes.length > 0">
        <el-timeline-item
          v-for="(node, index) in nodes"
          :key="node.nodeId"
          :type="getNodeStatusType(node)"
          :icon="getNodeStatusIcon(node)"
          :hollow="node.status === 'pending'"
          placement="top"
          :class="{ 'is-active-pulse': node.status === 'active' }"
        >
          <!-- 时间戳：相对时间 + tooltip 完整时间 -->
          <template #timestamp>
            <el-tooltip v-if="node.endTime || node.startTime" :content="node.endTime || node.startTime" placement="top">
              <span>{{ formatRelativeTime(node.endTime || node.startTime || '') }}</span>
            </el-tooltip>
          </template>

          <div class="timeline-content">
            <div class="timeline-header">
              <span class="node-name">{{ getNodeDisplayName(node) }}</span>
              <!-- 审批结果标签 -->
              <template v-if="!props.hideStatus">
                <el-tag v-if="node.status === 'completed' && node.action" :type="getActionTagType(node.action)" size="small">
                  {{ getActionLabel(node.action) }}
                </el-tag>
                <el-tag v-else-if="node.status === 'completed'" type="success" size="small">已通过</el-tag>
                <el-tag v-else-if="node.status === 'withdrawn'" type="warning" size="small">已撤回</el-tag>
                <el-tag v-else-if="node.status === 'active'" type="warning" size="small">进行中</el-tag>
                <el-tag v-else type="info" size="small">待处理</el-tag>
              </template>
            </div>

            <!-- 会签处理人列表 -->
            <div v-if="node.assigneeList && node.assigneeList.length > 0" class="assignee-list">
              <div v-for="(assignee, idx) in node.assigneeList" :key="idx" class="assignee-item">
                <span class="assignee-name">{{ assignee.nickName }}</span>
                <el-tag :type="assignee.status === 'completed' ? 'success' : 'warning'" size="small">
                  {{ assignee.status === 'completed' ? '已完成' : '进行中' }}
                </el-tag>
                <span v-if="assignee.endTime" class="assignee-time">{{ assignee.endTime }}</span>
              </div>
            </div>

            <!-- 非会签：展示处理人 -->
            <div class="timeline-info" v-else-if="node.assigneeName || node.assignee">
              处理人：{{ node.assigneeName || node.assignee }}
            </div>

            <!-- 已完成节点展示审批完成时间 -->
            <div class="timeline-info" v-if="node.status === 'completed' && node.endTime">
              完成时间：{{ node.endTime }}
            </div>

            <!-- 耗时展示 -->
            <div class="timeline-info" v-if="node.status === 'completed' && node.duration">
              耗时：{{ node.duration }}
            </div>
            <div class="timeline-info elapsed" v-else-if="node.status === 'active' && node.startTime">
              已等待：{{ calcElapsed(node.startTime) }}
            </div>

            <!-- 审批意见直接展示（仅已完成节点，且未隐藏意见） -->
            <div v-if="!props.hideComments && node.status === 'completed' && node.comment" class="timeline-comment-inline">
              <template v-if="node.comment.length <= 100">
                <span class="comment-text">{{ node.comment }}</span>
              </template>
              <template v-else>
                <span class="comment-text">{{ expandedComments[index] ? node.comment : node.comment.slice(0, 100) + '...' }}</span>
                <el-button type="primary" link size="small" @click="expandedComments[index] = !expandedComments[index]">
                  {{ expandedComments[index] ? '收起' : '展开' }}
                </el-button>
              </template>
            </div>

            <!-- 多条审批记录折叠展示 -->
            <div v-if="!props.hideComments && hasMultipleRecords(node)" class="multi-records">
              <el-button type="info" link size="small" @click="toggleRecords(index)">
                <span>···</span>
                <span class="record-count">还有 {{ (node.approvalRecords?.length || 0) - 1 }} 条记录</span>
              </el-button>
              <div v-if="expandedRecords[index]" class="records-list">
                <div v-for="(record, rIdx) in node.approvalRecords!.slice(1)" :key="rIdx" class="record-item">
                  <div class="record-header">
                    <span>{{ record.assigneeName || record.assignee }}</span>
                    <el-tag v-if="record.action" :type="getActionTagType(record.action)" size="small">
                      {{ getActionLabel(record.action) }}
                    </el-tag>
                    <span class="record-time">{{ record.endTime || record.startTime }}</span>
                  </div>
                  <div v-if="record.comment" class="record-comment">{{ record.comment }}</div>
                  <div v-if="record.duration" class="record-duration">耗时：{{ record.duration }}</div>
                </div>
              </div>
            </div>

            <!-- 附件列表 -->
            <div v-if="node.attachments && node.attachments.length > 0" class="attachment-list">
              <div class="attachment-label">附件：</div>
              <div v-for="(att, idx) in node.attachments" :key="idx" class="attachment-item">
                <a :href="att.fileUrl" target="_blank" class="attachment-link">
                  <el-icon><Document /></el-icon>
                  {{ att.fileName }}
                </a>
              </div>
            </div>
          </div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无流程节点" :image-size="80" />
    </template>

    <!-- 审批记录模式 -->
    <template v-else>
      <el-timeline v-if="comments && comments.length > 0">
        <el-timeline-item
          v-for="item in comments"
          :key="item.id"
          :timestamp="item.createTime"
          :type="getCommentType(item.action)"
          placement="top"
        >
          <div class="timeline-content">
            <div class="timeline-header">
              <span class="node-name">{{ item.userName }}</span>
              <el-tag :type="getCommentTagType2(item.action)" size="small">
                {{ item.action }}
              </el-tag>
            </div>
            <div class="timeline-info" v-if="item.comment">
              {{ item.comment }}
            </div>
          </div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无审批记录" :image-size="80" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { Check, Clock, Loading, Close, Document } from '@element-plus/icons-vue'
import type { ProcessNodeVO, CommentVO } from '../types/approval'
import { formatRelativeTime, getActionLabel, getActionTagType, calcElapsed } from '../utils/timeFormat'

interface Props {
  nodes?: ProcessNodeVO[]
  comments?: CommentVO[]
  mode?: 'nodes' | 'comments'
  hideComments?: boolean
  hideStatus?: boolean
}

const props = defineProps<Props>()

const currentMode = computed(() => {
  if (props.mode) return props.mode
  if (props.comments && props.comments.length > 0 && (!props.nodes || props.nodes.length === 0)) {
    return 'comments'
  }
  return 'nodes'
})

// 审批意见展开状态
const expandedComments = ref<boolean[]>([])
// 多条记录展开状态
const expandedRecords = ref<boolean[]>([])

// 当 nodes 变化时重置展开状态
watch(() => props.nodes, (newNodes) => {
  const len = newNodes?.length || 0
  expandedComments.value = new Array(len).fill(false)
  expandedRecords.value = new Array(len).fill(false)
}, { immediate: true })
const hasMultipleRecords = (node: ProcessNodeVO): boolean => {
  return (node.approvalRecords?.length || 0) > 1
}

const toggleRecords = (index: number) => {
  expandedRecords.value[index] = !expandedRecords.value[index]
}

const getNodeDisplayName = (node: ProcessNodeVO): string => {
  const name = node.nodeName
  const isIdLike = !name || /^(sid-|Event_|Activity_|Gateway_|start|end)/i.test(name)
  if (node.nodeType?.includes('StartEvent')) return isIdLike ? '开始' : name
  if (node.nodeType?.includes('EndEvent')) return isIdLike ? '结束' : name
  return name || node.nodeId
}

const isRejected = (node: ProcessNodeVO): boolean => {
  if (node.status !== 'completed') return false
  return node.action === 'reject' || node.action === 'terminate'
}

const getNodeStatusType = (node: ProcessNodeVO): string => {
  if (node.status === 'completed') {
    if (isRejected(node)) return 'danger'
    if (node.action === 'withdraw') return 'warning'
    return 'success'
  }
  if (node.status === 'active') return 'warning'
  return 'info'
}

const getNodeStatusIcon = (node: ProcessNodeVO) => {
  if (node.status === 'completed') {
    if (isRejected(node)) return Close
    return Check
  }
  if (node.status === 'active') return Loading
  return Clock
}

const getCommentType = (action: string): string => {
  if (action.includes('驳回') || action.includes('拒绝') || action.includes('退回')) return 'danger'
  if (action.includes('通过') || action.includes('同意')) return 'success'
  if (action.includes('转办') || action.includes('委托')) return 'warning'
  return 'primary'
}

const getCommentTagType2 = (action: string): string => {
  if (action.includes('驳回') || action.includes('拒绝') || action.includes('退回')) return 'danger'
  if (action.includes('通过') || action.includes('同意')) return 'success'
  if (action.includes('转办') || action.includes('委托')) return 'warning'
  return 'primary'
}
</script>

<style scoped>
.approval-timeline {
  padding: 8px 0;
}

.timeline-content {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.timeline-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.node-name {
  font-weight: 600;
  color: var(--el-text-color-primary);
  font-size: 14px;
}

.timeline-info {
  font-size: 13px;
  color: var(--el-text-color-regular);
}

.timeline-info.elapsed {
  color: var(--el-color-warning);
}

.timeline-comment-inline {
  margin-top: 4px;
  padding: 8px 12px;
  background: var(--el-fill-color-lighter);
  border-radius: 4px;
  font-size: 13px;
  color: var(--el-text-color-regular);
  line-height: 1.6;
}

.comment-text {
  word-break: break-all;
}

.assignee-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 4px;
}

.assignee-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.assignee-name {
  color: var(--el-text-color-regular);
}

.assignee-time {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.multi-records {
  margin-top: 4px;
}

.record-count {
  margin-left: 4px;
  color: var(--el-text-color-secondary);
}

.records-list {
  margin-top: 8px;
  padding-left: 12px;
  border-left: 2px solid var(--el-border-color-lighter);
}

.record-item {
  padding: 8px 0;
  border-bottom: 1px dashed var(--el-border-color-lighter);
}

.record-item:last-child {
  border-bottom: none;
}

.record-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.record-time {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.record-comment {
  margin-top: 4px;
  font-size: 13px;
  color: var(--el-text-color-regular);
}

.record-duration {
  margin-top: 2px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.attachment-list {
  margin-top: 6px;
}

.attachment-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-bottom: 4px;
}

.attachment-item {
  margin-bottom: 4px;
}

.attachment-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--el-color-primary);
  text-decoration: none;
}

.attachment-link:hover {
  text-decoration: underline;
}

/* 脉冲动画效果 */
.is-active-pulse :deep(.el-timeline-item__node) {
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(230, 162, 60, 0.4); }
  70% { box-shadow: 0 0 0 8px rgba(230, 162, 60, 0); }
  100% { box-shadow: 0 0 0 0 rgba(230, 162, 60, 0); }
}
</style>
