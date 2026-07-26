import request from '@/utils/request'

// 查询已完成流程实例列表
export function listFinishedInstance(query: any) {
  return request({ url: '/flowable/history/instance/list', method: 'get', params: query })
}

// 查询用户已办任务列表
export function listDoneTask(query: any) {
  return request({ url: '/flowable/history/task/list', method: 'get', params: query })
}

// 查询流程实例审批记录
export function listActivities(instanceId: string) {
  return request({ url: '/flowable/history/instance/' + instanceId + '/activities', method: 'get' })
}
