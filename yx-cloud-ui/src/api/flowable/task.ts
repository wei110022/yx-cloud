import request from '@/utils/request'

// 查询待办任务列表
export function listTodoTask(query: any) {
  return request({ url: '/flowable/task/todo', method: 'get', params: query })
}

// 签收任务
export function claimTask(id: string, userId: string) {
  return request({ url: '/flowable/task/' + id + '/claim', method: 'put', params: { userId } })
}

// 获取任务表单（Schema + 历史数据）
export function getTaskForm(taskId: string) {
  return request({ url: `/flowable/task/${taskId}/form`, method: 'get' })
}

// 按流程实例ID获取表单（供"我发起的"详情使用）
export function getInstanceForm(processInstanceId: string) {
  return request({ url: `/flowable/task/instance/${processInstanceId}/form`, method: 'get' })
}

// 完成任务
export function completeTask(id: string, data: any) {
  return request({ url: '/flowable/task/' + id + '/complete', method: 'post', data })
}

// 委派任务
export function delegateTask(id: string, userId: string) {
  return request({ url: '/flowable/task/' + id + '/delegate', method: 'put', params: { userId } })
}

// 转办任务
export function transferTask(id: string, userId: string) {
  return request({ url: '/flowable/task/' + id + '/transfer', method: 'put', params: { userId } })
}
