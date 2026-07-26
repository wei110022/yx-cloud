<template>
  <el-dialog
    class="dialog-table"
    v-model="dialogVisible"
    :title="title"
    width="1100px"
    :close-on-click-modal="false"
    @open="onOpen"
    @close="onClose"
  >
    <div class="dialogbox">
      <div class="dialogbox-header">
        <el-tag
          v-for="tag in multipleSelection"
          :key="tag.name"
          closable
          :disable-transitions="true"
          size="small"
          @close="removeTag(tag)"
        >
          {{ tag.name }}
        </el-tag>
      </div>
      <div class="dialogbox-content">
        <div class="content-left">
          <div class="content-left-tree">
            <el-tree :data="treeData" :props="defaultProps" :default-expand-all="true" />
          </div>
        </div>
        <div class="content-right">
          <div class="content-right-search">
            <el-input v-model="searchInput" placeholder="请输入内容" size="small" @change="onSearchChange">
              <template #append>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </div>
          <div class="content-right-table">
            <el-table
              ref="multipleTableRef"
              :data="filteredTableData"
              tooltip-effect="dark"
              stripe
              size="small"
              style="width: 100%"
              @select="onSelect"
              @select-all="onSelectAll"
              @selection-change="onSelectionChange"
            >
              <el-table-column type="selection" width="55" />
              <el-table-column label="日期" width="120">
                <template #default="scope">{{ scope.row.date }}</template>
              </el-table-column>
              <el-table-column prop="name" label="姓名" width="120" />
              <el-table-column prop="address" label="地址" show-overflow-tooltip />
            </el-table>
          </div>
        </div>
      </div>
      <div class="dialogbox-footer">
        <el-button size="small" @click="onCancel">取消</el-button>
        <el-button size="small" type="primary" @click="onConfirm">确定</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { Search } from '@element-plus/icons-vue';

interface TableRow {
  date: string;
  name: string;
  address: string;
}

interface Props {
  visible: boolean;
  title?: string;
  sonType: 'assignee' | 'candidateUsers' | 'candidateGroups';
  getAssignee?: string[];
}

const props = withDefaults(defineProps<Props>(), {
  title: '添加人员',
  getAssignee: () => []
});

const emit = defineEmits<{
  'update:visible': [value: boolean];
  'getsubment': [data: string[], mold: string];
}>();

// Dialog visibility computed
const dialogVisible = computed({
  get: () => props.visible,
  set: (val: boolean) => emit('update:visible', val)
});

// State
const searchInput = ref('');
const multipleSelection = ref<TableRow[]>([]);
const multipleTableRef = ref<any>(null);

// Mock data (same as original)
const tableData: TableRow[] = [
  { date: '2016-05-03', name: '王小虎1', address: '上海市普陀区金沙江路 1518 弄' },
  { date: '2016-05-02', name: '王小虎2', address: '上海市普陀区金沙江路 1518 弄' },
  { date: '2016-05-04', name: '王小虎3', address: '上海市普陀区金沙江路 1518 弄' },
  { date: '2016-05-01', name: '王小虎4', address: '上海市普陀区金沙江路 1518 弄' },
  { date: '2016-05-08', name: '王小虎5', address: '上海市普陀区金沙江路 1518 弄' },
  { date: '2016-05-06', name: '王小虎6', address: '上海市普陀区金沙江路 1518 弄' },
  { date: '2016-05-07', name: '王小虎7', address: '上海市普陀区金沙江路 1518 弄' }
];

const treeData = [
  {
    label: '一级 1',
    children: [{ label: '二级 1-1', children: [{ label: '三级 1-1-1' }] }]
  },
  {
    label: '一级 2',
    children: [
      { label: '二级 2-1', children: [{ label: '三级 2-1-1' }] },
      { label: '二级 2-2', children: [{ label: '三级 2-2-1' }] }
    ]
  },
  {
    label: '一级 3',
    children: [
      { label: '二级 3-1', children: [{ label: '三级 3-1-1' }] },
      { label: '二级 3-2', children: [{ label: '三级 3-2-1' }] }
    ]
  }
];

const defaultProps = { children: 'children', label: 'label' };

// Filtered table data based on search
const filteredTableData = computed(() => {
  if (!searchInput.value) return tableData;
  return tableData.filter(row =>
    row.name.includes(searchInput.value) || row.address.includes(searchInput.value)
  );
});

// Echo/highlight already selected persons on open
const onOpen = () => {
  nextTick(() => {
    if (!multipleTableRef.value || !props.getAssignee?.length) return;
    multipleTableRef.value.clearSelection();
    tableData.forEach((row) => {
      if (props.getAssignee.includes(row.name)) {
        multipleTableRef.value.toggleRowSelection(row, true);
      }
    });
  });
};

// Clear selections on close
const onClose = () => {
  multipleSelection.value = [];
  if (multipleTableRef.value) {
    multipleTableRef.value.clearSelection();
  }
  searchInput.value = '';
};

// Remove tag and deselect row
const removeTag = (tag: TableRow) => {
  if (multipleTableRef.value) {
    multipleTableRef.value.toggleRowSelection(tag, false);
  }
};

// Single select enforcement for assignee
const onSelect = (selection: TableRow[], row: TableRow) => {
  if (props.sonType === 'assignee' && selection.length > 1) {
    const first = selection.shift()!;
    multipleTableRef.value.toggleRowSelection(first, false);
  }
};

// Select all enforcement for assignee
const onSelectAll = (selection: TableRow[]) => {
  if (props.sonType === 'assignee' && selection.length > 1) {
    // Keep only the first, deselect the rest
    const keep = selection[0];
    multipleTableRef.value.clearSelection();
    multipleTableRef.value.toggleRowSelection(keep, true);
  }
};

// Track selection changes
const onSelectionChange = (val: TableRow[]) => {
  multipleSelection.value = val;
};

// Search handler (placeholder for future API integration)
const onSearchChange = () => {
  // Currently uses computed filteredTableData
};

// Cancel
const onCancel = () => {
  dialogVisible.value = false;
};

// Confirm: emit selected names
const onConfirm = () => {
  const names = multipleSelection.value.map(item => item.name);
  emit('getsubment', names, props.sonType);
  dialogVisible.value = false;
};
</script>

<style scoped lang="scss">
.dialogbox {
  width: 100%;

  .dialogbox-header {
    width: 100%;
    min-height: 40px;
    border: 1px dashed #739efc;
    border-radius: 4px;
    padding: 4px;
    background-color: #fafafa;
    line-height: 36px;

    .el-tag {
      margin: 2px 4px;
    }
  }

  .dialogbox-content {
    display: flex;
    gap: 12px;
    margin-top: 12px;
    height: 400px;

    .content-left {
      width: 25%;
      border: 1px solid #dcdfe6;
      border-radius: 4px;
      padding: 10px;
      overflow: auto;
    }

    .content-right {
      flex: 1;
      border: 1px solid #dcdfe6;
      border-radius: 4px;
      padding: 10px;
      display: flex;
      flex-direction: column;

      .content-right-search {
        margin-bottom: 10px;
      }

      .content-right-table {
        flex: 1;
        overflow: auto;
      }
    }
  }

  .dialogbox-footer {
    text-align: center;
    margin-top: 12px;
  }
}

:deep(.el-table .el-table__header-wrapper th) {
  background-color: rgba(115, 158, 252, 1);
  color: #fff;
}

:deep(.el-table) {
  margin-top: 10px;
}
</style>
