<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="事件触发">
        <el-checkbox v-model="subProcessForm.triggeredByEvent" label="triggeredByEvent" @change="updateSubProcess" />
      </el-form-item>
      <el-form-item label="异步延续">
        <el-checkbox v-model="subProcessForm.asyncBefore" label="异步前" @change="updateSubProcess" />
        <el-checkbox v-model="subProcessForm.asyncAfter" label="异步后" @change="updateSubProcess" />
        <el-checkbox
          v-model="subProcessForm.exclusive"
          v-if="subProcessForm.asyncAfter || subProcessForm.asyncBefore"
          label="排除"
          @change="updateSubProcess"
        />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string
  type?: string
}

const props = defineProps<Props>()

const subProcessForm = ref({
  triggeredByEvent: false,
  asyncBefore: false,
  asyncAfter: false,
  exclusive: false
})

const bpmnElement = shallowRef<any>(null)

const resetSubProcessForm = () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement
  const bo = bpmnElement.value?.businessObject
  subProcessForm.value.triggeredByEvent = bo?.triggeredByEvent ?? false
  subProcessForm.value.asyncBefore = bo?.asyncBefore ?? false
  subProcessForm.value.asyncAfter = bo?.asyncAfter ?? false
  subProcessForm.value.exclusive = bo?.exclusive ?? false
}

const updateSubProcess = () => {
  if (!subProcessForm.value.asyncBefore && !subProcessForm.value.asyncAfter) {
    subProcessForm.value.exclusive = false
  }
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    triggeredByEvent: subProcessForm.value.triggeredByEvent,
    asyncBefore: subProcessForm.value.asyncBefore,
    asyncAfter: subProcessForm.value.asyncAfter,
    exclusive: subProcessForm.value.exclusive
  })
}

watch(
  () => props.id,
  () => {
    nextTick(() => resetSubProcessForm())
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
</style>
