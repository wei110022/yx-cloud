import request from '@/utils/request'

// 创建流程分类
export function createCategory(data: any) {
  return request({ url: '/flowable/category', method: 'post', data })
}

// 更新流程分类
export function updateCategory(id: number, data: any) {
  return request({ url: `/flowable/category/${id}`, method: 'put', data })
}

// 查询分类树形列表
export function getCategoryTree(status?: string) {
  return request({ url: '/flowable/category/tree', method: 'get', params: { status } })
}

// 删除流程分类
export function deleteCategory(id: number) {
  return request({ url: `/flowable/category/${id}`, method: 'delete' })
}
