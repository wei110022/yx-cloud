<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="信号引用">
        <SignalRefSelect v-model="bindSignalId" @change="onSignalChange" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import SignalRefSelect from '../../ref-select/SignalRefSelect.vue';

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const bindSignalId = ref('-1');
const bpmnElement = shallowRef<any>(null);

const getEventDefinition = () => {
  return bpmnElement.value?.businessObject?.eventDefinitions?.[0];
};

const resetForm = () => {
  const eventDef = getEventDefinition();
  bindSignalId.value = eventDef?.signalRef?.id || '-1';
};

const onSignalChange = (signalRef: any) => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    signalRef: signalRef,
  });
};

watch(
  () => props.id,
  () => {
    bpmnElement.value = window.bpmnInstances.bpmnElement;
    nextTick(() => resetForm());
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  bpmnElement.value = null;
});
</script>
