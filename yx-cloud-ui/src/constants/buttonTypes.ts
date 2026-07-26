// 按钮类型枚举（仅 UserTask 节点使用，发起页按钮固定不在此列表）
export const BUTTON_TYPES = {
  approve: { label: '通过', color: 'primary', group: 'basic' },
  submit: { label: '提交', color: 'primary', group: 'basic' },
  rejectPrev: { label: '退回上一步', color: 'warning', group: 'basic' },
  rejectStart: { label: '退回发起人', color: 'warning', group: 'basic' },
  rejectTo: { label: '退回指定节点', color: 'warning', group: 'rejectExt' },
  rejectTerminate: { label: '驳回终止', color: 'danger', group: 'basic' },
  terminate: { label: '终止', color: 'danger', group: 'basic' },
  transfer: { label: '转办', color: 'default', group: 'collab' },
  delegate: { label: '委托', color: 'default', group: 'collab' },
  addSignBefore: { label: '前加签', color: 'default', group: 'collab' },
  addSignAfter: { label: '后加签', color: 'default', group: 'collab' },
  save: { label: '暂存', color: 'default', group: 'other' },
  claim: { label: '签收', color: 'default', group: 'other' },
  copy: { label: '抄送', color: 'default', group: 'other' },
} as const

// 按钮分组（仅 UserTask）
export const BUTTON_GROUPS = [
  { key: 'basic', label: '基础审批', types: ['approve', 'submit', 'rejectPrev', 'rejectStart', 'rejectTerminate', 'terminate'] },
  { key: 'rejectExt', label: '退回扩展', types: ['rejectTo'] },
  { key: 'collab', label: '协作操作', types: ['transfer', 'delegate', 'addSignBefore', 'addSignAfter'] },
  { key: 'other', label: '其他操作', types: ['claim', 'copy'] },
]

// 按钮模板
export const BUTTON_TEMPLATES = [
  { name: '发起申请', enabledTypes: ['submit'] },
  { name: '普通审批', enabledTypes: ['approve', 'rejectPrev'] },
  { name: '会签审批', enabledTypes: ['approve', 'rejectPrev', 'addSignBefore', 'addSignAfter'] },
  { name: '审阅节点', enabledTypes: ['approve', 'copy'] },
  { name: '完整审批', enabledTypes: ['approve', 'rejectPrev', 'rejectStart', 'rejectTo', 'transfer', 'delegate'] },
  { name: '终止审批', enabledTypes: ['approve', 'rejectPrev', 'terminate'] },
]

// 获取按钮默认 label
export function getDefaultLabel(buttonType: string): string {
  return BUTTON_TYPES[buttonType as keyof typeof BUTTON_TYPES]?.label || buttonType
}

// 兼容旧 reject → rejectPrev 映射
export function migrateButtonConfig(config: any[]): any[] {
  return config.map(btn => {
    if (btn.buttonType === 'reject') {
      return { ...btn, buttonType: 'rejectPrev', label: btn.label === '退回' ? '退回上一步' : btn.label }
    }
    return btn
  })
}
