<template>
  <div class="form-renderer">
    <el-form
      ref="formRef"
      :model="formModelProxy"
      :rules="formRules"
      :size="mergedFormConf.size"
      :label-position="mergedFormConf.labelPosition"
      :label-width="mergedFormConf.labelWidth + 'px'"
      :disabled="props.readonly"
    >
      <el-row :gutter="mergedFormConf.gutter">
        <template v-for="item in effectiveSchema" :key="item.formId">
          <!-- colFormItem: main table field -->
          <el-col v-if="item.layout === 'colFormItem'" :span="item.span || mergedFormConf.span">
            <el-form-item :label="item.label" :prop="item.vModel" :label-width="item.labelWidth ? item.labelWidth + 'px' : undefined">
              <render-component
                :conf="item"
                :model-value="formModelProxy[item.vModel]"
                @update:model-value="(val: any) => formModelProxy[item.vModel] = val"
              />
            </el-form-item>
          </el-col>

          <!-- rowFormItem default: plain row container -->
          <el-col v-else-if="item.layout === 'rowFormItem' && item.type !== 'detail'" :span="24">
            <el-row :gutter="item.gutter || mergedFormConf.gutter">
              <template v-for="child in item.children" :key="child.formId">
                <el-col :span="child.span || mergedFormConf.span">
                  <el-form-item :label="child.label" :prop="child.vModel" :label-width="child.labelWidth ? child.labelWidth + 'px' : undefined">
                    <render-component
                      :conf="child"
                      :model-value="formModelProxy[child.vModel]"
                      @update:model-value="(val: any) => formModelProxy[child.vModel] = val"
                    />
                  </el-form-item>
                </el-col>
              </template>
            </el-row>
          </el-col>

          <!-- rowFormItem detail: detail table -->
          <el-col v-else-if="item.layout === 'rowFormItem' && item.type === 'detail'" :span="24">
            <div class="detail-table-wrapper">
              <div class="detail-table-header">
                <span class="detail-table-title">{{ item.label || '明细表' }}</span>
                <el-button
                  v-if="!props.readonly"
                  size="small"
                  type="primary"
                  :icon="Plus"
                  @click="addDetailRow(item.detailKey!, item.children)"
                >
                  新增行
                </el-button>
              </div>
              <el-table
                :data="formModelProxy.detailData[item.detailKey!] || []"
                border
                size="small"
                style="width: 100%"
              >
                <el-table-column
                  v-for="child in item.children"
                  :key="child.formId"
                  :label="child.label"
                  :min-width="140"
                >
                  <template #default="{ row, $index }">
                    <el-form-item
                      :prop="`detailData.${item.detailKey}.${$index}.${child.vModel}`"
                      :rules="buildFieldRules(child)"
                      label=""
                      class="detail-form-item"
                    >
                      <render-component
                        :conf="child"
                        :model-value="row[child.vModel]"
                        @update:model-value="(val: any) => row[child.vModel] = val"
                      />
                    </el-form-item>
                  </template>
                </el-table-column>
                <el-table-column v-if="!props.readonly" label="操作" width="70" align="center">
                  <template #default="{ $index }">
                    <el-button
                      size="small"
                      type="danger"
                      link
                      @click="removeDetailRow(item.detailKey!, $index)"
                    >
                      删除
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-col>
        </template>
      </el-row>
    </el-form>

    <!-- Approval area -->
    <div v-if="showApproval" class="approval-area">
      <el-divider content-position="left">审批意见</el-divider>
      <el-input
        v-model="approvalComment"
        type="textarea"
        :rows="3"
        placeholder="请输入审批意见"
        :disabled="props.readonly"
      />
      <div class="approval-buttons" v-if="!props.readonly">
        <el-button type="success" @click="handleApproval('approve')">同意</el-button>
        <el-button type="danger" @click="handleApproval('reject')">驳回</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { trigger } from '@/utils/generator/config'
import RenderComponent from '@/utils/generator/render.js'

interface ColFormItem {
  layout: 'colFormItem'
  tag: string
  tagIcon: string
  type?: string
  label: string
  vModel: string
  formId: number
  placeholder?: string
  defaultValue?: any
  span: number
  labelWidth?: number | null
  style?: Record<string, string>
  clearable?: boolean
  required?: boolean
  disabled?: boolean
  readonly?: boolean
  regList?: Array<{ pattern: string; message: string }>
  options?: Array<{ label: string; value: any }>
  [key: string]: any
}

interface RowFormItem {
  layout: 'rowFormItem'
  tagIcon: string
  type: 'default' | 'detail'
  detailKey?: string
  label?: string
  componentName: string
  gutter?: number
  layoutTree?: boolean
  children: ColFormItem[]
  formId: number
  [key: string]: any
}

type DrawingItem = ColFormItem | RowFormItem

interface FormConf {
  formRef: string
  formModel: string
  size: 'large' | 'default' | 'small'
  labelPosition: 'left' | 'right' | 'top'
  labelWidth: number
  formRules: string
  gutter: number
  disabled: boolean
  span: number
  formBtns: boolean
}

interface FieldPermissionItem {
  fieldId: string
  fieldName: string
  permission: 'required' | 'editable' | 'readonly' | 'hidden'
}

const props = withDefaults(defineProps<{
  schema: DrawingItem[]
  formConf?: Partial<FormConf>
  data?: Record<string, any>
  detailData?: Record<string, any[]>
  readonly?: boolean
  showApproval?: boolean
  fieldPermissions?: FieldPermissionItem[]
}>(), {
  readonly: false,
  showApproval: false,
})

const emit = defineEmits<{
  (e: 'submit', payload: {
    formData: Record<string, any>
    detailData: Record<string, any[]>
    comment?: string
    action?: 'approve' | 'reject'
  }): void
}>()

const formRef = ref<FormInstance>()
const approvalComment = ref('')

// Default form configuration
const defaultFormConf: FormConf = {
  formRef: 'formRef',
  formModel: 'formData',
  size: 'default',
  labelPosition: 'right',
  labelWidth: 100,
  formRules: 'rules',
  gutter: 15,
  disabled: false,
  span: 24,
  formBtns: true,
}

const mergedFormConf = computed<FormConf>(() => ({
  ...defaultFormConf,
  ...(props.formConf || {}),
} as FormConf))

// Permission map for quick lookup
const permissionMap = computed(() => {
  const map = new Map<string, string>()
  if (props.fieldPermissions && props.fieldPermissions.length > 0) {
    props.fieldPermissions.forEach(fp => map.set(fp.fieldId, fp.permission))
  }
  return map
})

const hasPermissions = computed(() => permissionMap.value.size > 0)

// Apply field permissions to schema: filter hidden, mark readonly/required
// When readonly=true, force all fields disabled regardless of permissions
const effectiveSchema = computed<DrawingItem[]>(() => {
  if (props.readonly) {
    // 全局只读：强制所有字段 disabled=true，覆盖 conf 中的 disabled:false
    return props.schema.map(item => {
      if (item.layout === 'colFormItem') {
        return { ...item, disabled: true }
      }
      if (item.layout === 'rowFormItem' && item.children) {
        return {
          ...item,
          children: item.children.map((child: any) => ({ ...child, disabled: true }))
        }
      }
      return item
    })
  }

  if (!hasPermissions.value) return props.schema

  return props.schema
    .filter(item => {
      // Filter out hidden colFormItems
      if (item.layout === 'colFormItem' && item.vModel) {
        return permissionMap.value.get(item.vModel) !== 'hidden'
      }
      // Filter out hidden detail tables
      if (item.layout === 'rowFormItem' && item.type === 'detail' && item.detailKey) {
        return permissionMap.value.get(item.detailKey) !== 'hidden'
      }
      return true
    })
    .map(item => {
      if (item.layout === 'colFormItem' && item.vModel) {
        const perm = permissionMap.value.get(item.vModel)
        if (!perm) return item
        const clone = { ...item }
        if (perm === 'readonly') {
          clone.disabled = true
          clone.required = false
        } else if (perm === 'required') {
          clone.disabled = false
          clone.required = true
        } else if (perm === 'editable') {
          clone.disabled = false
        }
        return clone
      }
      if (item.layout === 'rowFormItem' && item.type !== 'detail' && item.children) {
        const filteredChildren = item.children
          .filter(child => permissionMap.value.get(child.vModel) !== 'hidden')
          .map(child => {
            const perm = permissionMap.value.get(child.vModel)
            if (!perm) return child
            const clone = { ...child }
            if (perm === 'readonly') { clone.disabled = true; clone.required = false }
            else if (perm === 'required') { clone.disabled = false; clone.required = true }
            else if (perm === 'editable') { clone.disabled = false }
            return clone
          })
        return { ...item, children: filteredChildren }
      }
      return item
    })
})

// Main table + detail table combined reactive model for el-form binding
// Main table fields stored at top level, detail tables under "detailData" key
const formModelProxy = reactive<Record<string, any>>({
  detailData: {} as Record<string, any[]>,
})

// Build rules for a single field
function buildFieldRules(item: ColFormItem): any[] {
  const rules: any[] = []
  const triggerType = (trigger as Record<string, string>)[item.tag] || 'blur'

  if (item.required) {
    rules.push({
      required: true,
      message: `${item.label}不能为空`,
      trigger: triggerType,
    })
  }

  if (item.regList && item.regList.length > 0) {
    item.regList.forEach((reg) => {
      rules.push({
        pattern: new RegExp(reg.pattern),
        message: reg.message,
        trigger: triggerType,
      })
    })
  }

  return rules
}

// Build all form rules from schema
const formRules = computed<FormRules>(() => {
  const rules: FormRules = {}

  function processItems(items: DrawingItem[]) {
    items.forEach((item) => {
      if (item.layout === 'colFormItem' && item.vModel) {
        const fieldRules = buildFieldRules(item as ColFormItem)
        if (fieldRules.length > 0) {
          rules[item.vModel] = fieldRules
        }
      } else if (item.layout === 'rowFormItem' && item.type !== 'detail' && item.children) {
        // Row container children are bound to formModel directly
        item.children.forEach((child) => {
          if (child.vModel) {
            const fieldRules = buildFieldRules(child)
            if (fieldRules.length > 0) {
              rules[child.vModel] = fieldRules
            }
          }
        })
      }
      // Detail table rules are handled inline via el-form-item :rules
    })
  }

  processItems(effectiveSchema.value)
  return rules
})

// Initialize form data from schema defaults and props.data
function initFormData() {
  // Clear existing main table keys (preserve detailData key)
  Object.keys(formModelProxy).forEach((k) => {
    if (k !== 'detailData') delete formModelProxy[k]
  })
  // Clear existing detail keys
  const dm = formModelProxy.detailData as Record<string, any[]>
  Object.keys(dm).forEach((k) => delete dm[k])

  const initialData = props.data || {}
  const initialDetailData = props.detailData || {}

  props.schema.forEach((item) => {
    if (item.layout === 'colFormItem' && item.vModel) {
      const col = item as ColFormItem
      formModelProxy[col.vModel] = initialData[col.vModel] !== undefined
        ? initialData[col.vModel]
        : (col.defaultValue !== undefined ? JSON.parse(JSON.stringify(col.defaultValue)) : undefined)
    } else if (item.layout === 'rowFormItem') {
      if (item.type === 'detail' && item.detailKey) {
        // Detail table initialization
        if (initialDetailData[item.detailKey] && initialDetailData[item.detailKey].length > 0) {
          dm[item.detailKey] = JSON.parse(JSON.stringify(initialDetailData[item.detailKey]))
        } else {
          dm[item.detailKey] = []
        }
      } else if (item.type !== 'detail' && item.children) {
        // Row container children go into main formModel
        item.children.forEach((child) => {
          if (child.vModel) {
            formModelProxy[child.vModel] = initialData[child.vModel] !== undefined
              ? initialData[child.vModel]
              : (child.defaultValue !== undefined ? JSON.parse(JSON.stringify(child.defaultValue)) : undefined)
          }
        })
      }
    }
  })
}

// Add a new row to a detail table
function addDetailRow(detailKey: string, children: ColFormItem[]) {
  const dm = formModelProxy.detailData as Record<string, any[]>
  if (!dm[detailKey]) {
    dm[detailKey] = []
  }
  const newRow: Record<string, any> = {}
  children.forEach((child) => {
    newRow[child.vModel] = child.defaultValue !== undefined
      ? JSON.parse(JSON.stringify(child.defaultValue))
      : undefined
  })
  dm[detailKey].push(newRow)
}

// Remove a row from a detail table
function removeDetailRow(detailKey: string, index: number) {
  const dm = formModelProxy.detailData as Record<string, any[]>
  if (dm[detailKey]) {
    dm[detailKey].splice(index, 1)
  }
}

// Validate the form
async function validate(): Promise<boolean> {
  if (!formRef.value) return false
  try {
    await formRef.value.validate()
    return true
  } catch {
    return false
  }
}

// Get current form data (respects fieldPermissions: only editable/required fields)
function getFormData(): { formData: Record<string, any>; detailData: Record<string, any[]> } {
  const mainData: Record<string, any> = {}
  const returnAll = !hasPermissions.value

  // Build set of editable field IDs
  const editableFields = new Set<string>()
  if (!returnAll) {
    permissionMap.value.forEach((perm, fieldId) => {
      if (perm === 'editable' || perm === 'required') {
        editableFields.add(fieldId)
      }
    })
  }

  Object.keys(formModelProxy).forEach((k) => {
    if (k !== 'detailData' && (returnAll || editableFields.has(k))) {
      mainData[k] = formModelProxy[k]
    }
  })
  return {
    formData: JSON.parse(JSON.stringify(mainData)),
    detailData: JSON.parse(JSON.stringify(formModelProxy.detailData)),
  }
}

// Handle approval action
async function handleApproval(action: 'approve' | 'reject') {
  const valid = await validate()
  if (!valid) return

  const { formData, detailData } = getFormData()
  emit('submit', {
    formData,
    detailData,
    comment: approvalComment.value || undefined,
    action,
  })
}

// Watch for schema/data changes and reinitialize
watch(
  () => [props.schema, props.data, props.detailData],
  () => {
    initFormData()
  },
  { deep: true, immediate: true }
)

// Expose public methods
defineExpose({
  validate,
  getFormData,
})
</script>

<style scoped lang="scss">
.form-renderer {
  width: 100%;
}

.detail-table-wrapper {
  margin-bottom: 18px;
  padding: 12px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 4px;

  .detail-table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;

    .detail-table-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--el-text-color-primary);
    }
  }

  .detail-form-item {
    margin-bottom: 0;

    :deep(.el-form-item__content) {
      line-height: normal;
    }
  }
}

.approval-area {
  margin-top: 16px;

  .approval-buttons {
    margin-top: 12px;
    display: flex;
    justify-content: flex-end;
    gap: 8px;
  }
}
</style>
