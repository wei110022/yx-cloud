import request from '@/utils/request'

// 查询模型列表
export function listModel(query: any) {
  return request({ url: '/flowable-design/model/list', method: 'get', params: query })
}

// 保存模型
export function saveModel(data: any) {
  return request({ url: '/flowable-design/model/save', method: 'post', data })
}

// 删除模型
export function delModel(id: string) {
  return request({ url: '/flowable-design/model/' + id, method: 'delete' })
}

// 部署模型（两步：先导出 XML，再调引擎部署）
export async function deployModel(id: string, modelName?: string) {
  // 第一步：从设计器导出 BPMN XML
  const blob = await request({ url: '/flowable-design/model/' + id + '/export', method: 'get', responseType: 'blob' })
  // 第二步：上传到引擎部署
  const formData = new FormData()
  formData.append('file', blob, (modelName || 'process') + '.bpmn20.xml')
  if (modelName) formData.append('name', modelName)
  return request({ url: '/flowable/process/definition/deploy', method: 'post', data: formData, headers: { 'Content-Type': 'multipart/form-data' } })
}

// 导入模型
export function importModel(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request({ 
    url: '/flowable-design/model/import', 
    method: 'post', 
    data: formData, 
    headers: { 'Content-Type': 'multipart/form-data' } 
  })
}

// 导出模型
export function exportModel(id: string) {
  return request({ url: '/flowable-design/model/' + id + '/export', method: 'get', responseType: 'blob' })
}

// ===== bpmn-js 自研设计器专用接口 =====

// 新建模型并保存 BPMN XML（自研设计器）— base64 编码
export function saveModelXml(data: { name: string; key: string; description?: string; xml: string }) {
  const payload = { ...data, xml: btoa(unescape(encodeURIComponent(data.xml))) }
  return request({ url: '/flowable-design/model/save-xml', method: 'post', data: payload })
}

// 更新模型的 BPMN XML（自研设计器）— base64 编码避免 SQL 注入过滤截断
export function updateModelXml(id: string, xml: string) {
  const xmlBase64 = btoa(unescape(encodeURIComponent(xml)))
  return request({ url: '/flowable-design/model/' + id + '/save-xml', method: 'put', data: { xml: xmlBase64 } })
}

// 获取模型的 BPMN XML（编辑时回显）
export function getModelXml(id: string) {
  return request({ url: '/flowable-design/model/' + id + '/xml', method: 'get' })
}
