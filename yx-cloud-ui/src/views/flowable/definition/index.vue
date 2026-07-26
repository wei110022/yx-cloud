<template>
  <div class="app-container">
    <!-- 搜索区 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form">
      <el-form-item prop="name">
        <el-input v-model="queryParams.name" placeholder="请输入流程名称" clearable style="width: 240px" @keyup.enter="handleQuery">
          <template #prefix><span class="search-label">流程名称</span></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="key">
        <el-input v-model="queryParams.key" placeholder="请输入流程 Key" clearable style="width: 240px" @keyup.enter="handleQuery">
          <template #prefix><span class="search-label">流程 Key</span></template>
        </el-input>
      </el-form-item>
      <el-form-item style="width: 308px">
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作栏 -->
    <div class="table-actions">
      <el-button type="primary" plain icon="Upload" @click="handleImport" v-hasPermi="['flowable:definition:import']">导入</el-button>
      <el-button type="danger" plain icon="Delete" :disabled="selectedRows.length === 0" @click="handleBatchDelete" v-hasPermi="['flowable:definition:remove']">批量删除</el-button>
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
    <el-table v-loading="loading" :data="definitionList" height="500" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="50" align="center" fixed="left" />
      <el-table-column label="流程名称" align="left" key="name" prop="name" v-if="columns.name.visible" min-width="150" :show-overflow-tooltip="true" fixed="left" />
      <el-table-column label="流程 Key" align="left" key="key" prop="key" v-if="columns.key.visible" width="150" :show-overflow-tooltip="true" />
      <el-table-column label="版本号" align="center" key="version" prop="version" v-if="columns.version.visible" width="80" />
      <el-table-column label="部署 ID" align="left" key="deploymentId" prop="deploymentId" v-if="columns.deploymentId.visible" width="150" :show-overflow-tooltip="true" />
      <el-table-column label="状态" align="center" key="suspended" v-if="columns.suspended.visible" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.suspended ? 'danger' : 'success'">
            {{ scope.row.suspended ? '已挂起' : '正常' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="280" class-name="small-padding fixed-width" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleViewInstances(scope.row)">查看实例</el-button>
          <el-button link type="primary" @click="handleSuspend(scope.row)" v-if="!scope.row.suspended" v-hasPermi="['flowable:definition:suspend']">挂起</el-button>
          <el-button link type="primary" @click="handleActivate(scope.row)" v-if="scope.row.suspended" v-hasPermi="['flowable:definition:activate']">激活</el-button>
          <el-button link type="danger" @click="handleDelete(scope.row)" v-hasPermi="['flowable:definition:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 导入对话框 -->
    <el-dialog title="导入 BPMN 文件" v-model="importOpen" width="400px" append-to-body>
      <el-upload
        ref="uploadRef"
        drag
        :auto-upload="false"
        :on-change="handleFileChange"
        accept=".bpmn20.xml,.bpmn"
        :limit="1"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
      </el-upload>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitImport">确 定</el-button>
          <el-button @click="importOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
    <InstanceDialog v-model:visible="instanceDialogVisible" :process-definition-key="currentDefinitionKey" :process-name="currentDefinitionName" />
  </div>
</template>

<script setup name="definition">
import { listDefinition, suspendDefinition, activateDefinition, delDefinition, deepDeleteDefinition } from '@/api/flowable/definition'
import { importModel } from '@/api/flowable/model'
import { ElMessage, ElMessageBox } from 'element-plus'
import InstanceDialog from './InstanceDialog.vue'

const { proxy } = getCurrentInstance()

const definitionList = ref([])
const loading = ref(true)
const total = ref(0)
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  name: undefined,
  key: undefined
})

// 列展示配置
const columns = ref({
  name: { visible: true, label: '流程名称' },
  key: { visible: true, label: '流程 Key' },
  version: { visible: true, label: '版本号' },
  deploymentId: { visible: true, label: '部署 ID' },
  suspended: { visible: true, label: '状态' }
})

const instanceDialogVisible = ref(false)
const currentDefinitionKey = ref('')
const currentDefinitionName = ref('')

const colCheckAll = ref(true)
const colIndeterminate = ref(false)
const importOpen = ref(false)
const uploadFile = ref(null)
const selectedRows = ref([])

function handleSelectionChange(selection) { selectedRows.value = selection }

const toggleColCheckAll = (val) => {
  colIndeterminate.value = !val
  Object.keys(columns.value).forEach(key => {
    columns.value[key].visible = val
  })
}

/** 查看实例 */
function handleViewInstances(row) {
  currentDefinitionKey.value = row.key
  currentDefinitionName.value = row.name || row.key
  instanceDialogVisible.value = true
}

/** 查询流程定义列表 */
function getList() {
  loading.value = true
  listDefinition(queryParams.value).then(response => {
    definitionList.value = response.rows
    total.value = Number(response.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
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

/** 挂起 */
function handleSuspend(row) {
  ElMessageBox.confirm(`确认要挂起流程定义"${row.name}"吗？`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return suspendDefinition(row.id)
  }).then(() => {
    ElMessage.success('挂起成功')
    getList()
  }).catch(() => {})
}

/** 激活 */
function handleActivate(row) {
  ElMessageBox.confirm(`确认要激活流程定义"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info'
  }).then(() => {
    return activateDefinition(row.id)
  }).then(() => {
    ElMessage.success('激活成功')
    getList()
  }).catch(() => {})
}

/** 删除（深度删除） */
function handleDelete(row) {
  ElMessageBox.confirm(`确认要删除流程定义"${row.name}"及其所有关联数据吗？\n（包括流程实例、表单数据、节点配置等）`, '警告', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => deepDeleteDefinition([row.key])).then((res) => {
    const stats = res.data || {}
    const lines = Object.entries(stats).filter(([k]) => k !== 'errors').map(([k, v]) => `${k}: ${v} 条`).join('\n')
    ElMessageBox.alert(lines || '删除完成', '删除结果', { type: 'success', dangerouslyUseHTMLString: false })
    getList()
  }).catch(() => {})
}

function handleBatchDelete() {
  if (selectedRows.value.length === 0) return
  const keys = selectedRows.value.map(r => r.key)
  const names = selectedRows.value.map(r => r.name).join('、')
  ElMessageBox.confirm(`确认要深度删除以下 ${keys.length} 个流程定义及其所有关联数据吗？\n${names}`, '警告', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(() => deepDeleteDefinition(keys)).then((res) => {
    const stats = res.data || {}
    const lines = Object.entries(stats).filter(([k]) => k !== 'errors').map(([k, v]) => `${k}: ${v} 条`).join('\n')
    ElMessageBox.alert(lines || '删除完成', '批量删除结果', { type: 'success', dangerouslyUseHTMLString: false })
    selectedRows.value = []
    getList()
  }).catch(() => {})
}

/** 导入 */
function handleImport() {
  importOpen.value = true
  uploadFile.value = null
}

/** 文件选择变化 */
function handleFileChange(file) {
  uploadFile.value = file.raw
}

/** 提交导入 */
function submitImport() {
  if (!uploadFile.value) {
    ElMessage.error('请选择文件')
    return
  }
  importModel(uploadFile.value).then(() => {
    ElMessage.success('导入成功')
    importOpen.value = false
    getList()
  }).catch(() => {})
}

getList()
</script>
