/**
 * 审批中心 TypeScript 类型定义
 */

/**
 * 审批状态枚举
 */
export enum ApprovalStatus {
  DRAFT = 'draft',
  PROCESSING = 'processing',
  APPROVED = 'approved',
  WITHDRAWN = 'withdrawn',
  REJECTED = 'rejected'
}

/**
 * 分类类型枚举
 */
export enum CategoryType {
  TODO = 'todo',           // 待办
  DONE = 'done',           // 已办
  CC = 'cc',              // 抄送
  MY_STARTED = 'myStarted', // 我发起的
  MY_DRAFT = 'myDraft'    // 我的草稿
}

/**
 * 任务状态枚举
 */
export enum TaskStatus {
  PENDING = 'pending',      // 待处理
  IN_PROGRESS = 'inProgress', // 进行中
  COMPLETED = 'completed',   // 已完成
  REJECTED = 'rejected',    // 已拒绝
  CANCELLED = 'cancelled'   // 已取消
}

/**
 * 流程分组统计 VO
 */
export interface ProcessGroupVO {
  processDefinitionKey: string
  processName: string
  count: number
}

/**
 * 分类统计 VO
 */
export interface CategoryStatsVO {
  category: CategoryType
  categoryName: string
  totalCount: number
  groups: ProcessGroupVO[]
}

/**
 * 任务卡片 VO
 */
export interface TaskCardVO {
  id?: string                        // 卡片ID
  taskId?: string                    // 任务ID（待办时有值）
  processInstanceId: string          // 流程实例ID
  processDefinitionKey: string       // 流程定义Key
  processDefinitionName?: string     // 流程定义名称（兼容）
  processName?: string               // 流程名称（后端实际字段）
  taskName?: string                  // 任务名称
  currentTaskName?: string           // 当前任务名称
  startUserName?: string             // 发起人（兼容）
  initiator?: string                 // 发起人用户名（后端实际字段）
  initiatorName?: string             // 发起人中文名称
  startTime: string                  // 发起时间
  endTime?: string                   // 处理时间
  duration?: string                  // 耗时
  status: string                     // 状态（可能是枚举值或中文）
  businessKey?: string               // 业务主键
  formTitle?: string                 // 表单标题
  priority?: number                  // 优先级
  dueDate?: string                   // 截止时间
  description?: string               // 描述
}

/**
 * 流程节点 VO
 */
export interface ProcessNodeVO {
  nodeId: string                     // 节点ID
  nodeName: string                   // 节点名称
  nodeType: string                   // 节点类型（startEvent/userTask/endEvent）
  status: 'completed' | 'active' | 'pending'  // 节点状态
  action?: 'approve' | 'reject' | 'submit' | 'withdraw' | 'transfer' | 'delegate' | 'terminate'  // 审批动作
  assignee?: string                  // 处理人
  assigneeName?: string              // 处理人姓名
  startTime?: string                 // 开始时间
  endTime?: string                   // 结束时间
  duration?: string                  // 耗时
  comment?: string                   // 审批意见
  assigneeList?: AssigneeInfo[]      // 会签处理人列表
  attachments?: AttachmentInfo[]     // 附件列表
  approvalRecords?: ApprovalRecordVO[]  // 多条审批记录列表
}

/**
 * 审批记录 VO（同一节点多条记录）
 */
export interface ApprovalRecordVO {
  taskId: string
  assignee: string
  assigneeName: string
  action?: string
  comment?: string
  startTime?: string
  endTime?: string
  duration?: string
}

/**
 * 审批记录 VO
 */
export interface CommentVO {
  id: string                         // 评论ID
  taskId?: string                    // 任务ID
  processInstanceId: string          // 流程实例ID
  userId: string                     // 用户ID
  userName: string                   // 用户姓名
  action: string                     // 操作类型（通过/拒绝/转办等）
  comment: string                    // 审批意见
  createTime: string                 // 创建时间
}

/**
 * 按钮配置 VO
 */
export interface ButtonConfigVO {
  buttonCode: string                 // 按钮编码
  buttonName: string                 // 按钮名称
  buttonType: 'primary' | 'success' | 'warning' | 'danger' | 'info' | 'default'
  visible: boolean                   // 是否可见
  enabled: boolean                   // 是否可用
  icon?: string                      // 图标
  order: number                      // 排序
  disableReason?: string             // 禁用原因提示
}

/**
 * 任务详情 VO
 */
export interface TaskDetailVO {
  // 表单数据
  formData: Record<string, any>      // 表单数据
  formSchema: Record<string, any>    // 表单Schema
  fieldPermissions: Record<string, 'readonly' | 'editable' | 'hidden'> // 字段权限
  
  // 流程信息
  processInstanceId: string          // 流程实例ID
  processDefinitionName: string      // 流程定义名称
  processDefinitionKey: string       // 流程定义Key
  businessKey: string                // 业务主键
  startUserName: string              // 发起人
  initiatorName?: string             // 发起人中文名称
  startTime: string                  // 发起时间
  status: TaskStatus                 // 状态
  
  // 流程节点
  processNodes: ProcessNodeVO[]      // 流程节点列表
  
  // 审批记录
  comments: CommentVO[]              // 审批记录列表
  
  // 按钮配置
  buttons: ButtonConfigVO[]          // 可用按钮列表
  
  // 当前任务信息（仅待办时有值）
  taskId?: string                    // 任务ID
  taskName?: string                  // 任务名称
}

/**
 * 筛选条件
 */
export interface FilterParams {
  status?: TaskStatus                // 状态
  startTime?: string                 // 开始时间（起始）
  endTime?: string                   // 结束时间（截止）
  startUserName?: string             // 发起人
  processDefinitionName?: string     // 流程名称
  taskName?: string                  // 任务名称
}

/**
 * 会签处理人信息
 */
export interface AssigneeInfo {
  userName: string
  nickName: string
  status: 'completed' | 'active'
  endTime?: string
}

/**
 * 附件信息
 */
export interface AttachmentInfo {
  fileName: string
  fileUrl: string
}
