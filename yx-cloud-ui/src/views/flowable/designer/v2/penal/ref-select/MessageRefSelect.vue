<template>
  <div>
    <div style="display: flex; align-items: center; justify-content: space-between; flex-wrap: nowrap">
      <el-select :model-value="modelValue" @change="onSelectChange">
        <el-option v-for="id in Object.keys(messageMap)" :value="id" :label="messageMap[id]" :key="id" />
      </el-select>
      <el-button size="small" type="primary" style="margin-left: 8px" @click="openMessageModel">
        <el-icon><Plus /></el-icon>
      </el-button>
    </div>
    <el-dialog v-model="messageModelVisible" :close-on-click-modal="false" title="创建新消息" width="400px" append-to-body destroy-on-close>
      <el-form :model="newMessageForm" size="small" label-width="90px" @submit.prevent>
        <el-form-item label="消息 ID">
          <el-input v-model="newMessageForm.id" clearable />
        </el-form-item>
        <el-form-item label="消息名称">
          <el-input v-model="newMessageForm.name" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" type="primary" @click="createNewMessage">确 定</el-button>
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
  (e: 'change', messageRef: any): void;
}>();

const newMessageForm = ref<any>({});
const messageMap = ref<Record<string, string>>({});
const messageModelVisible = ref(false);
const bpmnMessageRefsMap = ref<Record<string, any>>({});
const bpmnRootElements = ref<any[]>([]);

const initRootElements = () => {
  bpmnMessageRefsMap.value = Object.create(null);
  messageMap.value = {};
  bpmnRootElements.value = window.bpmnInstances.modeler.getDefinitions().rootElements;
  bpmnRootElements.value
    .filter((el: any) => el.$type === 'bpmn:Message')
    .forEach((m: any) => {
      bpmnMessageRefsMap.value[m.id] = m;
      messageMap.value[m.id] = m.name;
    });
  messageMap.value['-1'] = '无';
};

initRootElements();

const openMessageModel = () => {
  messageModelVisible.value = true;
  newMessageForm.value = {};
};

const createNewMessage = () => {
  if (messageMap.value[newMessageForm.value.id]) {
    ElMessage.error('该消息已存在，请修改 id 后重新保存');
    return;
  }
  const newMessage = window.bpmnInstances.moddle.create('bpmn:Message', newMessageForm.value);
  bpmnRootElements.value.push(newMessage);
  messageMap.value[newMessageForm.value.id] = newMessageForm.value.name;
  bpmnMessageRefsMap.value[newMessageForm.value.id] = newMessage;
  messageModelVisible.value = false;
};

const onSelectChange = (messageId: string) => {
  emit('update:modelValue', messageId);
  if (messageId === '-1') {
    emit('change', null);
  } else {
    emit('change', bpmnMessageRefsMap.value[messageId]);
  }
};
</script>
