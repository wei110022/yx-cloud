import request from '@/utils/request'

/** 消息查询参数 */
export interface MessageQueryParams {
  msgType?: string
  isRead?: number
  pageNum: number
  pageSize: number
}

// 查询消息分页列表
export function listMessage(query: MessageQueryParams) {
  return request({
    url: '/system/message/list',
    method: 'get',
    params: query
  })
}

// 获取未读消息数量
export function getUnreadCount() {
  return request({
    url: '/system/message/unread-count',
    method: 'get'
  })
}

// 标记单条消息已读
export function markRead(id: string) {
  return request({
    url: '/system/message/read/' + id,
    method: 'put'
  })
}

// 全部标记已读
export function markAllRead() {
  return request({
    url: '/system/message/read-all',
    method: 'put'
  })
}

// 批量删除消息
export function deleteMessage(ids: string) {
  return request({
    url: '/system/message/' + ids,
    method: 'delete'
  })
}
