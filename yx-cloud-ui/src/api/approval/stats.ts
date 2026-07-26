import request from '@/utils/request'

// 获取分类统计
export function getCategoryStats(userId: string) {
  return request({
    url: '/flowable/approval/stats/categories',
    method: 'get',
    params: { userId }
  })
}

// 获取指定分类下按流程定义名称分组的统计数据
export function getGroupStats(category: string, userId: string) {
  return request({
    url: '/flowable/approval/stats/groups',
    method: 'get',
    params: { category, userId }
  })
}

// 获取审批趋势统计
export function getTrendStats(userId: string, days: number = 7) {
  return request({
    url: '/flowable/approval/stats/trend',
    method: 'get',
    params: { userId, days }
  })
}

// 获取最近审批动态
export function getRecentActivities(userId: string, limit: number = 10) {
  return request({
    url: '/flowable/approval/stats/activities',
    method: 'get',
    params: { userId, limit }
  })
}
