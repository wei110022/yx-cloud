<template>
  <div style="margin-top: 16px">
    <el-form-item label="决策表引用">
      <el-input v-model="businessRuleForm.decisionTableReferenceKey" clearable @change="updateElementTask" />
    </el-form-item>
    <el-form-item label="结果变量名">
      <el-input v-model="businessRuleForm.resultVariableName" clearable @change="updateElementTask" />
    </el-form-item>
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string
  type?: string
}

const props = defineProps<Props>()

const businessRuleForm = ref({
  decisionTableReferenceKey: '',
  resultVariableName: '',
})

const bpmnElement = shallowRef<any>(null)

const resetTaskForm = () => {
  const bo = bpmnElement.value?.businessObject
  if (!bo) return
  businessRuleForm.value.decisionTableReferenceKey =
    bo['flowable:decisionTableReferenceKey'] || bo.$attrs?.['flowable:decisionTableReferenceKey'] || ''
  businessRuleForm.value.resultVariableName =
    bo['flowable:resultVariableName'] || bo.$attrs?.['flowable:resultVariableName'] || ''
}

const updateElementTask = () => {
  const attrs: Record<string, any> = {
    'flowable:decisionTableReferenceKey': businessRuleForm.value.decisionTableReferenceKey || null,
    'flowable:resultVariableName': businessRuleForm.value.resultVariableName || null,
  }
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, attrs)
}

watch(
  () => props.id,
  () => {
    bpmnElement.value = window.bpmnInstances.bpmnElement
    nextTick(() => resetTaskForm())
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  bpmnElement.value = null
})
</script>
