<template>
  <div style="margin-top: 16px">
    <el-form-item label="脚本格式">
      <el-input v-model="scriptTaskForm.scriptFormat" clearable @input="updateElementTask" @change="updateElementTask" />
    </el-form-item>
    <el-form-item label="脚本类型">
      <el-select v-model="scriptTaskForm.scriptType">
        <el-option label="内联脚本" value="inline" />
        <el-option label="外部资源" value="external" />
      </el-select>
    </el-form-item>
    <el-form-item label="脚本" v-show="scriptTaskForm.scriptType === 'inline'">
      <el-input
        v-model="scriptTaskForm.script"
        type="textarea"
        resize="vertical"
        :autosize="{ minRows: 2, maxRows: 4 }"
        clearable
        @input="updateElementTask"
        @change="updateElementTask"
      />
    </el-form-item>
    <el-form-item label="资源地址" v-show="scriptTaskForm.scriptType === 'external'">
      <el-input v-model="scriptTaskForm.resource" clearable @input="updateElementTask" @change="updateElementTask" />
    </el-form-item>
    <el-form-item label="结果变量">
      <el-input v-model="scriptTaskForm.resultVariable" clearable @input="updateElementTask" @change="updateElementTask" />
    </el-form-item>
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

// 响应式数据
const defaultTaskForm = ref({
  scriptFormat: '',
  script: '',
  resource: '',
  resultVariable: ''
});

const scriptTaskForm = ref<any>({});
const bpmnElement = shallowRef<any>(null);

// 重置任务表单
const resetTaskForm = () => {
  for (const key in defaultTaskForm.value) {
    const value = bpmnElement.value?.businessObject[key] || defaultTaskForm.value[key as keyof typeof defaultTaskForm.value];
    scriptTaskForm.value[key] = value;
  }
  scriptTaskForm.value.scriptType = scriptTaskForm.value.script ? 'inline' : 'external';
};

// 更新元素任务配置
const updateElementTask = () => {
  const taskAttr: any = Object.create(null);
  taskAttr.scriptFormat = scriptTaskForm.value.scriptFormat || null;
  taskAttr.resultVariable = scriptTaskForm.value.resultVariable || null;
  
  if (scriptTaskForm.value.scriptType === 'inline') {
    taskAttr.script = scriptTaskForm.value.script || null;
    taskAttr.resource = null;
  } else {
    taskAttr.resource = scriptTaskForm.value.resource || null;
    taskAttr.script = null;
  }
  
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, taskAttr);
};

// 监听 id 变化
watch(
  () => props.id,
  () => {
    bpmnElement.value = window.bpmnInstances.bpmnElement;
    nextTick(() => resetTaskForm());
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  bpmnElement.value = null;
});
</script>
