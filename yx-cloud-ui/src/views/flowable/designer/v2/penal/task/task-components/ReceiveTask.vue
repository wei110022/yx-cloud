<template>
  <div style="margin-top: 16px">
    <el-form-item label="消息实例">
      <MessageRefSelect v-model="bindMessageId" @change="onMessageChange" />
    </el-form-item>
  </div>
</template>

<script setup lang="ts">
import MessageRefSelect from '../../ref-select/MessageRefSelect.vue';

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const bindMessageId = ref('');
const bpmnElement = shallowRef<any>(null);

const getBindMessage = () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement;
  bindMessageId.value = bpmnElement.value.businessObject?.messageRef?.id || '-1';
};

const onMessageChange = (messageRef: any) => {
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    messageRef: messageRef,
  });
};

watch(
  () => props.id,
  () => {
    nextTick(() => getBindMessage());
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  bpmnElement.value = null;
});
</script>
