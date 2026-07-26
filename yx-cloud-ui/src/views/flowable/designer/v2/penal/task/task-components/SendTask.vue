<template>
  <div style="margin-top: 16px">
    <el-form-item label="消息引用">
      <MessageRefSelect v-model="bindMessageId" @change="onMessageChange" />
    </el-form-item>
  </div>
</template>

<script setup lang="ts">
import MessageRefSelect from '../../ref-select/MessageRefSelect.vue'

interface Props {
  id?: string
  type?: string
}

const props = defineProps<Props>()

const bindMessageId = ref('-1')
const bpmnElement = shallowRef<any>(null)

const resetTaskForm = () => {
  const bo = bpmnElement.value?.businessObject
  bindMessageId.value = bo?.messageRef?.id || '-1'
}

const onMessageChange = (messageRef: any) => {
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, { messageRef })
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
