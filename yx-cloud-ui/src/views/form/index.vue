<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form">
      <el-form-item prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入表单名称"
          clearable
          style="width: 240px"
          @keyup.enter="handleQuery"
        >
          <template #prefix><span class="search-label">表单名称</span></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="formKey">
        <el-input
          v-model="queryParams.formKey"
          placeholder="请输入表单标识"
          clearable
          style="width: 240px"
          @keyup.enter="handleQuery"
        >
          <template #prefix><span class="search-label">表单标识</span></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 180px">
          <template #prefix><span class="search-label">状态</span></template>
          <el-option label="启用" value="normal" />
          <el-option label="禁用" value="disabled" />
        </el-select>
      </el-form-item>
      <el-form-item prop="syncStatus">
        <el-select v-model="queryParams.syncStatus" placeholder="全部同步状态" clearable style="width: 200px">
          <template #prefix><span class="search-label">同步状态</span></template>
          <el-option label="未同步" value="unsynced" />
          <el-option label="已同步" value="synced" />
          <el-option label="需更新" value="need_update" />
        </el-select>
      </el-form-item>
      <el-form-item class="search-actions">
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-actions">
      <el-button type="primary" plain icon="Plus" @click="handleAdd">新建表单</el-button>
    </div>

    <el-table v-loading="loading" :data="formList" height="500">
      <el-table-column label="表单名称" align="left" prop="name" min-width="150" :show-overflow-tooltip="true" fixed="left" />
      <el-table-column label="表单标识" align="left" prop="formKey" min-width="150" :show-overflow-tooltip="true" />
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 'normal' ? 'success' : 'danger'" size="small">
            {{ row.status === 'normal' ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="引擎类型" align="center" prop="engineType" width="100">
        <template #default="{ row }">
          {{ row.engineType === 'table' ? '表结构' : 'JSON' }}
        </template>
      </el-table-column>
      <el-table-column label="同步状态" align="center" prop="syncStatus" width="110">
        <template #default="{ row }">
          <el-tag
            v-if="row.syncStatus === 'unsynced'"
            type="info"
            size="small"
          >未同步</el-tag>
          <el-tag
            v-else-if="row.syncStatus === 'synced'"
            type="success"
            size="small"
          >已同步</el-tag>
          <el-tag
            v-else-if="row.syncStatus === 'need_update'"
            type="warning"
            size="small"
            style="cursor: pointer;"
            @click="handleSyncTable(row)"
          >需更新</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="关联流程" align="center" width="110">
        <template #default="{ row }">
          <template v-if="formRelationsMap[row.id] && formRelationsMap[row.id].length > 0">
            <el-button link type="primary" size="small" @click="showRelations(row)">
              {{ formRelationsMap[row.id].length }}个流程
            </el-button>
          </template>
          <span v-else style="color: #c0c4cc;">无关联</span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="{ row }">
          <span>{{ parseTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="320" class-name="small-padding fixed-width" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
          <el-button link type="primary" @click="handlePreview(row)">预览</el-button>
          <el-button link type="primary" @click="handleCopy(row)">复制</el-button>
          <el-button link type="primary" @click="handleData(row)">数据</el-button>
          <el-button
            v-if="row.status === 'normal'"
            link
            type="warning"
            @click="handleDisable(row)"
          >禁用</el-button>
          <el-button
            v-else
            link
            type="success"
            @click="handleEnable(row)"
          >启用</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 表单预览弹窗 -->
    <FormPreview v-model="previewVisible" :form-definition-id="previewFormId" />

    <!-- 关联流程弹窗 -->
    <el-dialog v-model="relationsVisible" :title="`关联流程 — ${relationsFormName}`" width="600px" destroy-on-close>
      <el-table :data="relationsData" size="small" border>
        <el-table-column label="流程名称" prop="processName" min-width="140">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="goFlowDesigner(row)">{{ row.processName || row.processDefinitionKey }}</el-button>
          </template>
        </el-table-column>
        <el-table-column label="流程标识" prop="processDefinitionKey" min-width="140" />
        <el-table-column label="关联节点" min-width="140">
          <template #default="{ row }">{{ row.nodeName || row.nodeId }}</template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="FormList">
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listFormDefinition,
  deleteFormDefinition,
  copyFormDefinition,
  updateFormStatus,
  syncFormTable
} from '@/api/form/definition'
import { getFormRelations } from '@/api/flowable/nodeConfig'
import FormPreview from '@/components/FormEngine/FormPreview.vue'

const { proxy } = getCurrentInstance()
const router = useRouter()

const formList = ref<any[]>([])
const loading = ref(true)
const total = ref(0)
const previewVisible = ref(false)
const previewFormId = ref<string | number | undefined>(undefined)
const formRelationsMap = ref<Record<number, any[]>>({})
const relationsVisible = ref(false)
const relationsFormName = ref('')
const relationsData = ref<any[]>([])

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: undefined as string | undefined,
  formKey: undefined as string | undefined,
  status: undefined as string | undefined,
  syncStatus: undefined as string | undefined
})

/** 查询表单定义列表 */
function getList() {
  loading.value = true
  listFormDefinition(queryParams).then((response: any) => {
    formList.value = response.rows
    total.value = response.total
    loading.value = false
    loadFormRelations()
  })
}

/** 批量加载关联流程 */
async function loadFormRelations() {
  const map: Record<number, any[]> = {}
  await Promise.all(formList.value.map(async (f: any) => {
    try { const res = await getFormRelations(f.id); map[f.id] = res.data || [] } catch { map[f.id] = [] }
  }))
  formRelationsMap.value = map
}

function showRelations(row: any) {
  relationsFormName.value = row.name
  relationsData.value = formRelationsMap.value[row.id] || []
  relationsVisible.value = true
}

function goFlowDesigner(row: any) {
  // Navigate to flow model designer (placeholder - depends on model ID availability)
  router.push(`/flowable/model`)
}

/** 搜索 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置 */
function resetQuery() {
  proxy.resetForm('queryRef')
  handleQuery()
}

/** 新建表单 */
function handleAdd() {
  router.push('/form/designer')
}

/** 编辑表单 */
function handleEdit(row: any) {
  router.push(`/form/designer/${row.id}`)
}

/** 预览表单 */
function handlePreview(row: any) {
  previewFormId.value = row.id
  previewVisible.value = true
}

/** 复制表单 */
function handleCopy(row: any) {
  ElMessageBox.confirm(`确认复制表单"${row.name}"？`, '提示', { type: 'info' }).then(() => {
    return copyFormDefinition(row.id)
  }).then(() => {
    ElMessage.success('复制成功')
    getList()
  }).catch(() => {})
}

/** 查看数据 */
function handleData(row: any) {
  router.push(`/form/data/${row.id}`)
}

/** 禁用表单 — 后端返回 409 时拦截器已展示引用提示 */
async function handleDisable(row: any) {
  try {
    await ElMessageBox.confirm(
      '禁用后该表单将不可被新流程引用，已部署流程不受影响。确认禁用？',
      '确认禁用',
      { type: 'warning' }
    )
    await updateFormStatus(row.id, 'disabled')
    ElMessage.success('已禁用')
    getList()
  } catch {
    // 用户取消或 409 引用冲突（由响应拦截器 ElMessage.warning 处理）
  }
}

/** 启用表单 */
function handleEnable(row: any) {
  updateFormStatus(row.id, 'normal').then(() => {
    ElMessage.success('已启用')
    getList()
  })
}

/** 删除表单 — 后端返回 409 时拦截器已展示引用提示 */
function handleDelete(row: any) {
  ElMessageBox.confirm(`确认删除表单"${row.name}"？删除后不可恢复。`, '确认删除', { type: 'warning' }).then(() => {
    return deleteFormDefinition(row.id)
  }).then(() => {
    ElMessage.success('删除成功')
    getList()
  }).catch(() => {
    // 409 引用冲突由响应拦截器 ElMessage.warning 处理，此处无需额外操作
  })
}

/** 同步表结构 */
function handleSyncTable(row: any) {
  ElMessageBox.confirm('是否立即同步表结构？', '确认同步', { type: 'info' }).then(() => {
    return syncFormTable(row.id)
  }).then(() => {
    ElMessage.success('同步成功')
    getList()
  }).catch((err: any) => {
    if (err !== 'cancel' && err !== 'close') {
      ElMessage.error(err?.message || '同步失败，请查看具体错误信息')
    }
  })
}

getList()
</script>
