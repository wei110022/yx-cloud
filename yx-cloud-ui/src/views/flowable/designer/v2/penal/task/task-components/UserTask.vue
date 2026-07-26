<template>
  <div style="margin-top: 16px">
    <el-tabs
      tab-position="left"
      style="min-height: 200px; height: auto"
      v-model="userTaskForm.usertype"
      :before-leave="beforeLeave"
    >
      <el-tab-pane label="身份存储" name="idm" :disabled="isMultiInstance">
        <el-form-item label="分配类型" label-width="90px">
          <el-select v-model="userTaskForm.userDistribution" placeholder="请选择分配类型" @change="onDistributionChange">
            <el-option label="分配给流程发起人" value="initiator" />
            <el-option label="分配给指定人员" value="user" />
          </el-select>
        </el-form-item>
        <div v-if="userTaskForm.userDistribution === 'user'">
          <el-form-item label="处理用户" style="margin-top: 10px">
            <div class="form-input" @click="btnClick('assignee')">
              <el-tag v-for="tag in userTaskForm.assignee" :key="tag" closable :hit="true" size="small" @close="handleClose(tag, 'assignee')">{{ getDisplayName(tag) }}</el-tag>
            </div>
          </el-form-item>
          <el-form-item label="候选用户">
            <div class="form-input" @click="btnClick('candidateUsers')">
              <el-tag v-for="tag in userTaskForm.candidateUsers" :key="tag" closable :hit="true" size="small" @close="handleClose(tag, 'candidateUsers')">{{ getDisplayName(tag) }}</el-tag>
            </div>
          </el-form-item>
          <el-form-item label="候选分组" style="margin-bottom: 10px">
            <div class="form-input" @click="btnClick('candidateGroups')">
              <el-tag v-for="tag in userTaskForm.candidateGroups" :key="tag" closable :hit="true" size="small" :type="groupTagType(tag)" @close="handleClose(tag, 'candidateGroups')">{{ groupTagPrefix(tag) }}{{ getDisplayName(tag) }}</el-tag>
            </div>
          </el-form-item>
        </div>
      </el-tab-pane>
      <el-tab-pane label="固定值" name="static">
        <el-form-item label="处理用户">
          <el-input v-model="staticAssignee" placeholder="请输入处理用户" clearable @change="onStaticAssigneeChange" />
        </el-form-item>
        <el-form-item label="候选用户">
          <ButtonTag :getdynamicTags="userTaskForm.candidateUsers" @getCandidateUsers="onCandidateUsersChange" />
        </el-form-item>
        <el-form-item label="候选分组">
          <ButtonTag :getdynamicTags="userTaskForm.candidateGroups" @getCandidateUsers="onStaticGroupsChange" />
        </el-form-item>
      </el-tab-pane>
    </el-tabs>
    <!-- 公共字段 -->
    <el-form-item label="到期时间" label-width="90px" style="margin-top: 8px">
      <el-date-picker v-model="userTaskForm.dueDate" type="date" clearable @change="updateProp('dueDate')" placeholder="选择日期" />
    </el-form-item>
    <el-form-item label="跟踪时间" label-width="90px">
      <el-date-picker v-model="userTaskForm.followUpDate" type="date" clearable @change="updateProp('followUpDate')" placeholder="选择日期" />
    </el-form-item>
    <el-form-item label="优先级" label-width="90px">
      <el-input-number v-model="userTaskForm.priority" clearable @change="updateProp('priority')" />
    </el-form-item>

    <UserSelectDialog v-model:visible="userDialogVisible" :selected="userDialogSelected" :multiple="userDialogMultiple" @confirm="onUserDialogConfirm" />
    <GroupSelectDialog v-model:visible="groupDialogVisible" :selected="userTaskForm.candidateGroups" @confirm="onGroupDialogConfirm" />
  </div>
</template>

<script setup lang="ts">
import UserSelectDialog from '../../dialog-table/UserSelectDialog.vue';
import GroupSelectDialog from '../../dialog-table/GroupSelectDialog.vue';
import ButtonTag from '../../el-button-tag/ButtonTag.vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { getDisplayName, resolveUserNames, resolveGroupNames, groupTagType, groupTagPrefix } from '../../useOrgData';

interface Props { id?: string; type?: string; taskType?: boolean; }
const props = defineProps<Props>();

const userTaskForm = ref<any>({
  usertype: 'idm',
  userDistribution: undefined,
  assignee: [],
  candidateUsers: [],
  candidateGroups: [],
  dueDate: undefined,
  followUpDate: undefined,
  priority: undefined,
});

const bpmnElement = shallowRef<any>(null);
const userDialogVisible = ref(false);
const userDialogSelected = ref<string[]>([]);
const userDialogMultiple = ref(true);
const userDialogField = ref('');
const groupDialogVisible = ref(false);

// 固定值 tab 的输入框绑定
const staticAssignee = ref('');
const staticGroups = ref('');

// ===== 多实例检测 =====
const isMultiInstance = computed(() => {
  if (!bpmnElement.value?.businessObject) return false;
  const lc = bpmnElement.value.businessObject.loopCharacteristics;
  return !!lc && (lc.$type === 'bpmn:MultiInstanceLoopCharacteristics' || lc.$type === 'bpmn:StandardLoopCharacteristics');
});

// ===== 读取 =====
const resetTaskForm = async () => {
  if (!bpmnElement.value?.businessObject) return;
  const bo = bpmnElement.value.businessObject;

  const assigneeArr = bo.assignee ? bo.assignee.split(',') : [];
  const candidateUsersArr = bo.candidateUsers ? bo.candidateUsers.split(',') : [];
  const candidateGroupsArr = bo.candidateGroups ? bo.candidateGroups.split(',') : [];

  userTaskForm.value.assignee = assigneeArr;
  userTaskForm.value.candidateUsers = candidateUsersArr;
  userTaskForm.value.candidateGroups = candidateGroupsArr;
  userTaskForm.value.dueDate = bo.dueDate || undefined;
  userTaskForm.value.followUpDate = bo.followUpDate || undefined;
  userTaskForm.value.priority = bo.priority || undefined;

  const extMap = readExtMap(bo);
  userTaskForm.value.usertype = extMap['usertype'] || 'idm';
  userTaskForm.value.userDistribution = extMap['userDistribution'] || (bo.assignee || bo.candidateUsers || bo.candidateGroups ? 'user' : undefined);

  // 按需解析名称
  const allUsers = [...assigneeArr, ...candidateUsersArr].filter(Boolean);
  if (allUsers.length) await resolveUserNames(allUsers);
  if (candidateGroupsArr.length) await resolveGroupNames(candidateGroupsArr);
  userTaskForm.value = { ...userTaskForm.value };

  // 同步固定值输入框
  staticAssignee.value = userTaskForm.value.assignee?.join(',') || '';
  staticGroups.value = userTaskForm.value.candidateGroups?.join(',') || '';

  // 多实例时自动切到固定值
  if (isMultiInstance.value && userTaskForm.value.usertype === 'idm') {
    ElMessage.warning('当前节点已开启多实例，人员分配仅支持"固定值"方式');
    clearAllAssignment();
    userTaskForm.value.usertype = 'static';
    saveExtAttr('usertype', 'static');
    saveExtAttr('userDistribution', undefined);
  }
};

/** 从 extensionElements 读取 flowable:xxx 的 body 值 */
const readExtMap = (bo: any): Record<string, string> => {
  const map: Record<string, string> = {};
  const values = bo.extensionElements?.values || [];
  values.forEach((item: any) => {
    if (!item.$type) return;
    const key = item.$type.split(':')[1];
    const val = item.body ?? item.$body ?? item.text;
    if (key && val != null) map[key] = String(val);
  });
  return map;
};

// ===== 清空所有人员分配 =====
const clearAllAssignment = () => {
  userTaskForm.value.assignee = [];
  userTaskForm.value.candidateUsers = [];
  userTaskForm.value.candidateGroups = [];
  userTaskForm.value.userDistribution = undefined;
  updateProp('assignee');
  updateProp('candidateUsers');
  updateProp('candidateGroups');
};

// ===== 写入标准属性 =====
const updateProp = (key: string) => {
  if (!bpmnElement.value) return;
  const val = userTaskForm.value[key];
  const attr: any = {};
  if (key === 'assignee' || key === 'candidateUsers' || key === 'candidateGroups') {
    attr[key] = val && val.length ? val.join(',') : null;
  } else {
    attr[key] = val || null;
  }
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, attr);
};

// ===== 写入自定义扩展属性 =====
const saveExtAttr = (key: string, value: any) => {
  if (!bpmnElement.value) return;
  const bo = bpmnElement.value.businessObject;
  let ext = bo.get('extensionElements');
  if (!ext) {
    ext = window.bpmnInstances.moddle.create('bpmn:ExtensionElements', { values: [] });
  }
  if (!ext.values) ext.values = [];
  ext.values = ext.values.filter((item: any) => {
    const t = item.$type?.split(':')[1];
    return t !== key;
  });
  if (value != null && value !== '') {
    const strVal = String(value);
    try {
      const el = window.bpmnInstances.moddle.createAny(`flowable:${key}`, 'http://flowable.org/bpmn', { $body: strVal });
      el.body = strVal;
      ext.values.push(el);
    } catch (e) {
      console.warn(`[UserTask] createAny failed for flowable:${key}`, e);
    }
  }
  window.bpmnInstances.modeling.updateProperties(bpmnElement.value, { extensionElements: ext });
};

// ===== Tab 切换 =====
const beforeLeave = (newTab: string, oldTab: string): Promise<boolean> | boolean => {
  // 切到身份存储时，检查多实例是否开启
  if (newTab === 'idm' && isMultiInstance.value) {
    ElMessage.warning('当前节点已开启多实例，无法切换到"身份存储"，请先在多实例中选择"无"');
    return false;
  }

  const hasContent = !!(
    (userTaskForm.value.assignee && userTaskForm.value.assignee.length) ||
    (userTaskForm.value.candidateUsers && userTaskForm.value.candidateUsers.length) ||
    (userTaskForm.value.candidateGroups && userTaskForm.value.candidateGroups.length)
  );

  if (!hasContent) {
    nextTick(() => {
      saveExtAttr('usertype', newTab);
      saveExtAttr('userDistribution', undefined);
    });
    return true;
  }

  return ElMessageBox.confirm('切换将清除已选择的人员信息，是否继续？', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => {
    clearAllAssignment();
    saveExtAttr('usertype', newTab);
    saveExtAttr('userDistribution', undefined);
    return true;
  }).catch(() => false);
};

// ===== 分配类型切换 =====
const onDistributionChange = (val: string) => {
  // 清除人员数据但保留分配类型
  userTaskForm.value.assignee = [];
  userTaskForm.value.candidateUsers = [];
  userTaskForm.value.candidateGroups = [];
  updateProp('assignee');
  updateProp('candidateUsers');
  updateProp('candidateGroups');
  saveExtAttr('userDistribution', val);
};

// ===== 人员操作 =====
const handleClose = (tag: string, field: string) => {
  const arr = [...(userTaskForm.value[field] || [])];
  arr.splice(arr.indexOf(tag), 1);
  userTaskForm.value[field] = arr;
  updateProp(field);
};

const btnClick = (field: string) => {
  if (field === 'candidateGroups') {
    groupDialogVisible.value = true;
  } else {
    userDialogField.value = field;
    userDialogSelected.value = userTaskForm.value[field] || [];
    userDialogMultiple.value = field !== 'assignee';
    userDialogVisible.value = true;
  }
};

const onUserDialogConfirm = (users: string[]) => {
  const field = userDialogField.value;
  userTaskForm.value[field] = users;
  updateProp(field);
};

const onGroupDialogConfirm = (groups: string[]) => {
  userTaskForm.value.candidateGroups = groups;
  updateProp('candidateGroups');
};

// ===== 固定值 tab 的输入回调 =====
const onStaticAssigneeChange = (val: string) => {
  userTaskForm.value.assignee = val ? [val] : [];
  updateProp('assignee');
};

const onCandidateUsersChange = (tags: string[]) => {
  userTaskForm.value.candidateUsers = tags;
  updateProp('candidateUsers');
};

const onStaticGroupsChange = (tags: string[]) => {
  userTaskForm.value.candidateGroups = tags;
  updateProp('candidateGroups');
};

// ===== 生命周期 =====
const onElementChanged = ({ element }: any) => {
  if (element && element.id === bpmnElement.value?.id) {
    // 重新读取 businessObject 上的 usertype，同步 tab 和表单
    const bo = element.businessObject;
    const extMap = readExtMap(bo);
    const savedType = extMap['usertype'] || 'idm';
    if (savedType !== userTaskForm.value.usertype) {
      // 多实例组件切换后触发：同步 tab 并清空表单
      userTaskForm.value.usertype = savedType;
      userTaskForm.value.assignee = bo.assignee ? bo.assignee.split(',') : [];
      userTaskForm.value.candidateUsers = bo.candidateUsers ? bo.candidateUsers.split(',') : [];
      userTaskForm.value.candidateGroups = bo.candidateGroups ? bo.candidateGroups.split(',') : [];
      userTaskForm.value.userDistribution = extMap['userDistribution'] || undefined;
      staticAssignee.value = userTaskForm.value.assignee?.join(',') || '';
      userTaskForm.value = { ...userTaskForm.value };
    }
  }
};

watch(() => props.id, () => {
  bpmnElement.value = window.bpmnInstances.bpmnElement;
  window.bpmnInstances.modeler.off('element.changed', onElementChanged);
  window.bpmnInstances.modeler.on('element.changed', onElementChanged);
  nextTick(() => resetTaskForm());
}, { immediate: true });

onBeforeUnmount(() => {
  window.bpmnInstances?.modeler?.off('element.changed', onElementChanged);
  bpmnElement.value = null;
});
</script>

<style scoped lang="scss">
.form-input {
  width: 100%; min-height: 28px; border: 1px dashed var(--el-border-color, #e8e8e8);
  border-radius: 5px; cursor: pointer; padding: 2px;
  &:hover { background: var(--el-fill-color-light, #faf9f9); border-color: var(--el-color-primary, #1890ff); }
  .el-tag { margin: 1px 2px; }
}
</style>