<template>
  <div style="margin-top: 16px">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="升级引用">
        <div style="display: flex; align-items: center; gap: 8px">
          <el-select v-model="bindEscalationId" @change="updateEscalationRef" style="flex: 1">
            <el-option v-for="id in Object.keys(escalationMap)" :value="id" :label="escalationMap[id]" :key="id" />
          </el-select>
          <el-button size="small" type="primary" :icon="Plus" @click="dialogVisible = true" />
        </div>
      </el-form-item>
      <el-form-item label="升级代码" v-if="escalationCode">
        <el-input :model-value="escalationCode" disabled />
      </el-form-item>
    </el-form>

    <el-dialog v-model="dialogVisible" title="创建升级" width="400px" append-to-body destroy-on-close>
      <el-form :model="newForm" size="small" label-width="90px" @submit.prevent>
        <el-form-item label="升级ID"><el-input v-model="newForm.id" clearable /></el-form-item>
        <el-form-item label="升级名称"><el-input v-model="newForm.name" clearable /></el-form-item>
        <el-form-item label="升级代码"><el-input v-model="newForm.escalationCode" clearable /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="createEscalation">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Plus } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

interface Props { id?: string; type?: string; }
const props = defineProps<Props>();

const bindEscalationId = ref('-1');
const escalationMap = ref<Record<string, string>>({});
const escalationCode = ref('');
const dialogVisible = ref(false);
const newForm = ref<any>({});
const bpmnElement = shallowRef<any>(null);
let bpmnEscalationRefsMap: Record<string, any> = {};
let bpmnRootElements: any[] = [];

const getEventDefinition = () => bpmnElement.value?.businessObject?.eventDefinitions?.[0];

const initEscalations = () => {
  bpmnEscalationRefsMap = {};
  bpmnRootElements = window.bpmnInstances.modeler.getDefinitions().rootElements;
  const map: Record<string, string> = { '-1': '无' };
  bpmnRootElements.filter((el: any) => el.$type === 'bpmn:Escalation').forEach((e: any) => {
    bpmnEscalationRefsMap[e.id] = e;
    map[e.id] = e.name || e.id;
  });
  escalationMap.value = map;
};

const resetForm = () => {
  initEscalations();
  const eventDef = getEventDefinition();
  const ref = eventDef?.escalationRef;
  bindEscalationId.value = ref?.id || '-1';
  escalationCode.value = ref?.escalationCode || '';
};

const updateEscalationRef = (id: string) => {
  const eventDef = getEventDefinition();
  if (!eventDef) return;
  const ref = id === '-1' ? null : bpmnEscalationRefsMap[id];
  window.bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, eventDef, { escalationRef: ref });
  escalationCode.value = ref?.escalationCode || '';
};

const createEscalation = () => {
  if (escalationMap.value[newForm.value.id]) {
    ElMessage.error('该升级已存在，请修改 ID');
    return;
  }
  const esc = window.bpmnInstances.moddle.create('bpmn:Escalation', newForm.value);
  bpmnRootElements.push(esc);
  bpmnEscalationRefsMap[newForm.value.id] = esc;
  escalationMap.value = { ...escalationMap.value, [newForm.value.id]: newForm.value.name || newForm.value.id };
  dialogVisible.value = false;
};

watch(() => props.id, () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement;
  nextTick(() => resetForm());
}, { immediate: true });

onBeforeUnmount(() => { bpmnElement.value = null; });
</script>
