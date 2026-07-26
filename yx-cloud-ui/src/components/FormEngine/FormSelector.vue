<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="80px" @submit.prevent>
      <!-- 开始节点未绑定表单时，后续节点提示 -->
      <el-alert
        v-if="showStartNodeTip"
        type="info"
        :closable="false"
        show-icon
        style="margin-bottom: 8px;"
      >
        请先为开始节点配置表单
      </el-alert>

      <!-- 表单失效警告：表单已删除或已禁用时展示 -->
      <FormStatusWarning
        :form-definition-id="effectiveFormId ? String(effectiveFormId) : null"
        :form-status="formStatus"
        @save-disabled="onSaveDisabledChange"
      />

      <el-form-item label="关联表单">
        <!-- 开始节点未绑定表单时，禁止后续节点选择 -->
        <el-select v-model="selectedFormId" clearable placeholder="请选择表单"
                   :disabled="showStartNodeTip"
                   @change="onFormSelect" @clear="onFormClear">
          <el-option v-for="f in formList" :key="f.id"
                     :label="f.name" :value="String(f.id)" />
        </el-select>
      </el-form-item>
      <!-- 继承状态说明 -->
      <div v-if="isInherited" class="inherit-tip">
        <el-tag size="small" type="info">继承自开始节点（主表单）</el-tag>
      </div>
      <div v-if="isInherited" class="inherit-desc">
        审批时将展示发起人填写的表单数据，按当前节点的字段权限控制可编辑性
      </div>
      <!-- 独立绑定说明 -->
      <div v-if="isIndependentBind" class="inherit-tip">
        <el-tag size="small" type="warning">已绑定独立表单，审批时将展示独立的空白表单</el-tag>
      </div>
      <!-- 手动绑定后可重置为继承 -->
      <div v-if="inheritedFormId && !isInherited && isUserTask" class="inherit-tip">
        <el-button size="small" link type="primary" @click="resetToInherit">重置为继承</el-button>
      </div>
    </el-form>
    <div class="element-drawer__button" v-if="effectiveFormId">
      <el-button size="small" type="primary" @click="goDesigner">设计表单</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, inject, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { allFormDefinitions, validateForms } from '@/api/form/definition'
import FormStatusWarning from '@/views/flowable/designer/v2/penal/form/FormStatusWarning.vue'

interface Props {
  id?: string
  type?: string
}

const props = defineProps<Props>()
const emit = defineEmits<{
  (e: 'formChange', formId: string | null, meta?: { cleared?: boolean }): void
  (e: 'saveDisabled', disabled: boolean): void
}>()

const prefix = inject<string>('prefix')
const width = inject<number>('width')
const startEventFormId = inject<import('vue').Ref<string>>('startEventFormId', ref(''))
const router = useRouter()

interface FormSimpleItem {
  id: string | number
  name: string
}

const selectedFormId = ref<string>('')
const formList = ref<FormSimpleItem[]>([])
const inheritedFormId = ref<string>('')

const isUserTask = computed(() => props.type === 'UserTask')

// 是否处于继承状态：UserTask + 无手动绑定 + 有继承来源
const isInherited = computed(() =>
  isUserTask.value && !selectedFormId.value && !!inheritedFormId.value
)

// 实际生效的表单 ID（手动绑定优先，否则继承）
const effectiveFormId = computed(() =>
  selectedFormId.value || (isUserTask.value ? inheritedFormId.value : '') || ''
)

// 是否为独立绑定状态：UserTask + 手动绑定了表单 + 有继承来源 + 绑定的不是继承表单
const isIndependentBind = computed(() =>
  isUserTask.value && !!selectedFormId.value && !!inheritedFormId.value && selectedFormId.value !== inheritedFormId.value
)

// 开始节点未绑定表单时，后续节点需要提示
const showStartNodeTip = computed(() =>
  isUserTask.value && !inheritedFormId.value && !selectedFormId.value
)

/** 表单状态：normal-正常 / disabled-已禁用 / deleted-已删除 / null-未知 */
const formStatus = ref<'normal' | 'disabled' | 'deleted' | null>(null)

/** 校验表单状态，调用 validateForms 接口 */
async function checkFormStatus(formId: string | null) {
  if (!formId) {
    formStatus.value = null
    return
  }
  try {
    const res = await validateForms([formId])
    const data = res.data
    if (!data) {
      // 接口无数据时降级处理，不展示警告
      formStatus.value = null
      return
    }
    if (data.missingFormIds?.includes(formId)) {
      formStatus.value = 'deleted'
    } else if (data.disabledFormIds?.includes(formId)) {
      formStatus.value = 'disabled'
    } else {
      formStatus.value = 'normal'
    }
  } catch (e) {
    // 校验接口失败时降级处理，不展示警告（设计文档：降级处理）
    console.warn('表单状态校验失败', e)
    formStatus.value = null
  }
}

/** FormStatusWarning 的 save-disabled 事件：向上传递给父组件 */
function onSaveDisabledChange(disabled: boolean) {
  emit('saveDisabled', disabled)
}

/** 加载所有可用表单定义 */
async function loadFormList() {
  try {
    const res = await allFormDefinitions()
    formList.value = res.data || []
  } catch (e) {
    console.error('加载表单列表失败', e)
  }
}

/** 选择表单 → 写入 BPMN XML formKey */
function onFormSelect(formId: string) {
  const bpmnElement = (window as any).bpmnInstances.bpmnElement
  ;(window as any).bpmnInstances.modeling.updateProperties(bpmnElement, {
    formKey: formId
  })
  emit('formChange', formId || null)
  // 用户更换表单后重新校验状态
  checkFormStatus(formId || null)
}

/** 清除关联 → 移除 formKey */
function onFormClear() {
  selectedFormId.value = ''
  const bpmnElement = (window as any).bpmnInstances.bpmnElement
  ;(window as any).bpmnInstances.modeling.updateProperties(bpmnElement, {
    formKey: undefined
  })
  // 主动清除：emit null 并附带 cleared 标记，通知父组件清空内存暂存配置
  emit('formChange', null, { cleared: true })
  // 清除表单后重置状态
  formStatus.value = null
}

/** 重置为继承 */
function resetToInherit() {
  selectedFormId.value = ''
  const bpmnElement = (window as any).bpmnInstances.bpmnElement
  ;(window as any).bpmnInstances.modeling.updateProperties(bpmnElement, {
    formKey: undefined
  })
  emit('formChange', inheritedFormId.value || null)
}

function goDesigner() {
  if (effectiveFormId.value) {
    router.push(`/form/designer/${effectiveFormId.value}`)
  }
}

/** 从 BPMN 元素读取当前 formKey */
function resetFormData() {
  const bpmnElement = (window as any).bpmnInstances.bpmnElement
  if (bpmnElement) {
    const formKey = bpmnElement.businessObject?.formKey
    selectedFormId.value = formKey ? String(formKey) : ''
  } else {
    selectedFormId.value = ''
  }
  // 更新继承来源（使用 inject 的响应式变量）
  inheritedFormId.value = isUserTask.value ? (startEventFormId.value || '') : ''
  // 通知父组件
  emit('formChange', effectiveFormId.value || null)
  // 加载节点配置时校验表单状态
  checkFormStatus(effectiveFormId.value || null)
}

loadFormList()

// 监听开始节点表单变化，UserTask 未手动绑定时实时更新继承
watch(
  () => startEventFormId.value,
  (newVal) => {
    if (!isUserTask.value) return
    // 有手动绑定的表单，不覆盖（Preservation 3.5）
    if (selectedFormId.value) return
    inheritedFormId.value = newVal || ''
    emit('formChange', effectiveFormId.value || null)
  }
)

watch(
  () => props.id,
  (val) => {
    if (val && val.length) {
      nextTick(() => resetFormData())
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.inherit-tip {
  padding: 0 0 8px 80px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.inherit-desc {
  padding: 0 0 8px 80px;
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
  line-height: 1.5;
}
</style>
