<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="条件表达式">
        <el-input
          v-model="conditionForm.condition"
          type="textarea"
          :autosize="{ minRows: 2, maxRows: 4 }"
          clearable
          @change="updateCondition"
        />
      </el-form-item>
      <el-form-item label="变量名称">
        <el-input v-model="conditionForm.variableName" clearable @change="updateVariableName" />
      </el-form-item>
      <el-form-item label="变量事件">
        <el-input v-model="conditionForm.variableEvents" clearable @change="updateVariableEvents" placeholder="多个事件用逗号分隔" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
interface Props { id?: string; type?: string; }
const props = defineProps<Props>();

const conditionForm = ref({ condition: '', variableName: '', variableEvents: '' });
const bpmnElement = shallowRef<any>(null);

const getEventDefinition = () => bpmnElement.value?.businessObject?.eventDefinitions?.[0];

const resetForm = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  conditionForm.value.condition = eventDef.condition?.body || '';
  conditionForm.value.variableName = eventDef.variableName || '';
  conditionForm.value.variableEvents = eventDef.variableEvents || '';
};

const updateCondition = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  const condition = conditionForm.value.condition
    ? window.bpmnInstances.moddle.create('bpmn:FormalExpression', { body: conditionForm.value.condition })
    : undefined;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, { condition });
};

const updateVariableName = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    variableName: conditionForm.value.variableName || undefined
  });
};

const updateVariableEvents = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    variableEvents: conditionForm.value.variableEvents || undefined
  });
};

watch(() => props.id, () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement;
  nextTick(() => resetForm());
}, { immediate: true });

onBeforeUnmount(() => { bpmnElement.value = null; });
</script>
