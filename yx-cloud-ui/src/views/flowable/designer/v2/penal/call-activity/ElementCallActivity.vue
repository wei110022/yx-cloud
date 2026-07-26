<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="110px" @submit.prevent>
      <el-form-item label="被调用元素">
        <el-input v-model="callActivityForm.calledElement" clearable @change="updateCallActivity" />
      </el-form-item>
      <el-form-item label="调用类型">
        <el-select v-model="callActivityForm.calledElementType" @change="updateCallActivity">
          <el-option label="Key" value="key" />
          <el-option label="ID" value="id" />
        </el-select>
      </el-form-item>
      <el-form-item label="继承业务键">
        <el-checkbox v-model="callActivityForm.inheritBusinessKey" @change="updateCallActivity" />
      </el-form-item>

      <!-- In Mappings -->
      <el-divider content-position="left">输入变量映射</el-divider>
      <el-table :data="inMappings" size="small" border>
        <el-table-column label="来源" min-width="120">
          <template #default="{ row }">
            <el-input v-model="row.source" size="small" clearable @change="saveMappings" />
          </template>
        </el-table-column>
        <el-table-column label="来源表达式" min-width="140">
          <template #default="{ row }">
            <el-input v-model="row.sourceExpression" size="small" clearable @change="saveMappings" />
          </template>
        </el-table-column>
        <el-table-column label="目标" min-width="120">
          <template #default="{ row }">
            <el-input v-model="row.target" size="small" clearable @change="saveMappings" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="60">
          <template #default="{ $index }">
            <el-button size="small" link style="color: #ff4d4f" @click="removeInMapping($index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="element-drawer__button">
        <el-button size="small" type="primary" @click="addInMapping">添加输入映射</el-button>
      </div>

      <!-- Out Mappings -->
      <el-divider content-position="left">输出变量映射</el-divider>
      <el-table :data="outMappings" size="small" border>
        <el-table-column label="来源" min-width="120">
          <template #default="{ row }">
            <el-input v-model="row.source" size="small" clearable @change="saveMappings" />
          </template>
        </el-table-column>
        <el-table-column label="来源表达式" min-width="140">
          <template #default="{ row }">
            <el-input v-model="row.sourceExpression" size="small" clearable @change="saveMappings" />
          </template>
        </el-table-column>
        <el-table-column label="目标" min-width="120">
          <template #default="{ row }">
            <el-input v-model="row.target" size="small" clearable @change="saveMappings" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="60">
          <template #default="{ $index }">
            <el-button size="small" link style="color: #ff4d4f" @click="removeOutMapping($index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="element-drawer__button">
        <el-button size="small" type="primary" @click="addOutMapping">添加输出映射</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { updateElementExtensions } from '../../utils'

interface Props {
  id?: string
  type?: string
}

const props = defineProps<Props>()

const prefix = inject<string>('prefix', 'flowable')

const callActivityForm = ref({
  calledElement: '',
  calledElementType: 'key' as 'key' | 'id',
  inheritBusinessKey: false
})

interface VariableMapping {
  source: string
  sourceExpression: string
  target: string
}

const inMappings = ref<VariableMapping[]>([])
const outMappings = ref<VariableMapping[]>([])
const bpmnElement = shallowRef<any>(null)
const otherExtensionList = ref<any[]>([])

const resetCallActivityForm = () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement
  const bo = bpmnElement.value?.businessObject
  callActivityForm.value.calledElement = bo?.calledElement || ''
  callActivityForm.value.calledElementType = bo?.[`${prefix}:calledElementType`] || bo?.calledElementType || 'key'
  callActivityForm.value.inheritBusinessKey = bo?.[`${prefix}:inheritBusinessKey`] ?? bo?.inheritBusinessKey ?? false

  // Parse extension elements for in/out mappings
  const extensions = bo?.extensionElements?.values || []
  otherExtensionList.value = extensions.filter((ex: any) => ex.$type !== `${prefix}:In` && ex.$type !== `${prefix}:Out`)
  inMappings.value = extensions
    .filter((ex: any) => ex.$type === `${prefix}:In`)
    .map((el: any) => ({
      source: el.source || '',
      sourceExpression: el.sourceExpression || '',
      target: el.target || ''
    }))
  outMappings.value = extensions
    .filter((ex: any) => ex.$type === `${prefix}:Out`)
    .map((el: any) => ({
      source: el.source || '',
      sourceExpression: el.sourceExpression || '',
      target: el.target || ''
    }))
}

const updateCallActivity = () => {
  const attrs: Record<string, any> = {
    calledElement: callActivityForm.value.calledElement || null
  }
  attrs[`${prefix}:calledElementType`] = callActivityForm.value.calledElementType
  attrs[`${prefix}:inheritBusinessKey`] = callActivityForm.value.inheritBusinessKey
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, attrs)
}

const buildMappingElements = () => {
  const inElements = inMappings.value.map(m => {
    const config: Record<string, any> = { target: m.target || undefined }
    if (m.source) config.source = m.source
    if (m.sourceExpression) config.sourceExpression = m.sourceExpression
    return window.bpmnInstances.moddle.create(`${prefix}:In`, config)
  })
  const outElements = outMappings.value.map(m => {
    const config: Record<string, any> = { target: m.target || undefined }
    if (m.source) config.source = m.source
    if (m.sourceExpression) config.sourceExpression = m.sourceExpression
    return window.bpmnInstances.moddle.create(`${prefix}:Out`, config)
  })
  return [...otherExtensionList.value, ...inElements, ...outElements]
}

const saveMappings = () => {
  updateElementExtensions(bpmnElement.value, buildMappingElements())
}

const addInMapping = () => {
  inMappings.value.push({ source: '', sourceExpression: '', target: '' })
  saveMappings()
}

const removeInMapping = (index: number) => {
  inMappings.value.splice(index, 1)
  saveMappings()
}

const addOutMapping = () => {
  outMappings.value.push({ source: '', sourceExpression: '', target: '' })
  saveMappings()
}

const removeOutMapping = (index: number) => {
  outMappings.value.splice(index, 1)
  saveMappings()
}

watch(
  () => props.id,
  () => {
    nextTick(() => resetCallActivityForm())
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  bpmnElement.value = null
})
</script>

<style scoped lang="scss">
.panel-tab__content {
  padding: 16px 0;
}
.element-drawer__button {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}
</style>
