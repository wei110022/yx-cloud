import request from '@/utils/request'

// 查询流程实例列表
export function listInstance(query: any) {
  return request({ url: '/flowable/process/instance/list', method: 'get', params: query })
}

// 启动流程实例
export function startInstance(data: any) {
  return request({ url: '/flowable/process/instance/start', method: 'post', data })
}

// 挂起流程实例
export function suspendInstance(id: string) {
  return request({ url: '/flowable/process/instance/' + id + '/suspend', method: 'put' })
}

// 激活流程实例
export function activateInstance(id: string) {
  return request({ url: '/flowable/process/instance/' + id + '/activate', method: 'put' })
}

// 终止流程实例
export function delInstance(id: string) {
  return request({ url: '/flowable/process/instance/' + id, method: 'delete' })
}

// 获取流程实例高亮数据（XML + 节点状态）
export function getInstanceHighlight(instanceId: string) {
  return request({ url: '/flowable/process/instance/' + instanceId + '/highlight', method: 'get' })
}
