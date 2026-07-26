<template>
  <div style="margin-top: 16px">
    <el-form-item label="实现类型">
      <el-select v-model="serviceTaskForm.implementationType" @change="onTypeChange">
        <el-option label="Java 类" value="class" />
        <el-option label="表达式" value="expression" />
        <el-option label="委托表达式" value="delegateExpression" />
        <el-option label="外部工作者" value="externalWorkerJob" />
      </el-select>
    </el-form-item>
    <el-form-item v-if="serviceTaskForm.implementationType === 'class'" label="Java 类">
      <el-input v-model="serviceTaskForm.class" clearable @change="updateElementTask" />
    </el-form-item>
    <el-form-item v-if="serviceTaskForm.implementationType === 'expression'" label="表达式">
      <el-input v-model="serviceTaskForm.expression" clearable @change="updateElementTask" />
    </el-form-item>
    <el-form-item v-if="serviceTaskForm.implementationType === 'delegateExpression'" label="委托表达式">
      <el-input v-model="serviceTaskForm.delegateExpression" clearable @change="updateElementTask" />
    </el-form-item>
    <el-form-item v-if="serviceTaskForm.implementationType === 'externalWorkerJob'" label="Topic">
      <el-input v-model="serviceTaskForm.topic" clearable @change="updateElementTask" />
    </el-form-item>
    <el-form-item label="结果变量">
      <el-input v-model="serviceTaskForm.resultVariable" clearable @change="updateElementTask" />
    </el-form-item>
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string
  type?: string
}

const props = defineProps<Props>()

const typeAttrMap: Record<string, string> = {
  class: 'flowable:class',
  expression: 'flowable:expression',
  delegateExpression: 'flowable:delegateExpression',
  externalWorkerJob: 'flowable:topic',
}

const serviceTaskForm = ref<any>({
  implementationType: 'class',
  class: '',
  expression: '',
  delegateExpression: '',
  topic: '',
  resultVariable: '',
})

const bpmnElement = shallowRef<any>(null)

const resetTaskForm = () => {
  const bo = bpmnElement.value?.businessObject
  if (!bo) return

  serviceTaskForm.value.class = bo['flowable:class'] || bo.$attrs?.['flowable:class'] || ''
  serviceTaskForm.value.expression = bo['flowable:expression'] || bo.$attrs?.['flowable:expression'] || ''
  serviceTaskForm.value.delegateExpression = bo['flowable:delegateExpression'] || bo.$attrs?.['flowable:delegateExpression'] || ''
  serviceTaskForm.value.topic = bo['flowable:topic'] || bo.$attrs?.['flowable:topic'] || ''
  serviceTaskForm.value.resultVariable = bo['flowable:resultVariable'] || bo.$attrs?.['flowable:resultVariable'] || ''

  // Detect implementation type from existing attributes
  if (serviceTaskForm.value.class) {
    serviceTaskForm.value.implementationType = 'class'
  } else if (serviceTaskForm.value.expression) {
    serviceTaskForm.value.implementationType = 'expression'
  } else if (serviceTaskForm.value.delegateExpression) {
    serviceTaskForm.value.implementationType = 'delegateExpression'
  } else if (serviceTaskForm.value.topic) {
    serviceTaskForm.value.implementationType = 'externalWorkerJob'
  } else {
    serviceTaskForm.value.implementationType = 'class'
  }
}

const onTypeChange = () => {
  // Clear all type-specific attributes
  const clearAttrs: Record<string, any> = {
    'flowable:class': null,
    'flowable:expression': null,
    'flowable:delegateExpression': null,
    'flowable:topic': null,
  }
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, clearAttrs)

  // Reset form values for non-selected types
  serviceTaskForm.value.class = ''
  serviceTaskForm.value.expression = ''
  serviceTaskForm.value.delegateExpression = ''
  serviceTaskForm.value.topic = ''
}

const updateElementTask = () => {
  const currentType = serviceTaskForm.value.implementationType
  const attrKey = typeAttrMap[currentType]
  const formKey = currentType === 'externalWorkerJob' ? 'topic' : currentType

  const attrs: Record<string, any> = {
    [attrKey]: serviceTaskForm.value[formKey] || null,
    'flowable:resultVariable': serviceTaskForm.value.resultVariable || null,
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
