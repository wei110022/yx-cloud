<template>
  <el-dialog
    v-model="dialogVisible"
    :title="dialogTitle"
    width="800px"
    destroy-on-close
    class="form-preview-dialog"
  >
    <div class="form-preview-dialog__body">
      <!-- 顶部信息 -->
      <div class="form-preview-dialog__header">
        <el-descriptions :column="2" size="small" border>
          <el-descriptions-item label="节点名称">{{ props.nodeName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="表单名称">{{ props.formName || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 表单渲染区域 -->
      <div class="form-preview-dialog__content">
        <FormRenderer
          v-if="effectiveSchema.length > 0"
          :schema="effectiveSchema"
          :form-conf="props.formConf || {}"
          :field-permissions="effectivePermissions"
          :readonly="true"
        />
        <div v-else style="text-align: center; color: #999; padding: 40px 0;">
          暂无表单数据
        </div>
      </div>

      <!-- 按钮预览区域 -->
      <div v-if="enabledButtons.length > 0" class="form-preview-dialog__buttons">
        <el-divider content-position="left">审批按钮</el-divider>
        <div class="preview-mode-tip">
          <el-icon><WarningFilled /></el-icon>
          <span>预览模式 - 按钮不可操作</span>
        </div>
        <div class="button-list">
          <el-button
            v-for="btn in enabledButtons"
            :key="btn.buttonType"
            :type="getButtonColor(btn.buttonType)"
            disabled
          >{{ btn.label || getDefaultLabel(btn.buttonType) }}</el-button>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { WarningFilled } from '@element-plus/icons-vue'
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'
import { BUTTON_TYPES, getDefaultLabel, migrateButtonConfig } from '@/constants/buttonTypes'

interface FieldPermissionItem {
  fieldId: string
  fieldName: string
  permission: 'required' | 'editable' | 'readonly' | 'hidden'
}

interface ButtonConfigItem {
  buttonType: string
  enabled: boolean
  label?: string
}

const props = withDefaults(defineProps<{
  visible: boolean
  nodeName?: string
  formName?: string
  formSchema?: any[]
  formConf?: Record<string, any>
  fieldPermissions?: FieldPermissionItem[]
  buttonConfig?: ButtonConfigItem[]
  nodeType?: string
}>(), {
  visible: false,
  formSchema: () => [],
  formConf: () => ({}),
  fieldPermissions: () => [],
  buttonConfig: () => [],
  nodeType: 'UserTask',
})

const emit = defineEmits<{
  (e: 'update:visible', val: boolean): void
}>()

const dialogVisible = computed({
  get: () => props.visible,
  set: (val: boolean) => emit('update:visible', val),
})

const dialogTitle = computed(() => {
  const parts = ['表单预览']
  if (props.nodeName) parts.unshift(props.nodeName)
  return parts.join(' - ')
})

// 有效的表单 schema
const effectiveSchema = computed(() => props.formSchema || [])

// 字段权限：未配置时按节点类型默认规则
const effectivePermissions = computed<FieldPermissionItem[]>(() => {
  if (props.fieldPermissions && props.fieldPermissions.length > 0) {
    return props.fieldPermissions
  }
  // 未配置权限时，按节点类型生成默认权限
  if (!effectiveSchema.value.length) return []
  const defaultPerm = props.nodeType === 'StartEvent' ? 'editable' : 'readonly'
  const permissions: FieldPermissionItem[] = []
  function collectFields(items: any[]) {
    items.forEach((item: any) => {
      if (item.layout === 'colFormItem' && item.vModel) {
        permissions.push({ fieldId: item.vModel, fieldName: item.label || item.vModel, permission: defaultPerm as any })
      }
      if (item.layout === 'rowFormItem' && item.children) {
        if (item.type === 'detail' && item.detailKey) {
          permissions.push({ fieldId: item.detailKey, fieldName: item.label || item.detailKey, permission: defaultPerm as any })
        }
        collectFields(item.children)
      }
    })
  }
  collectFields(effectiveSchema.value)
  return permissions
})

// 已启用的按钮列表（兼容旧数据）
const enabledButtons = computed(() => {
  if (!props.buttonConfig || props.buttonConfig.length === 0) return []
  const migrated = migrateButtonConfig(props.buttonConfig as any[])
  return migrated.filter((btn: any) => btn.enabled)
})

// 获取按钮颜色
function getButtonColor(buttonType: string): string {
  const typeDef = BUTTON_TYPES[buttonType as keyof typeof BUTTON_TYPES]
  if (!typeDef) return 'default'
  const color = typeDef.color
  if (color === 'default') return 'info'
  return color
}
</script>

<style scoped lang="scss">
.form-preview-dialog {
  :deep(.el-dialog__body) {
    max-height: 70vh;
    overflow-y: auto;
    padding: 16px 20px;
  }
}

.form-preview-dialog__header {
  margin-bottom: 16px;
}

.form-preview-dialog__content {
  margin-bottom: 16px;
}

.form-preview-dialog__buttons {
  .preview-mode-tip {
    display: flex;
    align-items: center;
    gap: 4px;
    margin-bottom: 12px;
    font-size: 12px;
    color: var(--el-color-warning);
  }

  .button-list {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
}
</style>
