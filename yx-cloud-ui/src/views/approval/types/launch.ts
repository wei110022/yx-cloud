/**
 * 发起申请类型定义
 */

/**
 * 流程信息
 */
export interface FormProcess {
  key: string              // 流程定义Key
  name: string             // 流程名称
  description?: string     // 流程描述
  icon?: string            // 流程图标
  category?: string        // 流程分类
  formKey?: string         // 表单Key
  version?: number         // 流程版本
}

/**
 * 流程分类树节点
 */
export interface CategoryTreeNode {
  name: string
  key: string
  children?: CategoryTreeNode[] | FormProcess[]
}

/**
 * 表单数据
 */
export interface LaunchFormData {
  processKey: string       // 流程Key
  formData: Record<string, any>  // 表单数据
  businessKey?: string     // 业务主键
}
