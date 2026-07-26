<template>
  <el-dialog v-model="dialogVisible" title="选择候选组" width="750px" :close-on-click-modal="false" append-to-body destroy-on-close>
    <div class="selected-tags" v-if="selectedItems.length">
      <el-tag v-for="item in selectedItems" :key="item.id" closable size="small" :type="tagType(item.source)" @close="removeItem(item)">
        {{ item.label }}
      </el-tag>
    </div>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="部门" name="dept">
        <el-input v-model="deptFilter" placeholder="搜索部门" size="small" clearable style="margin-bottom: 8px" />
        <el-tree ref="deptTreeRef" :data="deptList" :props="{ label: 'label', children: 'children' }" show-checkbox
          :filter-node-method="(v, d) => !v || d.label.includes(v)" node-key="id" :default-checked-keys="checkedDeptIds"
          @check="onDeptCheck" default-expand-all style="max-height: 300px; overflow-y: auto" />
      </el-tab-pane>
      <el-tab-pane label="角色" name="role">
        <el-table ref="roleTableRef" :data="roleList" size="small" height="320" border @select="onRoleSelect" @select-all="onRoleSelectAll">
          <el-table-column type="selection" width="45" />
          <el-table-column prop="roleName" label="角色名称" min-width="120" />
          <el-table-column prop="roleKey" label="角色标识" min-width="120" />
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="岗位" name="post">
        <el-table ref="postTableRef" :data="postList" size="small" height="320" border @select="onPostSelect" @select-all="onPostSelectAll">
          <el-table-column type="selection" width="45" />
          <el-table-column prop="postName" label="岗位名称" min-width="120" />
          <el-table-column prop="postCode" label="岗位编码" min-width="120" />
        </el-table>
      </el-tab-pane>
    </el-tabs>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="onConfirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { getDeptTree, getRoleList, getPostList, getCache } from '../useOrgData';

interface SelectItem { id: string; label: string; source: 'dept' | 'role' | 'post'; }
interface Props { visible: boolean; selected?: string[]; }
const props = withDefaults(defineProps<Props>(), { selected: () => [] });
const emit = defineEmits<{ 'update:visible': [v: boolean]; 'confirm': [groups: string[]] }>();

const dialogVisible = computed({ get: () => props.visible, set: v => emit('update:visible', v) });
const activeTab = ref('dept');
const selectedItems = ref<SelectItem[]>([]);

const deptList = ref<any[]>([]);
const deptFilter = ref('');
const deptTreeRef = ref<any>(null);
const checkedDeptIds = ref<string[]>([]);
const roleList = ref<any[]>([]);
const roleTableRef = ref<any>(null);
const postList = ref<any[]>([]);
const postTableRef = ref<any>(null);

watch(deptFilter, val => deptTreeRef.value?.filter(val));
const tagType = (s: string) => s === 'dept' ? '' : s === 'role' ? 'success' : 'warning';

const loadData = async () => {
  const [dt, rl, pl] = await Promise.all([getDeptTree(), getRoleList(), getPostList()]);
  deptList.value = dt;
  roleList.value = rl;
  postList.value = pl;
};

const restoreSelected = () => {
  const dc = getCache().dept, rc = getCache().role, pc = getCache().post;
  selectedItems.value = (props.selected || []).map(s => {
    if (s.startsWith('dept:')) { const k = s.substring(5); return { id: s, label: dc.get(k) || k, source: 'dept' as const }; }
    if (s.startsWith('role:')) { const k = s.substring(5); return { id: s, label: rc.get(k) || k, source: 'role' as const }; }
    if (s.startsWith('post:')) { const k = s.substring(5); return { id: s, label: pc.get(k) || k, source: 'post' as const }; }
    return { id: s, label: s, source: 'dept' as const };
  });
  checkedDeptIds.value = selectedItems.value.filter(i => i.source === 'dept').map(i => i.id.replace('dept:', ''));
};

const onDeptCheck = (_data: any, { checkedNodes }: any) => {
  selectedItems.value = selectedItems.value.filter(i => i.source !== 'dept');
  checkedNodes.forEach((n: any) => {
    selectedItems.value.push({ id: `dept:${n.id}`, label: n.label, source: 'dept' });
    getCache().dept.set(String(n.id), n.label);
  });
};

const onRoleSelect = (_sel: any[], row: any) => {
  const id = `role:${row.roleKey}`;
  const idx = selectedItems.value.findIndex(i => i.id === id);
  if (idx >= 0) selectedItems.value.splice(idx, 1);
  else selectedItems.value.push({ id, label: row.roleName, source: 'role' });
};
const onRoleSelectAll = (sel: any[]) => {
  selectedItems.value = selectedItems.value.filter(i => i.source !== 'role');
  sel.forEach(r => selectedItems.value.push({ id: `role:${r.roleKey}`, label: r.roleName, source: 'role' }));
};

const onPostSelect = (_sel: any[], row: any) => {
  const id = `post:${row.postCode}`;
  const idx = selectedItems.value.findIndex(i => i.id === id);
  if (idx >= 0) selectedItems.value.splice(idx, 1);
  else selectedItems.value.push({ id, label: row.postName, source: 'post' });
};
const onPostSelectAll = (sel: any[]) => {
  selectedItems.value = selectedItems.value.filter(i => i.source !== 'post');
  sel.forEach(p => selectedItems.value.push({ id: `post:${p.postCode}`, label: p.postName, source: 'post' }));
};

const removeItem = (item: SelectItem) => {
  selectedItems.value = selectedItems.value.filter(i => i.id !== item.id);
  if (item.source === 'dept') nextTick(() => deptTreeRef.value?.setChecked(item.id.replace('dept:', ''), false, false));
  else if (item.source === 'role') nextTick(() => { const r = roleList.value.find(x => `role:${x.roleKey}` === item.id); if (r) roleTableRef.value?.toggleRowSelection(r, false); });
  else nextTick(() => { const p = postList.value.find(x => `post:${x.postCode}` === item.id); if (p) postTableRef.value?.toggleRowSelection(p, false); });
};

const onConfirm = () => {
  // 写入缓存
  const dc = getCache().dept, rc = getCache().role, pc = getCache().post;
  selectedItems.value.forEach(i => {
    if (i.source === 'dept') dc.set(i.id.replace('dept:', ''), i.label);
    if (i.source === 'role') rc.set(i.id.replace('role:', ''), i.label);
    if (i.source === 'post') pc.set(i.id.replace('post:', ''), i.label);
  });
  emit('confirm', selectedItems.value.map(i => i.id));
  dialogVisible.value = false;
};

watch(activeTab, (tab) => {
  nextTick(() => {
    if (tab === 'role') {
      const keys = new Set(selectedItems.value.filter(i => i.source === 'role').map(i => i.id.replace('role:', '')));
      roleList.value.forEach(r => roleTableRef.value?.toggleRowSelection(r, keys.has(r.roleKey)));
    } else if (tab === 'post') {
      const codes = new Set(selectedItems.value.filter(i => i.source === 'post').map(i => i.id.replace('post:', '')));
      postList.value.forEach(p => postTableRef.value?.toggleRowSelection(p, codes.has(p.postCode)));
    }
  });
});

watch(() => props.visible, (val) => { if (val) { loadData().then(() => restoreSelected()); activeTab.value = 'dept'; } });
</script>

<style scoped lang="scss">
.selected-tags { padding: 0 0 8px; display: flex; flex-wrap: wrap; gap: 4px; }
</style>
