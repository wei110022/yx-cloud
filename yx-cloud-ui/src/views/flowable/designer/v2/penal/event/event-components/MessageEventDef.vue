<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="消息引用">
        <MessageRefSelect v-model="bindMessageId" @change="onMessageChange" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import MessageRefSelect from '../../ref-select/MessageRefSelect.vue';

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const bindMessageId = ref('-1');
const bpmnElement = shallowRef<any>(null);

const getEventDefinition = () => {
  return bpmnElement.value?.businessObject?.eventDefinitions?.[0];
};

const resetForm = () => {
  const eventDef = getEventDefinition();
  bindMessageId.value = eventDef?.messageRef?.id || '-1';
};

const onMessageChange = (messageRef: any) => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
    messageRef: messageRef,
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
