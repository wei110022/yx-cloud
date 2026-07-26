import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'
import type { ProcessNodeVO } from '../types/approval'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

/**
 * 格式化相对时间（如"2小时前"、"3天前"）
 */
export function formatRelativeTime(dateStr: string): string {
  if (!dateStr) return ''
  const d = dayjs(dateStr)
  if (!d.isValid()) return dateStr
  return d.fromNow()
}

/**
 * action 到中文标签的映射
 */
export function getActionLabel(action: string): string {
  const map: Record<string, string> = {
    approve: '已通过',
    reject: '已驳回',
    withdraw: '已撤回',
    transfer: '已转办',
    delegate: '已委托',
    terminate: '已终止',
    submit: '已提交'
  }
  return map[action] || action
}

/**
 * action 到 Element Plus tag type 的映射
 */
export function getActionTagType(action: string): string {
  const map: Record<string, string> = {
    approve: 'success',
    reject: 'danger',
    withdraw: 'warning',
    transfer: 'info',
    delegate: 'info',
    terminate: 'danger',
    submit: 'primary'
  }
  return map[action] || 'info'
}

/** 节点视觉配置 */
export interface NodeVisualConfig {
  color: string
  icon: string
  tagType: string
  tagLabel: string
  lineStyle: 'solid' | 'dashed'
}

/**
 * 节点状态到视觉方案的映射
 */
export function getNodeVisualConfig(node: ProcessNodeVO): NodeVisualConfig {
  if (node.status === 'completed') {
    const action = node.action || 'approve'
    switch (action) {
      case 'reject':
      case 'terminate':
        return { color: '#F56C6C', icon: 'Close', tagType: 'danger', tagLabel: getActionLabel(action), lineStyle: 'solid' }
      case 'withdraw':
        return { color: '#E6A23C', icon: 'RefreshLeft', tagType: 'warning', tagLabel: '已撤回', lineStyle: 'solid' }
      case 'transfer':
      case 'delegate':
        return { color: '#409EFF', icon: 'Switch', tagType: 'info', tagLabel: getActionLabel(action), lineStyle: 'solid' }
      case 'submit':
        return { color: '#409EFF', icon: 'Promotion', tagType: 'primary', tagLabel: '已提交', lineStyle: 'solid' }
      default:
        return { color: '#67C23A', icon: 'Check', tagType: 'success', tagLabel: '已通过', lineStyle: 'solid' }
    }
  }
  if (node.status === 'active') {
    return { color: '#E6A23C', icon: 'Loading', tagType: 'warning', tagLabel: '进行中', lineStyle: 'solid' }
  }
  // pending
  return { color: '#C0C4CC', icon: 'Clock', tagType: 'info', tagLabel: '待处理', lineStyle: 'dashed' }
}

/**
 * 格式化耗时（毫秒数到人类可读文本）
 */
export function formatDuration(ms: number): string {
  if (ms < 0) ms = 0
  const seconds = Math.floor(ms / 1000)
  const minutes = Math.floor(seconds / 60)
  const hours = Math.floor(minutes / 60)
  const days = Math.floor(hours / 24)

  if (days > 0) {
    return `${days}天${hours % 24}小时`
  } else if (hours > 0) {
    return `${hours}小时${minutes % 60}分钟`
  } else if (minutes > 0) {
    return `${minutes}分钟`
  } else {
    return `${seconds}秒`
  }
}

/**
 * 计算已等待时长（从 startTime 到当前时间）
 */
export function calcElapsed(startTime: string): string {
  if (!startTime) return ''
  const start = dayjs(startTime)
  if (!start.isValid()) return ''
  const ms = dayjs().diff(start)
  return formatDuration(ms)
}
