<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="链接名称">
        <el-input v-model="linkName" clearable @change="updateLinkName" placeholder="链接事件名称" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
interface Props { id?: string; type?: string; }
const props = defineProps<Props>();

const linkName = ref('');
const bpmnElement = shallowRef<any>(null);

const getEventDefinition = () => bpmnElement.value?.businessObject?.eventDefinitions?.[0];

const resetForm = () => {
  const eventDef = getEventDefinition();
  linkName.value = eventDef?.name || '';
};

const updateLinkName = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    name: linkName.value || undefined
  });
};

watch(() => props.id, () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement;
  nextTick(() => resetForm());
}, { immediate: true });

onBeforeUnmount(() => { bpmnElement.value = null; });
</script>
