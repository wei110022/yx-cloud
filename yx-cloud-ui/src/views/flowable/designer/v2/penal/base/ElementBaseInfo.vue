<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="ID">
        <el-input
          v-model="elementBaseInfo.id"
          :disabled="idEditDisabled || elementBaseInfo.$type === 'bpmn:Process'"
          clearable
          @change="updateBaseInfo('id')"
        />
      </el-form-item>
      <el-form-item label="名称">
        <el-input v-model="elementBaseInfo.name" clearable @change="updateBaseInfo('name')" />
      </el-form-item>
      <!-- 开始事件：发起人 -->
      <el-form-item v-if="elementBaseInfo.$type === 'bpmn:StartEvent'" label="发起人">
        <el-input v-model="initiator" clearable @change="updateInitiator" placeholder="流程发起人变量名" />
      </el-form-item>
      <!--流程的基础属性-->
      <template v-if="elementBaseInfo.$type === 'bpmn:Process'">
        <el-form-item label="版本标签">
          <el-input v-model="elementBaseInfo.versionTag" clearable @change="updateBaseInfo('versionTag')" />
        </el-form-item>
        <el-form-item label="可执行">
          <el-switch v-model="elementBaseInfo.isExecutable" active-text="是" inactive-text="否" @change="updateBaseInfo('isExecutable')" />
        </el-form-item>
      </template>
      <el-form-item v-if="elementBaseInfo.$type === 'bpmn:SubProcess'" label="状态">
        <el-switch v-model="elementBaseInfo.isExpanded" active-text="展开" inactive-text="折叠" @change="updateBaseInfo('isExpanded')" />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">

interface Props {
  businessObject?: any;
  type?: string;
  idEditDisabled?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  businessObject: null,
  type: '',
  idEditDisabled: true
});

// 响应式数据
const elementBaseInfo = ref<any>({});
const initiator = ref('');
const bpmnElement = shallowRef<any>(null);

// 重置基础信息
const resetBaseInfo = () => {
  bpmnElement.value = window?.bpmnInstances?.bpmnElement || {};
  elementBaseInfo.value = JSON.parse(JSON.stringify(bpmnElement.value.businessObject));
  
  if (elementBaseInfo.value && elementBaseInfo.value.$type === 'bpmn:SubProcess') {
    elementBaseInfo.value.isExpanded = elementBaseInfo.value.di?.isExpanded;
  }

  // 读取 flowable:initiator
  if (elementBaseInfo.value?.$type === 'bpmn:StartEvent') {
    const bo = bpmnElement.value.businessObject;
    initiator.value = bo?.['flowable:initiator'] || bo?.$attrs?.['flowable:initiator'] || '';
  }
};

// 更新基础信息
const updateBaseInfo = (key: string) => {
  if (key === 'id') {
    window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
      id: elementBaseInfo.value[key],
      di: { id: `${elementBaseInfo.value[key]}_di` }
    });
    return;
  }
  
  if (key === 'isExpanded') {
    window?.bpmnInstances?.modeling.toggleCollapse(bpmnElement.value);
    return;
  }
  
  const attrObj: any = Object.create(null);
  attrObj[key] = elementBaseInfo.value[key];
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, attrObj);
};

// 更新发起人
const updateInitiator = () => {
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    'flowable:initiator': initiator.value || null
  });
};

// 监听 businessObject 变化
watch(
  () => props.businessObject,
  (val) => {
    if (val) {
      nextTick(() => resetBaseInfo());
    }
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  bpmnElement.value = null;
});
</script>

<style scoped lang="scss">
.panel-tab__content {
  padding: 16px 0;
}
</style>
