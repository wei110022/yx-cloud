<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="错误引用">
        <div style="display: flex; align-items: center; justify-content: space-between; flex-wrap: nowrap">
          <el-select v-model="errorForm.errorRefId" @change="onErrorChange">
            <el-option v-for="id in Object.keys(errorMap)" :value="id" :label="errorMap[id]" :key="id" />
          </el-select>
          <el-button size="small" type="primary" style="margin-left: 8px" @click="openErrorDialog">
            <el-icon><Plus /></el-icon>
          </el-button>
        </div>
      </el-form-item>
      <el-form-item v-if="errorForm.errorCode" label="错误代码">
        <el-input :model-value="errorForm.errorCode" disabled />
      </el-form-item>
    </el-form>

    <el-dialog v-model="errorDialogVisible" :close-on-click-modal="false" title="创建新错误" width="400px" append-to-body destroy-on-close>
      <el-form :model="newErrorForm" size="small" label-width="90px" @submit.prevent>
        <el-form-item label="错误 ID">
          <el-input v-model="newErrorForm.id" clearable />
        </el-form-item>
        <el-form-item label="错误名称">
          <el-input v-model="newErrorForm.name" clearable />
        </el-form-item>
        <el-form-item label="错误代码">
          <el-input v-model="newErrorForm.errorCode" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" type="primary" @click="createNewError">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Plus } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const errorForm = ref({
  errorRefId: '-1',
  errorCode: '',
});

const newErrorForm = ref<any>({});
const errorDialogVisible = ref(false);
const errorMap = ref<Record<string, string>>({});
const bpmnErrorRefsMap = ref<Record<string, any>>({});
const bpmnRootElements = ref<any[]>([]);
const bpmnElement = shallowRef<any>(null);

const getEventDefinition = () => {
  return bpmnElement.value?.businessObject?.eventDefinitions?.[0];
};

const initRootElements = () => {
  bpmnErrorRefsMap.value = Object.create(null);
  errorMap.value = {};
  bpmnRootElements.value = window.bpmnInstances.modeler.getDefinitions().rootElements;
  bpmnRootElements.value
    .filter((el: any) => el.$type === 'bpmn:Error')
    .forEach((e: any) => {
      bpmnErrorRefsMap.value[e.id] = e;
      errorMap.value[e.id] = e.name;
    });
  errorMap.value['-1'] = '无';
};

const resetForm = () => {
  initRootElements();
  const eventDef = getEventDefinition();
  const errorRef = eventDef?.errorRef;
  if (errorRef) {
    errorForm.value.errorRefId = errorRef.id;
    errorForm.value.errorCode = errorRef.errorCode || '';
  } else {
    errorForm.value.errorRefId = '-1';
    errorForm.value.errorCode = '';
  }
};

const onErrorChange = (errorId: string) => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;

  if (errorId === '-1') {
    errorForm.value.errorCode = '';
    window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
      errorRef: null,
    });
  } else {
    const errorObj = bpmnErrorRefsMap.value[errorId];
    errorForm.value.errorCode = errorObj?.errorCode || '';
    window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, {
      errorRef: errorObj,
    });
  }
};

const openErrorDialog = () => {
  errorDialogVisible.value = true;
  newErrorForm.value = {};
};

const createNewError = () => {
  if (errorMap.value[newErrorForm.value.id]) {
    ElMessage.error('该错误已存在，请修改 id 后重新保存');
    return;
  }
  const newError = window.bpmnInstances.moddle.create('bpmn:Error', newErrorForm.value);
  bpmnRootElements.value.push(newError);
  errorMap.value[newErrorForm.value.id] = newErrorForm.value.name;
  bpmnErrorRefsMap.value[newErrorForm.value.id] = newError;
  errorDialogVisible.value = false;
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
