<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="异步延续">
        <el-checkbox v-model="taskConfigForm.asyncBefore" label="异步前" @change="changeTaskAsync" />
        <el-checkbox v-model="taskConfigForm.asyncAfter" label="异步后" @change="changeTaskAsync" />
        <el-checkbox v-model="taskConfigForm.exclusive" v-if="taskConfigForm.asyncAfter || taskConfigForm.asyncBefore" label="排除" @change="changeTaskAsync" />
      </el-form-item>
      <component :is="currentTaskComponent" v-bind="$props" :task-type="taskType" />
    </el-form>
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string;
  type?: string;
  taskType?: boolean;
}

const props = defineProps<Props>();

// 动态导入子组件
const UserTask = defineAsyncComponent(() => import('./task-components/UserTask.vue'));
const ScriptTask = defineAsyncComponent(() => import('./task-components/ScriptTask.vue'));
const ReceiveTask = defineAsyncComponent(() => import('./task-components/ReceiveTask.vue'));
const ServiceTask = defineAsyncComponent(() => import('./task-components/ServiceTask.vue'));
const SendTask = defineAsyncComponent(() => import('./task-components/SendTask.vue'));
const BusinessRuleTask = defineAsyncComponent(() => import('./task-components/BusinessRuleTask.vue'));
const ManualTask = defineAsyncComponent(() => import('./task-components/ManualTask.vue'));

// 响应式数据
const taskConfigForm = ref({
  asyncAfter: false,
  asyncBefore: false,
  exclusive: false
});

const bpmnElement = shallowRef<any>(null);

const installedComponent: Record<string, any> = {
  UserTask,
  ScriptTask,
  ReceiveTask,
  ServiceTask,
  SendTask,
  BusinessRuleTask,
  ManualTask
};

// 当前任务组件
const currentTaskComponent = computed(() => {
  return installedComponent[props.type || ''] || null;
});

// 更新异步配置
const changeTaskAsync = () => {
  if (!taskConfigForm.value.asyncBefore && !taskConfigForm.value.asyncAfter) {
    taskConfigForm.value.exclusive = false;
  }
  window.bpmnInstances.modeling.updateProperties(window.bpmnInstances.bpmnElement, {
    ...taskConfigForm.value
  });
};

// 监听 id 变化
watch(
  () => props.id,
  () => {
    bpmnElement.value = window.bpmnInstances.bpmnElement;
    taskConfigForm.value.asyncBefore = bpmnElement.value?.businessObject?.asyncBefore;
    taskConfigForm.value.asyncAfter = bpmnElement.value?.businessObject?.asyncAfter;
    taskConfigForm.value.exclusive = bpmnElement.value?.businessObject?.exclusive;
  },
  { immediate: true }
);
</script>

<style scoped lang="scss">
.panel-tab__content {
  padding: 16px 0;
}
</style>
