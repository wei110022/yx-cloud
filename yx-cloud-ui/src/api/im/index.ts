import request from '@/utils/request'

// ======================== 会话管理 ========================

/**
 * 创建/复用单聊会话
 */
export function createSingleSession(data: { targetUserId: number; targetUserName?: string }) {
  return request({
    url: '/im/session/single',
    method: 'post',
    data
  })
}

/**
 * 创建群聊会话
 */
export function createGroupSession(data: { name: string; members: Array<{ userId: number; userName?: string }> }) {
  return request({
    url: '/im/session/group',
    method: 'post',
    data
  })
}

/**
 * 我的会话列表（按最近消息时间倒序，含未读数）
 */
export function getSessionList() {
  return request({
    url: '/im/session/list',
    method: 'get'
  })
}

/**
 * 添加成员
 */
export function addMembers(sessionId: number, data: { members: Array<{ userId: number; userName?: string }> }) {
  return request({
    url: `/im/session/${sessionId}/members`,
    method: 'post',
    data
  })
}

/**
 * 移除成员
 */
export function removeMember(sessionId: number, memberId: number) {
  return request({
    url: `/im/session/${sessionId}/members/${memberId}`,
    method: 'delete'
  })
}

/**
 * 群详情（含成员列表）
 */
export function getSessionDetail(sessionId: number) {
  return request({
    url: `/im/session/${sessionId}/detail`,
    method: 'get'
  })
}

/**
 * 群成员列表
 */
export function getSessionMembers(sessionId: number) {
  return request({
    url: `/im/session/${sessionId}/members`,
    method: 'get'
  })
}

/**
 * 修改群名
 */
export function updateGroupName(sessionId: number, name: string) {
  return request({
    url: `/im/session/${sessionId}/name`,
    method: 'put',
    data: { name }
  })
}

/**
 * 修改群公告
 */
export function updateGroupNotice(sessionId: number, notice: string) {
  return request({
    url: `/im/session/${sessionId}/notice`,
    method: 'put',
    data: { notice }
  })
}

/**
 * 退出群聊
 */
export function quitGroup(sessionId: number) {
  return request({
    url: `/im/session/${sessionId}/quit`,
    method: 'post'
  })
}

/**
 * 解散群聊
 */
export function dissolveGroup(sessionId: number) {
  return request({
    url: `/im/session/${sessionId}`,
    method: 'delete'
  })
}

/**
 * 转让群主
 */
export function transferOwner(sessionId: number, targetUserId: number) {
  return request({
    url: `/im/session/${sessionId}/transfer`,
    method: 'put',
    data: { targetUserId }
  })
}

/**
 * 设置/取消管理员
 */
export function updateMemberRole(sessionId: number, memberId: number, role: string) {
  return request({
    url: `/im/session/${sessionId}/members/${memberId}/role`,
    method: 'put',
    data: { role }
  })
}

/**
 * 禁言/解除禁言
 */
export function muteMember(sessionId: number, memberId: number, duration: number) {
  return request({
    url: `/im/session/${sessionId}/mute`,
    method: 'post',
    data: { memberId, duration }
  })
}

/**
 * 修改本人在该群内的昵称
 */
export function updateMemberNickname(sessionId: number, nickname: string) {
  return request({
    url: `/im/session/${sessionId}/nickname`,
    method: 'put',
    data: { nickname }
  })
}

/**
 * 获取部门树（发起群聊选人）
 */
export function getOrgDeptTree() {
  return request({
    url: '/im/session/org/deptTree',
    method: 'get'
  })
}

/**
 * 按部门获取用户列表（发起群聊选人）
 */
export function getOrgUsers(deptId: number) {
  return request({
    url: '/im/session/org/users',
    method: 'get',
    params: { deptId }
  })
}

/**
 * 我被@的消息列表
 */
export function getMyAtMessages(onlyUnreplied: boolean = false) {
  return request({
    url: '/im/message/at/list',
    method: 'get',
    params: { onlyUnreplied }
  })
}

/**
 * 某会话中我被@且需回复的未读数
 */
export function getAtUnreadCount(sessionId: number) {
  return request({
    url: '/im/message/at/count',
    method: 'get',
    params: { sessionId }
  })
}

// ======================== 消息收发 ========================

/**
 * 发送消息
 */
export function sendMessage(data: {
  sessionId: number;
  contentType: string;
  content?: string;
  extra?: string;
  replyMsgId?: number;
  atList?: Array<{ userId: number; userName: string; atType?: string }>;
}) {
  return request({
    url: '/im/message/send',
    method: 'post',
    data
  })
}

/**
 * 获取会话消息历史（游标翻页）
 */
export function getMessageHistory(params: { sessionId: number; beforeId?: number; size?: number }) {
  return request({
    url: '/im/message/history',
    method: 'get',
    params
  })
}

/**
 * 标记已读
 */
export function markRead(data: { sessionId: number; messageId: number }) {
  return request({
    url: '/im/message/read',
    method: 'post',
    data
  })
}

/**
 * 撤回消息
 */
export function recallMessage(messageId: number) {
  return request({
    url: `/im/message/recall/${messageId}`,
    method: 'post'
  })
}

/**
 * 会话内搜索聊天记录
 */
export function searchMessages(sessionId: number, keyword: string) {
  return request({
    url: '/im/message/search',
    method: 'get',
    params: { sessionId, keyword }
  })
}

// ======================== 文件上传 ========================

/**
 * 上传文件（图片/文件）
 * 复用 yx-system 的文件服务（网关 /file/** 已路由到 yx-system），
 * 返回 R<SysFile>，其中 data.url 为可直接访问的文件地址。
 */
export function uploadFile(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/file/upload',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: formData
  })
}

// ======================== 讨论圈 ========================

/**
 * 发布动态
 */
export function publishMoment(data: { content: string; images?: string[] }) {
  return request({
    url: '/im/moment/publish',
    method: 'post',
    data
  })
}

/**
 * 动态列表
 */
export function getMomentList(params: { pageNum?: number; pageSize?: number }) {
  return request({
    url: '/im/moment/list',
    method: 'get',
    params
  })
}

/**
 * 点赞/取消点赞
 */
export function toggleMomentLike(momentId: number) {
  return request({
    url: `/im/moment/${momentId}/like`,
    method: 'post'
  })
}

/**
 * 评论
 */
export function addMomentComment(data: { momentId: number; content: string; replyToId?: number; replyToName?: string }) {
  return request({
    url: '/im/moment/comment',
    method: 'post',
    data
  })
}

/**
 * 获取动态评论列表
 */
export function getMomentComments(momentId: number) {
  return request({
    url: `/im/moment/${momentId}/comments`,
    method: 'get'
  })
}

/**
 * 删除动态
 */
export function deleteMoment(momentId: number) {
  return request({
    url: `/im/moment/${momentId}`,
    method: 'delete'
  })
}
