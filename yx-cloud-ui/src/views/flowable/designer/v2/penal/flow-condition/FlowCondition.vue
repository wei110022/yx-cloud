<template>
  <div class="panel-tab__content">
    <el-form :model="flowConditionForm" label-width="90px" size="small" @submit.prevent>
      <el-form-item label="流转类型">
        <el-select v-model="flowConditionForm.type" @change="updateFlowType">
          <el-option label="普通流转路径" value="normal" />
          <el-option label="默认流转路径" value="default" />
          <el-option label="条件流转路径" value="condition" />
        </el-select>
      </el-form-item>
      <el-form-item label="条件格式" v-if="flowConditionForm.type === 'condition'" key="condition">
        <el-select v-model="flowConditionForm.conditionType">
          <el-option label="表达式" value="expression" />
          <el-option label="脚本" value="script" />
        </el-select>
      </el-form-item>
      <el-form-item label="表达式" v-if="flowConditionForm.conditionType && flowConditionForm.conditionType === 'expression'" key="express">
        <el-input v-model="flowConditionForm.body" clearable @change="updateFlowCondition" />
      </el-form-item>
      <template v-if="flowConditionForm.conditionType && flowConditionForm.conditionType === 'script'">
        <el-form-item label="脚本语言" key="language">
          <el-input v-model="flowConditionForm.language" clearable @change="updateFlowCondition" />
        </el-form-item>
        <el-form-item label="脚本类型" key="scriptType">
          <el-select v-model="flowConditionForm.scriptType">
            <el-option label="内联脚本" value="inlineScript" />
            <el-option label="外部脚本" value="externalScript" />
          </el-select>
        </el-form-item>
        <el-form-item label="脚本" v-if="flowConditionForm.scriptType === 'inlineScript'" key="body">
          <el-input v-model="flowConditionForm.body" type="textarea" clearable @change="updateFlowCondition" />
        </el-form-item>
        <el-form-item label="资源地址" v-if="flowConditionForm.scriptType === 'externalScript'" key="resource">
          <el-input v-model="flowConditionForm.resource" clearable @change="updateFlowCondition" />
        </el-form-item>
      </template>
    </el-form>
  </div>
</template>

<script setup lang="ts">

interface Props {
  businessObject?: any;
  type?: string;
}

const props = withDefaults(defineProps<Props>(), {
  businessObject: null,
  type: ''
});

// Inject prefix（虽然这个组件暂时用不到）
const prefix = inject<string>('prefix', 'flowable');

// 响应式数据
const flowConditionForm = ref<any>({});
const bpmnElement = shallowRef<any>(null);
const bpmnElementSource = shallowRef<any>(null);
const bpmnElementSourceRef = shallowRef<any>(null);
const flowConditionRef = shallowRef<any>(null);

// 重置条件配置
const resetFlowCondition = () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement;
  bpmnElementSource.value = bpmnElement.value.source;
  bpmnElementSourceRef.value = bpmnElement.value.businessObject.sourceRef;
  
  if (bpmnElementSourceRef.value && bpmnElementSourceRef.value.default && bpmnElementSourceRef.value.default.id === bpmnElement.value.id) {
    // 默认
    flowConditionForm.value = { type: 'default' };
  } else if (!bpmnElement.value.businessObject.conditionExpression) {
    // 普通
    flowConditionForm.value = { type: 'normal' };
  } else {
    // 带条件
    const conditionExpression = bpmnElement.value.businessObject.conditionExpression;
    flowConditionForm.value = { ...conditionExpression, type: 'condition' };
    
    // resource 可直接标记是否是外部资源脚本
    if (flowConditionForm.value.resource) {
      flowConditionForm.value.conditionType = 'script';
      flowConditionForm.value.scriptType = 'externalScript';
      return;
    }
    if (conditionExpression.language) {
      flowConditionForm.value.conditionType = 'script';
      flowConditionForm.value.scriptType = 'inlineScript';
      return;
    }
    flowConditionForm.value.conditionType = 'expression';
  }
};

// 更新流转类型
const updateFlowType = (flowType: string) => {
  // 正常条件类
  if (flowType === 'condition') {
    flowConditionRef.value = window.bpmnInstances.moddle.create('bpmn:FormalExpression');
    window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
      conditionExpression: flowConditionRef.value
    });
    return;
  }
  
  // 默认路径
  if (flowType === 'default') {
    window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
      conditionExpression: null
    });
    window.bpmnInstances.modeling.updateProperties(bpmnElementSource.value, {
      default: bpmnElement.value
    });
    return;
  }
  
  // 正常路径，如果来源节点的默认路径是当前连线时，清除父元素的默认路径配置
  if (bpmnElementSourceRef.value.default && bpmnElementSourceRef.value.default.id === bpmnElement.value.id) {
    window.bpmnInstances.modeling.updateProperties(bpmnElementSource.value, {
      default: null
    });
  }
  
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    conditionExpression: null
  });
};

// 更新条件表达式
const updateFlowCondition = () => {
  const { conditionType, scriptType, body, resource, language } = flowConditionForm.value;
  let condition: any;
  
  if (conditionType === 'expression') {
    condition = window.bpmnInstances.moddle.create('bpmn:FormalExpression', { body });
  } else {
    if (scriptType === 'inlineScript') {
      condition = window.bpmnInstances.moddle.create('bpmn:FormalExpression', { body, language });
      flowConditionForm.value.resource = '';
    } else {
      flowConditionForm.value.body = '';
      condition = window.bpmnInstances.moddle.create('bpmn:FormalExpression', { resource, language });
    }
  }
  
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, { conditionExpression: condition });
};

// 监听 businessObject 变化
watch(
  () => props.businessObject,
  () => {
    nextTick(() => resetFlowCondition());
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  bpmnElement.value = null;
  bpmnElementSource.value = null;
  bpmnElementSourceRef.value = null;
});
</script>

<style scoped lang="scss">
.panel-tab__content {
  padding: 16px 0;
}
</style>
