/**
 * 审批状态映射工具函数
 */

/** 状态 → Element Plus Tag 类型 */
export const getStatusType = (status?: string): string => {
  if (!status) return 'info'
  // 枚举值映射
  const typeMap: Record<string, string> = {
    pending: 'info',
    inProgress: 'warning',
    completed: 'success',
    rejected: 'danger',
    cancelled: 'info',
    running: 'warning'
  }
  if (typeMap[status]) return typeMap[status]
  // 中文状态映射
  if (status.includes('审批中') || status.includes('进行中')) return 'warning'
  if (status.includes('完成') || status.includes('结束')) return 'success'
  if (status.includes('拒绝') || status.includes('驳回')) return 'danger'
  if (status.includes('挂起')) return 'info'
  return 'info'
}

/** 状态 → 展示文本 */
export const getStatusText = (status?: string): string => {
  if (!status) return '-'
  const textMap: Record<string, string> = {
    pending: '待处理',
    inProgress: '审批中',
    completed: '已完成',
    rejected: '已拒绝',
    cancelled: '已取消',
    running: '审批中'
  }
  return textMap[status] || status
}
