import request from '@/utils/request'

/** 文档列表查询参数 */
export interface DocQueryParams {
  title?: string
  docType?: number
  folderId?: number
  pageNum?: number
  pageSize?: number
}

/** 文档对象 */
export interface DocDocument {
  id: number
  title: string
  docType: number
  folderId: number
  contentKey?: string
  fileSize: number
  creatorId: number
  creatorName: string
  updaterId?: number
  updaterName?: string
  isStar: number
  createTime: string
  updateTime: string
}

/** 文件夹对象 */
export interface DocFolder {
  id: number
  name: string
  parentId: number
  sortOrder: number
  creatorId: number
  creatorName: string
  createTime: string
  children?: DocFolder[]
}

/** 查询文档列表 */
export function listDocument(params: DocQueryParams) {
  return request({
    url: '/document/document/list',
    method: 'get',
    params
  })
}

/** 查询最近文档 */
export function getRecentDocuments(limit: number = 20) {
  return request({
    url: '/document/document/recent',
    method: 'get',
    params: { limit }
  })
}

/** 查询收藏文档 */
export function getStarredDocuments() {
  return request({
    url: '/document/document/starred',
    method: 'get'
  })
}

/** 查询回收站（已删除文档） */
export function getTrashDocuments() {
  return request({
    url: '/document/document/trash',
    method: 'get'
  })
}

/** 查询分享给我的文档 */
export function getSharedDocuments() {
  return request({
    url: '/document/document/shared',
    method: 'get'
  })
}

/** 获取文档详情 */
export function getDocument(id: number) {
  return request({
    url: `/document/document/${id}`,
    method: 'get'
  })
}

/** 新增文档 */
export function addDocument(data: Partial<DocDocument>) {
  return request({
    url: '/document/document',
    method: 'post',
    data
  })
}

/** 修改文档 */
export function updateDocument(data: Partial<DocDocument>) {
  return request({
    url: '/document/document',
    method: 'put',
    data
  })
}

/** 删除文档 */
export function deleteDocument(ids: string) {
  return request({
    url: `/document/document/${ids}`,
    method: 'delete'
  })
}

/** 切换收藏 */
export function toggleStar(id: number) {
  return request({
    url: `/document/document/star/${id}`,
    method: 'put'
  })
}

/** 查询文件夹树 */
export function getFolderTree() {
  return request({
    url: '/document/folder/tree',
    method: 'get'
  })
}

/** 查询文件夹列表 */
export function listFolder(params?: { parentId?: number }) {
  return request({
    url: '/document/folder/list',
    method: 'get',
    params
  })
}

/** 新增文件夹 */
export function addFolder(data: Partial<DocFolder>) {
  return request({
    url: '/document/folder',
    method: 'post',
    data
  })
}

/** 修改文件夹 */
export function updateFolder(data: Partial<DocFolder>) {
  return request({
    url: '/document/folder',
    method: 'put',
    data
  })
}

/** 删除文件夹 */
export function deleteFolder(id: number) {
  return request({
    url: `/document/folder/${id}`,
    method: 'delete'
  })
}

/** 保存文档内容到MinIO */
export function saveDocContent(id: number, contentJson: string) {
  return request({
    url: `/document/document/content/${id}`,
    method: 'put',
    headers: { 'Content-Type': 'application/json' },
    data: contentJson
  })
}

/** 获取文档内容从MinIO */
export function getDocContent(id: number) {
  return request({
    url: `/document/document/content/${id}`,
    method: 'get'
  })
}

/** 批量下载文档（ZIP） */
export function batchDownloadDocuments(ids: string) {
  return request({
    url: `/document/document/download/${ids}`,
    method: 'get',
    responseType: 'blob'
  })
}

// ==================== 分享接口 ====================

/** 分享记录对象 */
export interface DocShare {
  id?: number
  documentId: number
  userId: number
  userName: string
  permission: number
  sharerId?: number
  sharerName?: string
  createTime?: string
}

/** 查询文档的分享列表 */
export function getSharesByDocument(documentId: number) {
  return request({
    url: `/document/share/doc/${documentId}`,
    method: 'get'
  })
}

/** 查询当前用户收到的分享 */
export function getMyShares() {
  return request({
    url: '/document/share/my',
    method: 'get'
  })
}

/** 新增分享 */
export function addShare(data: Partial<DocShare>) {
  return request({
    url: '/document/share',
    method: 'post',
    data
  })
}

/** 修改分享权限 */
export function updateShare(data: Partial<DocShare>) {
  return request({
    url: '/document/share',
    method: 'put',
    data
  })
}

/** 删除分享 */
export function deleteShare(id: number) {
  return request({
    url: `/document/share/${id}`,
    method: 'delete'
  })
}
