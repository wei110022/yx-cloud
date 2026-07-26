<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="终止所有">
        <el-checkbox v-model="terminateForm.terminateAll" @change="updateTerminateAll" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const terminateForm = ref({
  terminateAll: false,
});

const bpmnElement = shallowRef<any>(null);

const getEventDefinition = () => {
  return bpmnElement.value?.businessObject?.eventDefinitions?.[0];
};

const resetForm = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  terminateForm.value.terminateAll =
    eventDef.$attrs?.['flowable:terminateAll'] === 'true' ||
    eventDef.$attrs?.['flowable:terminateAll'] === true ||
    false;
};

const updateTerminateAll = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    'flowable:terminateAll': terminateForm.value.terminateAll,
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
