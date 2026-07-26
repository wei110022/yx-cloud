<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="取消活动">
        <el-checkbox v-model="boundaryForm.cancelActivity" @change="updateBoundaryEvent" />
      </el-form-item>
      <el-form-item label="宿主活动">
        <span v-if="boundaryForm.attachedToRefId">
          {{ boundaryForm.attachedToRefName || boundaryForm.attachedToRefId }}
          ({{ boundaryForm.attachedToRefId }})
        </span>
        <span v-else style="color: #999">未附着</span>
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

const boundaryForm = ref({
  cancelActivity: true,
  attachedToRefId: '',
  attachedToRefName: ''
})

const bpmnElement = shallowRef<any>(null)

const resetBoundaryForm = () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement
  const bo = bpmnElement.value?.businessObject
  boundaryForm.value.cancelActivity = bo?.cancelActivity ?? true
  const attachedTo = bo?.attachedToRef
  boundaryForm.value.attachedToRefId = attachedTo?.id || ''
  boundaryForm.value.attachedToRefName = attachedTo?.name || ''
}

const updateBoundaryEvent = () => {
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    cancelActivity: boundaryForm.value.cancelActivity
  })
}

watch(
  () => props.id,
  () => {
    nextTick(() => resetBoundaryForm())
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
