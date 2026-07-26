<template>
  <div class="panel-tab__content">
    <div class="element-property input-property">
      <div class="element-property__label">元素文档</div>
      <div class="element-property__value">
        <el-input
          type="textarea"
          v-model="documentation"
          size="small"
          resize="vertical"
          :autosize="{ minRows: 2, maxRows: 4 }"
          @input="updateDocumentation"
          @blur="updateDocumentation"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string;
}

const props = defineProps<Props>();

const documentation = ref<string>('');
const bpmnElement = shallowRef<any>(null);

watch(
  () => props.id,
  (id) => {
    if (id && id.length) {
      nextTick(() => {
        const documentations = (window as any).bpmnInstances.bpmnElement.businessObject?.documentation;
        documentation.value = documentations && documentations.length ? documentations[0].text : '';
      });
    } else {
      documentation.value = '';
    }
  },
  { immediate: true }
);

const updateDocumentation = () => {
  if (!bpmnElement.value || bpmnElement.value.id !== props.id) {
    bpmnElement.value = (window as any).bpmnInstances.elementRegistry.get(props.id);
  }
  const documentationObj = (window as any).bpmnInstances.bpmnFactory.create('bpmn:Documentation', { text: documentation.value });
  (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    documentation: [documentationObj]
  });
};

onBeforeUnmount(() => {
  bpmnElement.value = null;
});
</script>
