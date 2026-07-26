import request from '@/utils/request'

// 保存表单数据
export function saveFormData(data: any) {
  return request({ url: '/form/data/save', method: 'post', data })
}

// 按流程实例查询表单数据列表
export function listFormData(processInstanceId: string) {
  return request({ url: '/form/data/list', method: 'get', params: { processInstanceId } })
}

// 查询表单数据详情
export function getFormDataDetail(processInstanceId: string, taskId?: string) {
  return request({ url: '/form/data/detail', method: 'get', params: { processInstanceId, taskId } })
}

// 按 ID 查询草稿详情（草稿无 processInstanceId 时使用）
export function getDraftDetail(id: string | number) {
  return request({ url: `/form/data/draft/detail/${id}`, method: 'get' })
}

// 补偿删除表单数据
export function compensateFormData(processInstanceId: string, taskId?: string) {
  return request({ url: '/form/data/compensate', method: 'delete', params: { processInstanceId, taskId } })
}

// 同步业务表字段
export function syncBizField(data: any) {
  return request({ url: '/form/data/biz/sync', method: 'put', data })
}

// 通用数据列表查询
export function listBizData(query: any) {
  return request({ url: '/form/data/biz/list', method: 'get', params: query })
}

// 获取列定义
export function getBizColumns(formDefinitionId: number) {
  return request({ url: '/form/data/biz/columns', method: 'get', params: { formDefinitionId } })
}

// 查询审批意见列表
export function listComments(processInstanceId: string) {
  return request({ url: '/form/data/comments', method: 'get', params: { processInstanceId } })
}

// 按流程定义Key删除表单数据（删除模型时调用）
export function deleteFormDataByProcessKey(processDefinitionKey: string) {
  return request({ url: '/form/data/by-process-key', method: 'delete', params: { processDefinitionKey } })
}
