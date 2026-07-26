<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="定时器类型">
        <el-select v-model="timerForm.timerType" @change="onTimerTypeChange">
          <el-option label="固定日期" value="timeDate" />
          <el-option label="持续时间" value="timeDuration" />
          <el-option label="循环" value="timeCycle" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="timerForm.timerType" label="定时器值">
        <el-input v-model="timerForm.timerValue" clearable @change="updateTimerValue" />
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

const timerForm = ref({
  timerType: '' as 'timeDate' | 'timeDuration' | 'timeCycle' | '',
  timerValue: '',
});

const bpmnElement = shallowRef<any>(null);

const timerTypes = ['timeDate', 'timeDuration', 'timeCycle'] as const;

const getEventDefinition = () => {
  return bpmnElement.value?.businessObject?.eventDefinitions?.[0];
};

const resetForm = () => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;

  timerForm.value.timerType = '';
  timerForm.value.timerValue = '';

  for (const t of timerTypes) {
    if (eventDef[t]) {
      timerForm.value.timerType = t;
      timerForm.value.timerValue = eventDef[t].body || '';
      break;
    }
  }
};

const onTimerTypeChange = (newType: string) => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;

  // Clear all timer type child elements
  const updateProps: Record<string, any> = {};
  for (const t of timerTypes) {
    updateProps[t] = undefined;
  }

  // Create new FormalExpression for the selected type
  if (newType) {
    const formalExpression = window.bpmnInstances.moddle.create('bpmn:FormalExpression', {
      body: timerForm.value.timerValue || '',
    });
    updateProps[newType] = formalExpression;
  }

  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, updateProps);
};

const updateTimerValue = () => {
  const eventDef = getEventDefinition();
  if (!eventDef || !timerForm.value.timerType) return;

  const formalExpression = window.bpmnInstances.moddle.create('bpmn:FormalExpression', {
    body: timerForm.value.timerValue || '',
  });

  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    [timerForm.value.timerType]: formalExpression,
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
