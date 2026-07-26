<template>
  <div class="app-container">
    <!-- 搜索区 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form">
      <el-form-item prop="name">
        <el-input v-model="queryParams.name" placeholder="请输入模型名称" clearable style="width: 240px" @keyup.enter="handleQuery">
          <template #prefix><span class="search-label">模型名称</span></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="key">
        <el-input v-model="queryParams.key" placeholder="请输入模型 Key" clearable style="width: 240px" @keyup.enter="handleQuery">
          <template #prefix><span class="search-label">模型 Key</span></template>
        </el-input>
      </el-form-item>
      <el-form-item style="width: 308px">
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作栏 -->
    <div class="table-actions">
      <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['flowable:model:add']">新建模型</el-button>
      <el-button plain icon="Upload" @click="handleImport" v-hasPermi="['flowable:model:import']">导入</el-button>
      <el-button type="danger" plain icon="Delete" :disabled="selectedIds.length === 0" @click="handleBatchDelete" v-hasPermi="['flowable:model:remove']">批量删除</el-button>
    </div>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="modelList" height="500" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="50" align="center" fixed="left" />
      <el-table-column label="模型名称" align="left" prop="name" min-width="150" :show-overflow-tooltip="true" fixed="left" />
      <el-table-column label="模型 Key" align="left" prop="key" width="150" :show-overflow-tooltip="true" />
      <el-table-column label="描述" align="left" prop="description" min-width="200" :show-overflow-tooltip="true">
        <template #default="scope">{{ cleanDescription(scope.row.description) }}</template>
      </el-table-column>
      <el-table-column label="所属分类" align="center" prop="categoryName" width="110" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ scope.row.categoryName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="关联表单" align="left" min-width="150" :show-overflow-tooltip="true">
        <template #default="scope">
          <template v-if="modelFormsMap[scope.row.key] && modelFormsMap[scope.row.key].length > 0">
            <span v-for="(f, idx) in modelFormsMap[scope.row.key]" :key="f.formDefinitionId">
              <el-button link type="primary" size="small" @click="goFormDesigner(f.formDefinitionId)">{{ f.formName }}</el-button>
              <span v-if="idx < modelFormsMap[scope.row.key].length - 1">、</span>
            </span>
          </template>
          <span v-else style="color: #c0c4cc;">无关联</span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="170">
        <template #default="scope">{{ parseTime(scope.row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="最后更新时间" align="center" prop="lastUpdateTime" width="170">
        <template #default="scope">{{ parseTime(scope.row.lastUpdateTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="300" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleEdit(scope.row)" v-hasPermi="['flowable:model:edit']">编辑</el-button>
          <el-button link type="primary" @click="handleDesign(scope.row)" v-hasPermi="['flowable:model:edit']">设计</el-button>
          <el-button link type="primary" @click="handleDeploy(scope.row)" v-hasPermi="['flowable:model:deploy']">部署</el-button>
          <el-button link type="primary" @click="handleExport(scope.row)" v-hasPermi="['flowable:model:export']">导出</el-button>
          <el-button link type="danger" @click="handleDelete(scope.row)" v-hasPermi="['flowable:model:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 新建模型对话框 -->
    <el-dialog title="新建流程模型" v-model="addOpen" width="480px" append-to-body @close="resetAddForm">
      <el-form :model="addForm" :rules="addRules" ref="addFormRef" label-width="80px">
        <el-form-item label="流程名称" prop="name">
          <el-input v-model="addForm.name" placeholder="请输入流程名称" />
        </el-form-item>
        <el-form-item label="流程 Key" prop="key">
          <el-input v-model="addForm.key" placeholder="字母开头，支持字母、数字、下划线" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="addForm.description" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
        <el-form-item label="所属分类">
          <el-tree-select v-model="addForm.categoryId" :data="categoryTree"
                          node-key="id"
                          :render-after-expand="false"
                          :props="{ label: 'categoryName', value: 'id', children: 'children' }"
                          check-strictly clearable placeholder="请选择分类" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addOpen = false">取 消</el-button>
        <el-button type="primary" :loading="addLoading" @click="handleSaveAdd">确 定</el-button>
      </template>
    </el-dialog>

    <!-- 编辑模型对话框 -->
    <el-dialog title="编辑流程模型" v-model="editOpen" width="480px" append-to-body>
      <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="80px">
        <el-form-item label="流程名称" prop="name">
          <el-input v-model="editForm.name" placeholder="请输入流程名称" />
        </el-form-item>
        <el-form-item label="流程 Key">
          <el-input :model-value="editForm.key" disabled />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editForm.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="所属分类">
          <el-tree-select v-model="editForm.categoryId" :data="categoryTree"
                          node-key="id"
                          :render-after-expand="false"
                          :props="{ label: 'categoryName', value: 'id', children: 'children' }"
                          check-strictly clearable placeholder="请选择分类" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editOpen = false">取 消</el-button>
        <el-button type="primary" :loading="editLoading" @click="handleSaveEdit">保 存</el-button>
      </template>
    </el-dialog>

    <!-- 选择设计器对话框 -->
    <el-dialog title="选择设计器" v-model="designOpen" width="400px" append-to-body>
      <div style="display: flex; gap: 16px; justify-content: center; padding: 12px 0;">
        <el-button size="large" type="primary" @click="openDesigner('bpmn-js-v2')" style="width: 140px; height: 60px;">
          BPMN 设计器
        </el-button>
        <el-button size="large" @click="openDesigner('flowable')" style="width: 140px; height: 60px;">
          原生设计器
        </el-button>
      </div>
    </el-dialog>

    <!-- 导入对话框 -->
    <el-dialog title="导入 BPMN 文件" v-model="importOpen" width="400px" append-to-body>
      <el-upload ref="uploadRef" drag :auto-upload="false" :on-change="handleFileChange" accept=".bpmn20.xml,.bpmn" :limit="1">
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
      </el-upload>
      <template #footer>
        <el-button type="primary" @click="submitImport">确 定</el-button>
        <el-button @click="importOpen = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="model">
import { useRouter } from 'vue-router'
import { listModel, delModel, deployModel, importModel, exportModel, saveModel } from '@/api/flowable/model'
import { getCategoryTree } from '@/api/flowable/category'
import { getProcessForms, deleteNodeConfigByProcess, listNodeConfig } from '@/api/flowable/nodeConfig'
import { deleteFormDataByProcessKey } from '@/api/form/data'
import { ElMessage, ElMessageBox } from 'element-plus'
import { parseTime } from '@/utils/yx'

const { proxy } = getCurrentInstance()
const router = useRouter()

const modelList = ref([])
const loading = ref(true)
const total = ref(0)
const queryParams = ref({ pageNum: 1, pageSize: 10, name: undefined, key: undefined })
const importOpen = ref(false)
const uploadFile = ref(null)
const categoryTree = ref<any[]>([])
const modelFormsMap = ref<Record<string, any[]>>({})

// 新建
const addOpen = ref(false)
const addLoading = ref(false)
const addFormRef = ref(null)
const addForm = ref({ name: '', key: '', description: '', categoryId: undefined as number | undefined })
const addRules = {
  name: [{ required: true, message: '请输入流程名称', trigger: 'blur' }],
  key: [
    { required: true, message: '请输入流程 Key', trigger: 'blur' },
    { pattern: /^[a-zA-Z][a-zA-Z0-9_]*$/, message: '必须以字母开头，只能包含字母、数字、下划线', trigger: 'blur' }
  ]
}

// 编辑
const editOpen = ref(false)
const editLoading = ref(false)
const editFormRef = ref(null)
const editForm = ref({ id: '', name: '', key: '', description: '', categoryId: undefined as number | undefined })
const editRules = { name: [{ required: true, message: '请输入流程名称', trigger: 'blur' }] }

// 设计器选择
const designOpen = ref(false)
const designRow = ref(null)

// 批量选择
const selectedIds = ref([])
function handleSelectionChange(selection) {
  selectedIds.value = selection.map(row => row.id)
}

function cleanDescription(desc) {
  if (!desc) return ''
  return desc.replace('[source:bpmn-js-v2]', '').replace('[source:bpmn-js]', '').trim()
}

function goFormDesigner(formId: any) { router.push(`/form/designer/${formId}`) }

async function loadCategoryTree() {
  try {
    const res = await getCategoryTree()
    categoryTree.value = normalizeTreeIds(res.data || [])
  } catch { categoryTree.value = [] }
}

/** 递归将树节点的 id 统一转为 string，确保 el-tree-select 能正确匹配（后端 Long 序列化为 string） */
function normalizeTreeIds(nodes: any[]): any[] {
  return nodes.map(node => ({
    ...node,
    id: String(node.id),
    children: node.children ? normalizeTreeIds(node.children) : []
  }))
}

async function loadModelForms() {
  const keys = modelList.value.map((m: any) => m.key).filter(Boolean)
  const map: Record<string, any[]> = {}
  await Promise.all(keys.map(async (key: string) => {
    try { const res = await getProcessForms(key); map[key] = res.data || [] } catch { map[key] = [] }
  }))
  modelFormsMap.value = map
}

function getList() {
  loading.value = true
  listModel(queryParams.value).then(response => {
    modelList.value = response.rows
    total.value = Number(response.total) || 0
    loadModelForms()
  }).finally(() => { loading.value = false })
}

function handleQuery() { queryParams.value.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); handleQuery() }

// ===== 新建 =====
function handleAdd() { addOpen.value = true }
function resetAddForm() { addForm.value = { name: '', key: '', description: '', categoryId: undefined }; addFormRef.value?.resetFields() }

async function handleSaveAdd() {
  const valid = await addFormRef.value?.validate().catch(() => false)
  if (!valid) return
  addLoading.value = true
  try {
    await saveModel({ ...addForm.value })
    addOpen.value = false
    ElMessage.success('创建成功')
    getList()
  } finally { addLoading.value = false }
}

// ===== 编辑 =====
function handleEdit(row) {
  editForm.value = { id: row.id, name: row.name, key: row.key, description: cleanDescription(row.description), categoryId: row.categoryId ? String(row.categoryId) : undefined }
  editOpen.value = true
}

async function handleSaveEdit() {
  const valid = await editFormRef.value?.validate().catch(() => false)
  if (!valid) return
  editLoading.value = true
  try {
    await saveModel({ id: editForm.value.id, name: editForm.value.name, key: editForm.value.key, description: editForm.value.description, categoryId: editForm.value.categoryId })
    editOpen.value = false
    ElMessage.success('保存成功')
    getList()
  } finally { editLoading.value = false }
}

// ===== 设计 =====
function handleDesign(row) {
  designRow.value = row
  designOpen.value = true
}

function openDesigner(type) {
  const row = designRow.value
  designOpen.value = false
  if (type === 'bpmn-js-v2') {
    const route = router.resolve({
      path: '/flowable/designer-fullscreen/bpmn-editor-v2',
      query: { modelId: row.id, name: row.name, key: row.key }
    })
    window.open(route.href, '_blank')
  } else {
    window.open(`/flowable-design/modeler/#/editor/${row.id}`)
  }
}

// ===== 部署/导出/删除/导入 =====
function handleDeploy(row) {
  ElMessageBox.confirm(`确认要部署模型"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'info'
  }).then(async () => {
    // 部署前检查节点配置完整性
    if (row.key) {
      try {
        const configRes = await listNodeConfig(row.key)
        const configuredNodes = new Set((configRes.data || []).map((c: any) => c.nodeId))
        // 这里无法直接获取 BPMN XML 中的 UserTask 列表（需要后端支持）
        // 如果有未配置节点，后端部署接口会返回警告
      } catch { /* ignore */ }
    }
    return deployModel(row.id, row.name)
  }).then((res: any) => {
    // 检查后端返回的警告信息
    if (res?.msg && res.msg.includes('未配置')) {
      ElMessage.warning(res.msg)
    } else {
      ElMessage.success('部署成功')
    }
  }).catch(() => {})
}

function handleExport(row) {
  exportModel(row.id).then(response => {
    const url = window.URL.createObjectURL(new Blob([response]))
    const a = document.createElement('a')
    a.href = url; a.download = `${row.name || row.key}.bpmn20.xml`; a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  }).catch(() => {})
}

function handleDelete(row) {
  ElMessageBox.confirm(`确认要删除模型"${row.name}"吗？`, '警告', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    // 先删除节点配置和表单数据，再删除模型
    if (row.key) {
      try { await deleteNodeConfigByProcess(row.key) } catch { /* ignore */ }
      try { await deleteFormDataByProcessKey(row.key) } catch { /* ignore */ }
    }
    await delModel(row.id)
    ElMessage.success('删除成功')
    getList()
  }).catch(() => {})
}

function handleBatchDelete() {
  if (selectedIds.value.length === 0) return
  ElMessageBox.confirm(`确认要删除选中的 ${selectedIds.value.length} 个模型吗？`, '警告', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    // 从 modelList 中获取选中模型的完整信息，用于级联删除 node_config
    const selectedModels = modelList.value.filter((m: any) =>
      selectedIds.value.some(id => String(id) === String(m.id))
    )
    for (const model of selectedModels) {
      // 先删除节点配置和表单数据，再删除模型
      if (model.key) {
        try { await deleteNodeConfigByProcess(model.key) } catch { /* ignore */ }
        try { await deleteFormDataByProcessKey(model.key) } catch { /* ignore */ }
      }
      await delModel(model.id)
    }
    ElMessage.success('批量删除成功')
    selectedIds.value = []
    getList()
  }).catch(() => {})
}

function handleImport() { importOpen.value = true; uploadFile.value = null }
function handleFileChange(file) { uploadFile.value = file.raw }
function submitImport() {
  if (!uploadFile.value) { ElMessage.error('请选择文件'); return }
  importModel(uploadFile.value).then(() => { ElMessage.success('导入成功'); importOpen.value = false; getList() }).catch(() => {})
}

loadCategoryTree()
getList()
</script>
