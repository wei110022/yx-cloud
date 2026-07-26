<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="默认流转">
        <el-select v-model="gatewayForm.defaultFlowId" @change="updateDefaultFlow" clearable placeholder="请选择默认流转路径">
          <el-option label="无" value="" />
          <el-option
            v-for="flow in outgoingFlows"
            :key="flow.id"
            :label="flow.name || `${flow.id} → ${flow.targetRef?.name || flow.targetRef?.id || ''}`"
            :value="flow.id"
          />
        </el-select>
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

const gatewayForm = ref({
  defaultFlowId: ''
})

const outgoingFlows = ref<any[]>([])
const bpmnElement = shallowRef<any>(null)

const resetGatewayForm = () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement
  const bo = bpmnElement.value?.businessObject
  // Read outgoing sequence flows
  outgoingFlows.value = (bpmnElement.value?.outgoing || []).map((conn: any) => conn.businessObject || conn)
  // Read current default flow
  gatewayForm.value.defaultFlowId = bo?.default?.id || ''
}

const updateDefaultFlow = (val: string) => {
  if (!val) {
    window.bpmnInstances.modeling.updateProperties(bpmnElement.value, { default: null })
    return
  }
  const selectedFlow = (bpmnElement.value?.outgoing || []).find((conn: any) => {
    const bo = conn.businessObject || conn
    return bo.id === val
  })
  if (selectedFlow) {
    window.bpmnInstances.modeling.updateProperties(bpmnElement.value, { default: selectedFlow.businessObject || selectedFlow })
  }
}

watch(
  () => props.id,
  () => {
    nextTick(() => resetGatewayForm())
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
