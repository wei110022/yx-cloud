<template>
  <div class="app-container">
    <!-- 搜索区 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form">
      <el-form-item prop="processDefinitionKey">
        <el-input v-model="queryParams.processDefinitionKey" placeholder="请输入流程定义 Key" clearable style="width: 240px" @keyup.enter="handleQuery">
          <template #prefix><span class="search-label">流程定义 Key</span></template>
        </el-input>
      </el-form-item>
      <el-form-item style="width: 308px">
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作栏 -->
    <div class="table-actions">
      <el-button type="primary" plain icon="Plus" @click="handleStart" v-hasPermi="['flowable:instance:start']">启动流程</el-button>
      <el-button type="danger" plain icon="Delete" :disabled="selectedIds.length === 0" @click="handleBatchDelete" v-hasPermi="['flowable:instance:remove']">批量终止</el-button>
      <el-dropdown trigger="click" :hide-on-click="false" class="table-actions-right">
        <el-button plain icon="Setting">列表设置</el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item>
              <el-checkbox :indeterminate="colIndeterminate" v-model="colCheckAll" @change="toggleColCheckAll">列展示</el-checkbox>
            </el-dropdown-item>
            <div style="width:90%;height:1px;background:#ccc;margin:3px auto;"></div>
            <el-dropdown-item v-for="(item, key) in columns" :key="key">
              <el-checkbox v-model="item.visible" :label="item.label" />
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="instanceList" height="500" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="50" align="center" fixed="left" />
      <el-table-column label="实例 ID" align="left" key="id" prop="id" v-if="columns.id.visible" width="180" :show-overflow-tooltip="true" fixed="left" />
      <el-table-column label="流程名称" align="left" key="processDefinitionName" prop="processDefinitionName" v-if="columns.processDefinitionName.visible" min-width="150" :show-overflow-tooltip="true" />
      <el-table-column label="流程 Key" align="left" key="processDefinitionKey" prop="processDefinitionKey" v-if="columns.processDefinitionKey.visible" width="150" :show-overflow-tooltip="true" />
      <el-table-column label="发起时间" align="center" key="startTime" prop="startTime" v-if="columns.startTime.visible" width="170">
        <template #default="scope">
          <span>{{ parseTime(scope.row.startTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" key="suspended" v-if="columns.suspended.visible" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.suspended ? 'danger' : 'success'">
            {{ scope.row.suspended ? '已挂起' : '运行中' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="280" class-name="small-padding fixed-width" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleViewDiagram(scope.row)">流程图</el-button>
          <el-button link type="primary" @click="handleSuspend(scope.row)" v-if="!scope.row.suspended" v-hasPermi="['flowable:instance:suspend']">挂起</el-button>
          <el-button link type="primary" @click="handleActivate(scope.row)" v-if="scope.row.suspended" v-hasPermi="['flowable:instance:activate']">激活</el-button>
          <el-button link type="danger" @click="handleDelete(scope.row)" v-hasPermi="['flowable:instance:remove']">终止</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <DiagramViewer v-model:visible="diagramVisible" :process-definition-id="currentProcessDefinitionId" :instance-id="currentInstanceId" />

    <!-- 启动流程：选择流程定义 -->
    <el-dialog title="选择流程定义" v-model="startOpen" width="500px" append-to-body>
      <el-form :model="startForm" ref="startRef" label-width="100px">
        <el-form-item label="流程定义" prop="processDefinitionKey">
          <el-select v-model="startForm.processDefinitionKey" placeholder="请选择流程定义" style="width: 100%"
                     @change="onDefinitionSelect">
            <el-option v-for="item in definitionOptions" :key="item.key" :label="item.name" :value="item.key" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="openStartDialog">下一步</el-button>
          <el-button @click="startOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 启动流程表单对话框 -->
    <StartDialog
      v-model:visible="startDialogVisible"
      :process-definition-key="selectedDefinitionKey"
      :process-name="selectedDefinitionName"
      @success="onStartSuccess"
    />
  </div>
</template>

<script setup lang="ts" name="instance">
import { listInstance, startInstance, suspendInstance, activateInstance, delInstance } from '@/api/flowable/instance'
import { listDefinition } from '@/api/flowable/definition'
import { ElMessage, ElMessageBox } from 'element-plus'
import { parseTime } from '@/utils/yx'
import DiagramViewer from './DiagramViewer.vue'
import StartDialog from '@/views/flowable/definition/StartDialog.vue'
import { useRoute } from 'vue-router'

const { proxy } = getCurrentInstance()

const instanceList = ref([])
const loading = ref(true)
const total = ref(0)
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  processDefinitionKey: undefined
})

// 列展示配置
const columns = ref({
  id: { visible: true, label: '实例 ID' },
  processDefinitionName: { visible: true, label: '流程名称' },
  processDefinitionKey: { visible: true, label: '流程 Key' },
  startTime: { visible: true, label: '发起时间' },
  suspended: { visible: true, label: '状态' }
})

const colCheckAll = ref(true)
const colIndeterminate = ref(false)
const startOpen = ref(false)
const startForm = ref({
  processDefinitionKey: undefined,
})
const definitionOptions = ref([])
const selectedIds = ref([])
const startDialogVisible = ref(false)
const selectedDefinitionKey = ref('')
const selectedDefinitionName = ref('')

const diagramVisible = ref(false)
const currentProcessDefinitionId = ref('')
const currentInstanceId = ref('')

function handleSelectionChange(selection) { selectedIds.value = selection.map(row => row.id) }

const toggleColCheckAll = (val) => {
  colIndeterminate.value = !val
  Object.keys(columns.value).forEach(key => {
    columns.value[key].visible = val
  })
}

/** 查询流程实例列表 */
function getList() {
  loading.value = true
  listInstance(queryParams.value).then(response => {
    instanceList.value = response.rows
    total.value = Number(response.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 加载流程定义选项 */
function getDefinitionOptions() {
  listDefinition().then(response => {
    definitionOptions.value = response.rows || []
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm('queryRef')
  handleQuery()
}

/** 启动流程 */
function handleStart() {
  getDefinitionOptions()
  startForm.value = {
    processDefinitionKey: undefined,
  }
  startOpen.value = true
}

/** 选择流程定义时记录名称 */
function onDefinitionSelect(key: string) {
  const found = definitionOptions.value.find((d: any) => d.key === key)
  selectedDefinitionName.value = found ? found.name : key
}

/** 打开启动表单对话框 */
function openStartDialog() {
  if (!startForm.value.processDefinitionKey) {
    ElMessage.error('请选择流程定义')
    return
  }
  selectedDefinitionKey.value = startForm.value.processDefinitionKey
  startOpen.value = false
  startDialogVisible.value = true
}

/** 启动成功回调 */
function onStartSuccess() {
  getList()
}

/** 挂起 */
function handleSuspend(row) {
  ElMessageBox.confirm(`确认要挂起流程实例吗？`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return suspendInstance(row.id)
  }).then(() => {
    ElMessage.success('挂起成功')
    getList()
  }).catch(() => {})
}

/** 激活 */
function handleActivate(row) {
  ElMessageBox.confirm(`确认要激活流程实例吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info'
  }).then(() => {
    return activateInstance(row.id)
  }).then(() => {
    ElMessage.success('激活成功')
    getList()
  }).catch(() => {})
}

/** 终止 */
function handleDelete(row) {
  ElMessageBox.confirm(`确认要终止流程实例吗？`, '警告', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => delInstance(row.id)).then(() => { ElMessage.success('终止成功'); getList() }).catch(() => {})
}

function handleBatchDelete() {
  if (selectedIds.value.length === 0) return
  ElMessageBox.confirm(`确认要终止选中的 ${selectedIds.value.length} 个流程实例吗？`, '警告', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    for (const id of selectedIds.value) { await delInstance(id) }
    ElMessage.success('批量终止成功'); selectedIds.value = []; getList()
  }).catch(() => {})
}

function handleViewDiagram(row) {
  currentProcessDefinitionId.value = row.processDefinitionId
  currentInstanceId.value = row.id
  diagramVisible.value = true
}

const route = useRoute()
// Read route query params for filtering (from definition page jump)
if (route.query.processDefinitionKey) {
  queryParams.value.processDefinitionKey = route.query.processDefinitionKey
}
getList()
</script>
