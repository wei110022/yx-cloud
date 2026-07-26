import request from '@/utils/request'

// 查询表单定义列表
export function listFormDefinition(query: any) {
  return request({ url: '/form/definition/list', method: 'get', params: query })
}

// 查询表单定义详情
export function getFormDefinition(id: string | number, version?: number) {
  return request({ url: `/form/definition/${id}`, method: 'get', params: { version } })
}

// 新增表单定义
export function createFormDefinition(data: any) {
  return request({ url: '/form/definition', method: 'post', data })
}

// 修改表单定义
export function updateFormDefinition(id: string | number, data: any) {
  return request({ url: `/form/definition/${id}`, method: 'put', data })
}

// 删除表单定义
export function deleteFormDefinition(id: string | number) {
  return request({ url: `/form/definition/${id}`, method: 'delete' })
}

// 复制表单定义
export function copyFormDefinition(id: string | number) {
  return request({ url: `/form/definition/${id}/copy`, method: 'post' })
}

// 切换表单状态（normal/disabled）
export function updateFormStatus(id: string | number, status: string) {
  return request({ url: `/form/definition/${id}/status`, method: 'put', params: { status } })
}

// 同步表结构
export function syncFormTable(id: string | number) {
  return request({ url: `/form/definition/${id}/sync-table`, method: 'post' })
}

// 预览表结构
export function previewFormTable(id: string | number) {
  return request({ url: `/form/definition/${id}/preview-table`, method: 'get' })
}

// 查询所有可用表单定义（下拉选择用）
export function allFormDefinitions() {
  return request({ url: '/form/definition/all', method: 'get' })
}

// 查询表单字段映射
export function getFormMappings(id: number) {
  return request({ url: `/form/definition/${id}/mappings`, method: 'get' })
}

// 批量校验表单定义
export function validateForms(formIds: string[]) {
  return request({ url: '/form/definition/validate', method: 'post', data: formIds })
}

// 批量查询表单最新版本号（已废弃）
// export function batchVersion(formDefinitionIds: string[]) { ... }
