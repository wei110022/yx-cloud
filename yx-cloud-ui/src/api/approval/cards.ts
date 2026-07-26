import request from '@/utils/request'

// 获取待办卡片列表
export function getTodoCards(query: any) {
  return request({
    url: '/flowable/approval/todo/cards',
    method: 'get',
    params: query
  })
}

// 获取已办卡片列表
export function getDoneCards(query: any) {
  return request({
    url: '/flowable/approval/done/cards',
    method: 'get',
    params: query
  })
}

// 获取我发起的卡片列表
export function getMyStartedCards(query: any) {
  return request({
    url: '/flowable/approval/my-started/cards',
    method: 'get',
    params: query
  })
}

// 获取抄送卡片列表
export function getCcCards(query: any) {
  return request({
    url: '/flowable/approval/cc/cards',
    method: 'get',
    params: query
  })
}

// 获取草稿卡片列表
export function getDraftCards(query: any) {
  return request({
    url: '/flowable/approval/draft/cards',
    method: 'get',
    params: query
  })
}

// 删除草稿
export function deleteDraft(draftId: string, userId?: string) {
  return request({
    url: `/flowable/approval/draft/${draftId}`,
    method: 'delete',
    params: { userId }
  })
}

// 获取待办任务详情
export function getTodoDetail(taskId: string, userId: string) {
  return request({
    url: `/flowable/approval/todo/detail/${taskId}`,
    method: 'get',
    params: { userId }
  })
}

// 获取流程实例详情
export function getInstanceDetail(processInstanceId: string, userId: string, category?: string) {
  return request({
    url: `/flowable/approval/instance/detail/${processInstanceId}`,
    method: 'get',
    params: { userId, category }
  })
}

// 撤回流程（发起人）
export function withdrawProcess(processInstanceId: string, userId: string, comment?: string) {
  return request({
    url: `/flowable/approval/withdraw/${processInstanceId}`,
    method: 'post',
    params: { userId, comment }
  })
}

// 驳回终止流程
export function rejectTerminateProcess(processInstanceId: string, userId: string, comment?: string) {
  return request({
    url: `/flowable/approval/reject-terminate/${processInstanceId}`,
    method: 'post',
    params: { userId, comment }
  })
}

// 审批人撤回
export function approverWithdraw(processInstanceId: string, userId: string, comment?: string) {
  return request({
    url: '/flowable/approval/approver-withdraw',
    method: 'post',
    params: { processInstanceId, userId, comment }
  })
}

// 获取流程节点预览（发起申请时展示审批流程）
export function getProcessPreview(processDefinitionKey: string) {
  return request({
    url: `/flowable/approval/process/preview/${processDefinitionKey}`,
    method: 'get'
  })
}
