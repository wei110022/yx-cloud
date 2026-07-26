<template>
  <el-dialog v-model="dialogVisible" title="选择用户" width="900px" :close-on-click-modal="false" append-to-body destroy-on-close>
    <div class="selected-tags" v-if="selectedUsers.length">
      <el-tag v-for="u in selectedUsers" :key="u.userName" closable size="small" @close="removeUser(u)">{{ u.nickName || u.userName }}</el-tag>
    </div>
    <div class="select-body">
      <div class="select-left">
        <el-input v-model="deptFilter" placeholder="搜索部门" size="small" clearable style="margin-bottom: 8px" />
        <el-tree ref="deptTreeRef" :data="deptTree" :props="{ label: 'label', children: 'children' }" :filter-node-method="filterDeptNode"
          default-expand-all highlight-current @node-click="onDeptClick" />
      </div>
      <div class="select-right">
        <el-input v-model="userQuery.userName" placeholder="搜索用户名/昵称" size="small" clearable @keyup.enter="loadUsers" style="margin-bottom: 8px">
          <template #append><el-button icon="Search" @click="loadUsers" /></template>
        </el-input>
        <el-table ref="tableRef" :data="userList" size="small" height="320" border @select="onSelect" @select-all="onSelectAll" @row-click="onRowClick" highlight-current-row>
          <el-table-column v-if="multiple" type="selection" width="45" />
          <el-table-column v-else label="" width="45" align="center" class-name="radio-col">
            <template #default="{ row }">
              <el-radio :model-value="selectedUsers.length ? selectedUsers[0].userName : ''" :value="row.userName" @change="onRadioSelect(row)" />
            </template>
          </el-table-column>
          <el-table-column prop="userName" label="用户名" width="100" />
          <el-table-column prop="nickName" label="昵称" width="100" />
          <el-table-column prop="dept.deptName" label="部门" min-width="100" />
          <el-table-column prop="phonenumber" label="手机号" width="120" />
        </el-table>
        <el-pagination small layout="total, prev, pager, next" :total="userTotal" :page-size="userQuery.pageSize"
          v-model:current-page="userQuery.pageNum" @current-change="loadUsers" style="margin-top: 8px; justify-content: flex-end" />
      </div>
    </div>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="onConfirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { listUser } from '@/api/system/user';
import { getDeptTree, getCache } from '../useOrgData';

interface Props { visible: boolean; selected?: string[]; multiple?: boolean; }
const props = withDefaults(defineProps<Props>(), { selected: () => [], multiple: true });
const emit = defineEmits<{ 'update:visible': [v: boolean]; 'confirm': [values: string[]] }>();

const dialogVisible = computed({ get: () => props.visible, set: v => emit('update:visible', v) });
const multiple = computed(() => props.multiple);
const deptTree = ref<any[]>([]);
const deptFilter = ref('');
const deptTreeRef = ref<any>(null);
const userList = ref<any[]>([]);
const userTotal = ref(0);
const userQuery = ref({ pageNum: 1, pageSize: 10, userName: '', deptId: undefined as any });
const selectedUsers = ref<any[]>([]);
const tableRef = ref<any>(null);

// 已选用户的 userName 集合（用于匹配表格行）
const selectedUserNames = computed(() => new Set(selectedUsers.value.map(u => u.userName)));

watch(deptFilter, val => deptTreeRef.value?.filter(val));
const filterDeptNode = (value: string, data: any) => !value || data.label.includes(value);

const loadUsers = async () => {
  const res = await listUser(userQuery.value);
  userList.value = res.rows || [];
  userTotal.value = res.total || 0;
  // 填充用户缓存
  const uc = getCache().user;
  userList.value.forEach((u: any) => uc.set(u.userName, u.nickName || u.userName));
  // 回显选中状态：用 userName 匹配
  nextTick(() => {
    userList.value.forEach(row => {
      tableRef.value?.toggleRowSelection(row, selectedUserNames.value.has(row.userName));
    });
  });
};

const onDeptClick = (data: any) => { userQuery.value.deptId = data.id; userQuery.value.pageNum = 1; loadUsers(); };

const onSelect = (_sel: any[], row: any) => {
  const idx = selectedUsers.value.findIndex(s => s.userName === row.userName);
  if (idx >= 0) {
    selectedUsers.value.splice(idx, 1);
  } else {
    if (!props.multiple) selectedUsers.value = [];
    selectedUsers.value.push(row);
  }
};

const onSelectAll = (selection: any[]) => {
  // 移除当前页所有用户
  const pageNames = new Set(userList.value.map(u => u.userName));
  selectedUsers.value = selectedUsers.value.filter(s => !pageNames.has(s.userName));
  // 加入当前选中的
  selectedUsers.value.push(...selection);
};

// 单选模式：radio 选中
const onRadioSelect = (row: any) => {
  selectedUsers.value = [row];
};

// 点击行触发选择（单选模式更友好）
const onRowClick = (row: any) => {
  if (!props.multiple) {
    selectedUsers.value = [row];
  }
};

const removeUser = (u: any) => {
  selectedUsers.value = selectedUsers.value.filter(s => s.userName !== u.userName);
  nextTick(() => {
    const row = userList.value.find(r => r.userName === u.userName);
    if (row) tableRef.value?.toggleRowSelection(row, false);
  });
};

const onConfirm = () => {
  const uc = getCache().user;
  selectedUsers.value.forEach(u => uc.set(u.userName, u.nickName || u.userName));
  emit('confirm', selectedUsers.value.map(u => u.userName));
  dialogVisible.value = false;
};

watch(() => props.visible, async (val) => {
  if (!val) return;
  deptTree.value = await getDeptTree();
  // 从缓存还原已选用户的昵称
  const uc = getCache().user;
  selectedUsers.value = (props.selected || []).filter(Boolean).map(name => ({
    userName: name, nickName: uc.get(name) || name
  }));
  userQuery.value = { pageNum: 1, pageSize: 10, userName: '', deptId: undefined };
  loadUsers();
});
</script>

<style scoped lang="scss">
.selected-tags { padding: 0 0 8px; display: flex; flex-wrap: wrap; gap: 4px; }
:deep(.radio-col .el-radio) { margin-right: 0; }
:deep(.radio-col .el-radio__label) { display: none; }
.select-body { display: flex; gap: 12px; height: 400px; }
.select-left { width: 220px; overflow-y: auto; border: 1px solid var(--el-border-color-light); border-radius: 4px; padding: 8px; }
.select-right { flex: 1; display: flex; flex-direction: column; }
</style>
