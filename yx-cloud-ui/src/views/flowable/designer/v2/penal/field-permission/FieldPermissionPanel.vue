<template>
  <div class="panel-tab__content" v-loading="loading">
    <!-- 未绑定表单提示 -->
    <div v-if="!formDefinitionId" class="no-form-tip">
      <el-icon :size="16"><WarningFilled /></el-icon>
      <span>请先在表单配置中关联表单</span>
    </div>

    <!-- 关联的表单已不可用警告 -->
    <div v-else-if="formUnavailable" class="form-unavailable-tip">
      <el-alert title="关联的表单已不可用" type="warning" :closable="false" show-icon>
        <template #default>
          <span>表单服务暂不可用或关联的表单定义已被删除，已保存的权限配置仍然有效。</span>
        </template>
      </el-alert>
    </div>

    <template v-else>
      <!-- 批量操作 + 搜索 -->
      <div class="field-toolbar">
        <div class="batch-actions">
          <el-button size="small" @click="batchSet('editable')">全部可编辑</el-button>
          <el-button size="small" @click="batchSet('readonly')">全部只读</el-button>
          <el-button size="small" @click="batchSet('hidden')">全部隐藏</el-button>
          <el-button size="small" type="warning" plain @click="resetToDefault">重置为默认</el-button>
        </div>
        <el-input v-if="fieldList.length > 10" v-model="searchKey" size="small"
                  placeholder="搜索字段" clearable class="field-search" />
      </div>

      <!-- 字段权限表格 -->
      <el-table :data="filteredFields" size="small" border stripe max-height="400">
        <el-table-column label="字段名称" prop="fieldName" min-width="120" show-overflow-tooltip />
        <el-table-column label="必填" width="60" align="center">
          <template #default="{ row }">
            <el-radio v-model="row.permission" label="required" @change="onPermissionChange">&nbsp;</el-radio>
          </template>
        </el-table-column>
        <el-table-column label="可编辑" width="70" align="center">
          <template #default="{ row }">
            <el-radio v-model="row.permission" label="editable" @change="onPermissionChange">&nbsp;</el-radio>
          </template>
        </el-table-column>
        <el-table-column label="只读" width="60" align="center">
          <template #default="{ row }">
            <el-radio v-model="row.permission" label="readonly" @change="onPermissionChange">&nbsp;</el-radio>
          </template>
        </el-table-column>
        <el-table-column label="隐藏" width="60" align="center">
          <template #default="{ row }">
            <el-radio v-model="row.permission" label="hidden" @change="onPermissionChange">&nbsp;</el-radio>
          </template>
        </el-table-column>
      </el-table>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { WarningFilled } from '@element-plus/icons-vue'
import { getFormDefinition } from '@/api/form/definition'
import { getNodeConfig } from '@/api/flowable/nodeConfig'

interface FieldPermissionItem {
  fieldId: string
  fieldName: string
  permission: 'required' | 'editable' | 'readonly' | 'hidden'
}

interface Props {
  processDefinitionKey: string
  nodeId: string
  nodeType: string
  formDefinitionId: string | null
}

const props = defineProps<Props>()
const emit = defineEmits<{
  (e: 'configChange', payload: { fieldPermissions: string }): void
}>()

const loading = ref(false)
const searchKey = ref('')
const fieldList = ref<FieldPermissionItem[]>([])
const formUnavailable = ref(false)
// drawingList 缓存（以 formDefinitionId 为 key）
const drawingListCache = new Map<string, any[]>()

// 审批类字段判断
function isApprovalField(item: any): boolean {
  if (item.tag === 'el-upload') return true
  if (item.tag === 'el-input' && item.type === 'textarea') return true
  return false
}

// 生成默认权限
function getDefaultPermission(nodeType: string, field: any): FieldPermissionItem['permission'] {
  if (nodeType === 'StartEvent') return 'editable'
  // UserTask: 审批类字段 editable，其他 readonly
  return isApprovalField(field) ? 'editable' : 'readonly'
}

// 从 drawingList 解析字段列表
function parseFields(drawingList: any[]): { fieldId: string; fieldName: string; raw: any }[] {
  const fields: { fieldId: string; fieldName: string; raw: any }[] = []
  for (const item of drawingList) {
    if (item.layout === 'colFormItem' && item.vModel) {
      fields.push({ fieldId: item.vModel, fieldName: item.label || item.vModel, raw: item })
    } else if (item.layout === 'rowFormItem' && item.type === 'detail' && item.detailKey) {
      fields.push({ fieldId: item.detailKey, fieldName: item.label || item.detailKey, raw: item })
    }
  }
  return fields
}

// 加载表单字段 + 已有配置
async function loadData() {
  if (!props.formDefinitionId || !props.processDefinitionKey || !props.nodeId) {
    fieldList.value = []
    formUnavailable.value = false
    return
  }
  loading.value = true
  formUnavailable.value = false
  try {
    // 1. 获取 drawingList（带缓存）
    let drawingList: any[] = []
    const cacheKey = String(props.formDefinitionId)
    if (drawingListCache.has(cacheKey)) {
      drawingList = drawingListCache.get(cacheKey)!
    } else {
      try {
        const formRes = await getFormDefinition(props.formDefinitionId)
        const def = formRes.data
        if (def?.formJson) {
          const parsed = JSON.parse(def.formJson)
          drawingList = parsed.drawingList || parsed.fields || []
          drawingListCache.set(cacheKey, drawingList)
        } else {
          // 表单定义返回为空（可能已被删除）
          formUnavailable.value = true
          fieldList.value = []
          return
        }
      } catch (formErr) {
        // Feign 调用失败或表单定义不存在
        console.warn('获取表单定义失败，表单服务暂不可用', formErr)
        formUnavailable.value = true
        fieldList.value = []
        return
      }
    }

    const parsedFields = parseFields(drawingList)

    // 2. 查询已有节点配置
    let savedPermissions: FieldPermissionItem[] = []
    try {
      const configRes = await getNodeConfig(props.processDefinitionKey, props.nodeId)
      if (configRes.data?.fieldPermissions) {
        savedPermissions = JSON.parse(configRes.data.fieldPermissions)
      }
    } catch { /* 无已有配置，使用默认 */ }

    const savedMap = new Map(savedPermissions.map(p => [p.fieldId, p.permission]))

    // 3. 合并：已有配置优先，否则使用默认
    fieldList.value = parsedFields.map(f => ({
      fieldId: f.fieldId,
      fieldName: f.fieldName,
      permission: savedMap.get(f.fieldId) || getDefaultPermission(props.nodeType, f.raw)
    }))
  } catch (e) {
    console.error('加载字段权限失败', e)
    ElMessage.error('获取字段列表失败，请检查表单服务')
  } finally {
    loading.value = false
    // 加载完成后（无论是已有配置还是默认配置），都 emit 一次，确保 nodeConfigStore 有数据
    if (fieldList.value.length > 0) {
      doSave()
    }
  }
}

// 搜索过滤
const filteredFields = computed(() => {
  if (!searchKey.value) return fieldList.value
  const key = searchKey.value.toLowerCase()
  return fieldList.value.filter(f => f.fieldName.toLowerCase().includes(key))
})

// 自动保存
let saveTimer: ReturnType<typeof setTimeout> | null = null
function onPermissionChange() {
  if (saveTimer) clearTimeout(saveTimer)
  saveTimer = setTimeout(() => doSave(), 500)
}

async function doSave() {
  emit('configChange', { fieldPermissions: JSON.stringify(fieldList.value) })
}

// 批量设置
function batchSet(permission: FieldPermissionItem['permission']) {
  fieldList.value.forEach(f => { f.permission = permission })
  onPermissionChange()
}

// 重置为默认
async function resetToDefault() {
  if (!props.formDefinitionId) return
  const cacheKey = String(props.formDefinitionId)
  const drawingList = drawingListCache.get(cacheKey) || []
  const parsedFields = parseFields(drawingList)
  fieldList.value = parsedFields.map(f => ({
    fieldId: f.fieldId,
    fieldName: f.fieldName,
    permission: getDefaultPermission(props.nodeType, f.raw)
  }))
  onPermissionChange()
}

// 监听 props 变化重新加载
watch(
  () => [props.processDefinitionKey, props.nodeId, props.formDefinitionId],
  () => { searchKey.value = ''; loadData() },
  { immediate: true }
)
</script>

<style scoped>
.no-form-tip {
  display: flex; align-items: center; gap: 6px;
  padding: 16px; color: #909399; font-size: 13px;
}
.form-unavailable-tip {
  padding: 12px;
}
.field-toolbar {
  display: flex; justify-content: space-between; align-items: center;
  padding: 8px 0; flex-wrap: wrap; gap: 8px;
}
.batch-actions { display: flex; gap: 4px; flex-wrap: wrap; }
.field-search { width: 160px; }
</style>
