<template>
  <div class="panel-tab__content">
    <div class="panel-tab__content--title">
      <span><el-icon><IconMenu /></el-icon>消息列表</span>
      <el-button size="small" type="primary" :icon="Plus" @click="openModel('message')">创建新消息</el-button>
    </div>
    <el-table :data="messageList" size="small" border>
      <el-table-column type="index" label="序号" width="60px" />
      <el-table-column label="消息 ID" prop="id" max-width="300px" show-overflow-tooltip />
      <el-table-column label="消息名称" prop="name" max-width="300px" show-overflow-tooltip />
    </el-table>
    <div class="panel-tab__content--title" style="padding-top: 8px; margin-top: 8px; border-top: 1px solid #eeeeee">
      <span><el-icon><IconMenu /></el-icon>信号列表</span>
      <el-button size="small" type="primary" :icon="Plus" @click="openModel('signal')">创建新信号</el-button>
    </div>
    <el-table :data="signalList" size="small" border>
      <el-table-column type="index" label="序号" width="60px" />
      <el-table-column label="信号 ID" prop="id" max-width="300px" show-overflow-tooltip />
      <el-table-column label="信号名称" prop="name" max-width="300px" show-overflow-tooltip />
    </el-table>

    <el-dialog v-model="modelVisible" :title="modelConfig.title" :close-on-click-modal="false" width="400px" append-to-body destroy-on-close>
      <el-form :model="modelObjectForm" size="small" label-width="90px" @submit.prevent>
        <el-form-item :label="modelConfig.idLabel">
          <el-input v-model="modelObjectForm.id" clearable />
        </el-form-item>
        <el-form-item :label="modelConfig.nameLabel">
          <el-input v-model="modelObjectForm.name" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="modelVisible = false">取 消</el-button>
        <el-button size="small" type="primary" @click="addNewObject">保 存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Plus, Menu as IconMenu } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

const signalList = ref<any[]>([]);
const messageList = ref<any[]>([]);
const modelVisible = ref<boolean>(false);
const modelType = ref<string>('');
const modelObjectForm = ref<any>({});
const rootElements = ref<any[]>([]);
const messageIdMap = ref<Record<string, boolean>>({});
const signalIdMap = ref<Record<string, boolean>>({});

const modelConfig = computed(() => {
  if (modelType.value === 'message') {
    return { title: '创建消息', idLabel: '消息 ID', nameLabel: '消息名称' };
  } else {
    return { title: '创建信号', idLabel: '信号 ID', nameLabel: '信号名称' };
  }
});

onMounted(() => {
  initDataList();
});

const initDataList = () => {
  rootElements.value = (window as any).bpmnInstances.modeler.getDefinitions().rootElements;
  messageIdMap.value = {};
  signalIdMap.value = {};
  messageList.value = [];
  signalList.value = [];
  rootElements.value.forEach((el: any) => {
    if (el.$type === 'bpmn:Message') {
      messageIdMap.value[el.id] = true;
      messageList.value.push({ ...el });
    }
    if (el.$type === 'bpmn:Signal') {
      signalIdMap.value[el.id] = true;
      signalList.value.push({ ...el });
    }
  });
};

const openModel = (type: string) => {
  modelType.value = type;
  modelObjectForm.value = {};
  modelVisible.value = true;
};

const addNewObject = () => {
  if (modelType.value === 'message') {
    if (messageIdMap.value[modelObjectForm.value.id]) {
      return ElMessage.error('该消息已存在，请修改 id 后重新保存');
    }
    const messageRef = (window as any).bpmnInstances.moddle.create('bpmn:Message', modelObjectForm.value);
    rootElements.value.push(messageRef);
  } else {
    if (signalIdMap.value[modelObjectForm.value.id]) {
      return ElMessage.error('该信号已存在，请修改 id 后重新保存');
    }
    const signalRef = (window as any).bpmnInstances.moddle.create('bpmn:Signal', modelObjectForm.value);
    rootElements.value.push(signalRef);
  }
  modelVisible.value = false;
  initDataList();
};
</script>
