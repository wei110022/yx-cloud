/**
 * 组织名称查询服务
 *
 * 通过后端 /system/org/names 接口批量查询 ID→名称。
 * 后端优先从 Redis 缓存读取，缓存未命中则查数据库并回填。
 * 前端维护页面级内存缓存，避免同一页面生命周期内重复请求。
 */
import request from '@/utils/request'
import { listUser, deptTreeSelect } from '@/api/system/user'
import { listRole } from '@/api/system/role'
import { listPost } from '@/api/system/post'

// 页面级内存缓存（避免同一页面重复请求）
const memCache = {
  user: new Map<string, string>(),
  dept: new Map<string, string>(),
  role: new Map<string, string>(),
  post: new Map<string, string>(),
}

// 列表缓存（选择器弹窗用）
let _deptTree: any[] | null = null
let _roleList: any[] | null = null
let _postList: any[] | null = null

/** 获取部门树（选择器用） */
export async function getDeptTree(): Promise<any[]> {
  if (_deptTree) return _deptTree
  _deptTree = (await deptTreeSelect()).data || []
  return _deptTree
}

/** 获取角色列表（选择器用） */
export async function getRoleList(): Promise<any[]> {
  if (_roleList) return _roleList
  const res = await listRole({ pageNum: 1, pageSize: 9999 } as any)
  _roleList = (res.rows || []).filter((r: any) => r.status === '0')
  _roleList.forEach((r: any) => memCache.role.set(r.roleKey, r.roleName))
  return _roleList
}

/** 获取岗位列表（选择器用） */
export async function getPostList(): Promise<any[]> {
  if (_postList) return _postList
  const res = await listPost({ pageNum: 1, pageSize: 9999 } as any)
  _postList = (res.rows || []).filter((p: any) => p.status === '0')
  _postList.forEach((p: any) => memCache.post.set(p.postCode, p.postName))
  return _postList
}

/**
 * 批量解析用户名→昵称
 * 调用后端接口（后端有 Redis 缓存），结果存入内存缓存
 */
export async function resolveUserNames(userNames: string[]): Promise<void> {
  const missing = userNames.filter(n => n && !memCache.user.has(n))
  if (!missing.length) return
  try {
    const res: any = await request({ url: '/system/org/names', method: 'post', data: { userNames: missing } })
    const users = res.data?.users || {}
    Object.entries(users).forEach(([k, v]) => memCache.user.set(k, v as string))
  } catch (e) {
    // 接口失败，用原值兜底
    missing.forEach(n => memCache.user.set(n, n))
  }
}

/**
 * 批量解析候选组 ID→名称
 * 格式: "dept:100", "role:admin", "post:ceo"
 */
export async function resolveGroupNames(groups: string[]): Promise<void> {
  const deptIds: string[] = []
  const roleKeys: string[] = []
  const postCodes: string[] = []

  groups.forEach(g => {
    if (g.startsWith('dept:')) { const id = g.substring(5); if (!memCache.dept.has(id)) deptIds.push(id) }
    if (g.startsWith('role:')) { const k = g.substring(5); if (!memCache.role.has(k)) roleKeys.push(k) }
    if (g.startsWith('post:')) { const c = g.substring(5); if (!memCache.post.has(c)) postCodes.push(c) }
  })

  if (!deptIds.length && !roleKeys.length && !postCodes.length) return

  try {
    const body: any = {}
    if (deptIds.length) body.deptIds = deptIds
    if (roleKeys.length) body.roleKeys = roleKeys
    if (postCodes.length) body.postCodes = postCodes
    const res: any = await request({ url: '/system/org/names', method: 'post', data: body })
    const data = res.data || {}
    if (data.depts) Object.entries(data.depts).forEach(([k, v]) => memCache.dept.set(k, v as string))
    if (data.roles) Object.entries(data.roles).forEach(([k, v]) => memCache.role.set(k, v as string))
    if (data.posts) Object.entries(data.posts).forEach(([k, v]) => memCache.post.set(k, v as string))
  } catch (e) {
    // 兜底
    deptIds.forEach(id => memCache.dept.set(id, id))
    roleKeys.forEach(k => memCache.role.set(k, k))
    postCodes.forEach(c => memCache.post.set(c, c))
  }
}

/** 同步获取显示名称（从内存缓存读） */
export function getDisplayName(value: string): string {
  if (!value) return ''
  if (value.startsWith('dept:')) return memCache.dept.get(value.substring(5)) || value.substring(5)
  if (value.startsWith('role:')) return memCache.role.get(value.substring(5)) || value.substring(5)
  if (value.startsWith('post:')) return memCache.post.get(value.substring(5)) || value.substring(5)
  return memCache.user.get(value) || value
}

/** 获取候选组 tag 类型（颜色） */
export function groupTagType(value: string): string | undefined {
  if (value.startsWith('dept:')) return undefined   // 默认蓝色
  if (value.startsWith('role:')) return 'success'   // 绿色
  if (value.startsWith('post:')) return 'warning'   // 橙色
  return 'info'
}

/** 获取候选组 tag 前缀文字 */
export function groupTagPrefix(value: string): string {
  if (value.startsWith('dept:')) return '[部门] '
  if (value.startsWith('role:')) return '[角色] '
  if (value.startsWith('post:')) return '[岗位] '
  return ''
}

/** 暴露内存缓存（供选择器确认时写入） */
export function getCache() { return memCache }
