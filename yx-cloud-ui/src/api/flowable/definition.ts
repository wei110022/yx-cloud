import request from '@/utils/request'

// 查询流程定义列表
export function listDefinition(query: any) {
  return request({ url: '/flowable/process/definition/list', method: 'get', params: query })
}

// 挂起流程定义
export function suspendDefinition(id: string) {
  return request({ url: '/flowable/process/definition/' + id + '/suspend', method: 'put' })
}

// 激活流程定义
export function activateDefinition(id: string) {
  return request({ url: '/flowable/process/definition/' + id + '/activate', method: 'put' })
}

// 删除流程定义
export function delDefinition(deploymentId: string) {
  return request({ url: '/flowable/process/definition/' + deploymentId, method: 'delete' })
}

// 深度删除流程定义（清理所有关联数据）
export function deepDeleteDefinition(processDefinitionKeys: string[]) {
  return request({ url: '/flowable/process/definition/deep-delete', method: 'delete', data: processDefinitionKeys })
}

// 获取流程定义 BPMN XML
export function getDefinitionXml(id: string) {
  return request({ url: '/flowable/process/definition/' + id + '/xml', method: 'get' })
}

// 获取启动表单
export function getStartForm(key: string) {
  return request({ url: `/flowable/process/definition/${key}/start-form`, method: 'get' })
}

// 获取流程图片（通过 axios 带 token，返回 blob）
export function getDefinitionDiagram(id: string, instanceId?: string) {
  let url = '/flowable/process/definition/' + id + '/diagram'
  if (instanceId) {
    url += '?instanceId=' + instanceId
  }
  return request({ url, method: 'get', responseType: 'blob' })
}
