import request from '@/utils/request'

// 流程推进/审批通过
export function advanceTask(data: any) {
  return request({ url: '/flowable/flow/advanceTask', method: 'post', data })
}

// 流程自由跳转（退回/撤回/任意跳转）
export function flowFreeJump(data: any) {
  return request({ url: '/flowable/flow/flowFreeJump', method: 'post', data })
}

// 任务委派
export function delegateFlowTask(data: any) {
  return request({ url: '/flowable/flow/delegateTask', method: 'post', data })
}

// 任务转办
export function transferFlowTask(data: any) {
  return request({ url: '/flowable/flow/transfer', method: 'post', data })
}

// 加签
export function addMultiInstance(data: any) {
  return request({ url: '/flowable/flow/addMultiInstance', method: 'post', data })
}

// 减签
export function deleteMultiInstance(data: any) {
  return request({ url: '/flowable/flow/deleteMultiInstance', method: 'post', data })
}

// 获取可退回/跳转节点列表
export function getBackNodes(taskId: string, type?: string) {
  return request({ url: '/flowable/flow/getBackNodesByTaskId', method: 'post', params: { taskId, type } })
}

// 获取可减签任务列表
export function getDeleteTask(taskId: string) {
  return request({ url: '/flowable/flow/getDeleteTask', method: 'post', params: { taskId } })
}

// 删除/终止流程实例
export function deleteFlow(processInstId: string) {
  return request({ url: '/flowable/flow/deleteFlow', method: 'post', params: { processInstId } })
}

// 抄送任务
export function copyTask(data: { taskId: string; userIds: string[]; comment?: string }) {
  return request({ url: '/flowable/flow/copyTask', method: 'post', data })
}
