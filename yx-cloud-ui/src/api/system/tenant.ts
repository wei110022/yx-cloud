import request from '@/utils/request'
import type { TenantQueryParams, SysTenant, AjaxResult, TableDataInfo } from '@/types'

// 查询租户列表
export function listTenant(query: TenantQueryParams): Promise<TableDataInfo<SysTenant[]>> {
  return request({
    url: '/system/tenant/list',
    method: 'get',
    params: query
  })
}

// 查询租户详细
export function getTenant(tenantId: number): Promise<AjaxResult<SysTenant>> {
  return request({
    url: '/system/tenant/' + tenantId,
    method: 'get'
  })
}

// 新增租户（返回初始管理员账号/密码）
export function addTenant(data: SysTenant): Promise<AjaxResult> {
  return request({
    url: '/system/tenant',
    method: 'post',
    data: data
  })
}

// 修改租户
export function updateTenant(data: SysTenant): Promise<AjaxResult> {
  return request({
    url: '/system/tenant',
    method: 'put',
    data: data
  })
}

// 修改租户状态
export function changeTenantStatus(tenantId: number, status: string): Promise<AjaxResult> {
  return request({
    url: '/system/tenant/changeStatus',
    method: 'put',
    data: { tenantId, status }
  })
}
