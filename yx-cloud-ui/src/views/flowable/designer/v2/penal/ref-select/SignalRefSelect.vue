<template>
  <div>
    <div style="display: flex; align-items: center; justify-content: space-between; flex-wrap: nowrap">
      <el-select :model-value="modelValue" @change="onSelectChange">
        <el-option v-for="id in Object.keys(signalMap)" :value="id" :label="signalMap[id]" :key="id" />
      </el-select>
      <el-button size="small" type="primary" style="margin-left: 8px" @click="openSignalModel">
        <el-icon><Plus /></el-icon>
      </el-button>
    </div>
    <el-dialog v-model="signalModelVisible" :close-on-click-modal="false" title="创建新信号" width="400px" append-to-body destroy-on-close>
      <el-form :model="newSignalForm" size="small" label-width="90px" @submit.prevent>
        <el-form-item label="信号 ID">
          <el-input v-model="newSignalForm.id" clearable />
        </el-form-item>
        <el-form-item label="信号名称">
          <el-input v-model="newSignalForm.name" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" type="primary" @click="createNewSignal">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Plus } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

interface Props {
  modelValue?: string;
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '-1',
});

const emit = defineEmits<{
  (e: 'update:modelValue', id: string): void;
  (e: 'change', signalRef: any): void;
}>();

const newSignalForm = ref<any>({});
const signalMap = ref<Record<string, string>>({});
const signalModelVisible = ref(false);
const bpmnSignalRefsMap = ref<Record<string, any>>({});
const bpmnRootElements = ref<any[]>([]);

const initRootElements = () => {
  bpmnSignalRefsMap.value = Object.create(null);
  signalMap.value = {};
  bpmnRootElements.value = window.bpmnInstances.modeler.getDefinitions().rootElements;
  bpmnRootElements.value
    .filter((el: any) => el.$type === 'bpmn:Signal')
    .forEach((s: any) => {
      bpmnSignalRefsMap.value[s.id] = s;
      signalMap.value[s.id] = s.name;
    });
  signalMap.value['-1'] = '无';
};

initRootElements();

const openSignalModel = () => {
  signalModelVisible.value = true;
  newSignalForm.value = {};
};

const createNewSignal = () => {
  if (signalMap.value[newSignalForm.value.id]) {
    ElMessage.error('该信号已存在，请修改 id 后重新保存');
    return;
  }
  const newSignal = window.bpmnInstances.moddle.create('bpmn:Signal', newSignalForm.value);
  bpmnRootElements.value.push(newSignal);
  signalMap.value[newSignalForm.value.id] = newSignalForm.value.name;
  bpmnSignalRefsMap.value[newSignalForm.value.id] = newSignal;
  signalModelVisible.value = false;
};

const onSelectChange = (signalId: string) => {
  emit('update:modelValue', signalId);
  if (signalId === '-1') {
    emit('change', null);
  } else {
    emit('change', bpmnSignalRefsMap.value[signalId]);
  }
};
</script>
