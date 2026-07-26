<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="等待完成">
        <el-checkbox v-model="compensateForm.waitForCompletion" @change="updateWaitForCompletion" />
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

const compensateForm = ref({
  waitForCompletion: false,
});

const bpmnElement = shallowRef<any>(null);

const getEventDefinition = () => {
  return bpmnElement.value?.businessObject?.eventDefinitions?.[0];
};

const resetForm = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  compensateForm.value.waitForCompletion = eventDef.waitForCompletion ?? false;
};

const updateWaitForCompletion = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    waitForCompletion: compensateForm.value.waitForCompletion,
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
