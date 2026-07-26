import request from '@/utils/request'

// 保存节点配置（upsert）
export function saveNodeConfig(data: any) {
  return request({ url: '/flowable/node-config/save', method: 'post', data })
}

// 查询单个节点配置
export function getNodeConfig(processDefinitionKey: string, nodeId: string) {
  return request({ url: '/flowable/node-config', method: 'get', params: { processDefinitionKey, nodeId } })
}

// 查询流程下所有节点配置
export function listNodeConfig(processDefinitionKey: string) {
  return request({ url: '/flowable/node-config/list', method: 'get', params: { processDefinitionKey } })
}

// 删除流程下所有节点配置
export function deleteNodeConfigByProcess(processDefinitionKey: string) {
  return request({ url: '/flowable/node-config', method: 'delete', params: { processDefinitionKey } })
}

// 删除单个节点配置
export function deleteNodeConfig(processDefinitionKey: string, nodeId: string) {
  return request({ url: '/flowable/node-config/node', method: 'delete', params: { processDefinitionKey, nodeId } })
}

// 查询引用某表单的流程模型列表
export function getFormRelations(formDefinitionId: number) {
  return request({ url: '/flowable/node-config/form-relations', method: 'get', params: { formDefinitionId } })
}

// 查询流程模型关联的表单列表
export function getProcessForms(processDefinitionKey: string) {
  return request({ url: '/flowable/node-config/process-forms', method: 'get', params: { processDefinitionKey } })
}

// 同步节点配置（清理过期节点）
export function syncNodeConfig(processDefinitionKey: string, activeNodeIds: string[]) {
  return request({ url: '/flowable/node-config/sync', method: 'post', params: { processDefinitionKey }, data: activeNodeIds })
}

// 批量保存节点配置
export function batchSaveNodeConfig(data: any[]) {
  return request({ url: '/flowable/node-config/batch-save', method: 'post', data })
}

// 查询流程所有节点的表单版本绑定情况（已废弃）
// export function getVersionStatus(processDefinitionKey: string) { ... }
