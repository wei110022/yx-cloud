<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" :inline="true">
      <el-form-item label="流程分类">
        <el-tree-select v-model="queryParams.categoryId" :data="categoryTree"
          :props="{ label: 'categoryName', value: 'id', children: 'children' }"
          placeholder="全部分类" clearable check-strictly @change="handleQuery" style="width: 240px" />
      </el-form-item>
    </el-form>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="taskList" height="500">
      <el-table-column label="任务名称" align="left" prop="name" min-width="150" :show-overflow-tooltip="true" fixed="left" />
      <el-table-column label="流程名称" align="left" prop="processDefinitionName" min-width="150" :show-overflow-tooltip="true" />
      <el-table-column label="流程实例 ID" align="left" prop="processInstanceId" width="180" :show-overflow-tooltip="true" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="170">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="签收人" align="left" prop="assignee" width="120" :show-overflow-tooltip="true" />
      <el-table-column label="操作" align="center" width="150" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleComplete(scope.row)">办理</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum"
                v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 审批对话框 -->
    <el-dialog title="任务办理" v-model="completeOpen" :width="hasForm ? '800px' : '600px'"
               :key="`dialog-${currentTaskId}`" append-to-body destroy-on-close>
      <div v-loading="formLoading">
        <!-- 审批意见历史 -->
        <template v-if="commentList.length > 0">
          <el-divider content-position="left">审批记录</el-divider>
          <el-timeline>
            <el-timeline-item v-for="(item, idx) in commentList" :key="idx" :timestamp="item.time"
              :type="item.action === 'approve' ? 'success' : item.action === 'reject' ? 'danger' : 'primary'" placement="top">
              <div>
                <span style="font-weight: 500;">{{ item.userName }}</span>
                <el-tag :type="item.action === 'approve' ? 'success' : item.action === 'reject' ? 'danger' : 'info'" size="small" style="margin-left: 8px;">
                  {{ item.action === 'approve' ? '同意' : item.action === 'reject' ? '驳回' : '提交' }}
                </el-tag>
              </div>
              <div v-if="item.comment" style="color: #606266; margin-top: 4px;">{{ item.comment }}</div>
            </el-timeline-item>
          </el-timeline>
        </template>

        <!-- 当前任务表单（按字段权限渲染），只显示当前节点配置的表单 -->
        <template v-if="hasForm">
          <FormRenderer :key="`current-${currentTaskId}`" ref="formRendererRef" :schema="currentFormSchema" :form-conf="currentFormConf"
                        :data="currentFormData" :detail-data="currentDetailData"
                        :field-permissions="fieldPermissions" :readonly="!hasEditableFields" />
        </template>

        <!-- 审批意见 -->
        <el-divider content-position="left">审批意见</el-divider>
        <el-input v-model="approvalComment" type="textarea" :rows="3" placeholder="请输入审批意见" />

        <!-- 动态按钮区域 -->
        <div class="action-buttons">
          <el-button v-for="btn in activeButtons" :key="btn.buttonType"
                     :type="getButtonColor(btn.buttonType)" :loading="actionLoading"
                     @click="handleButtonAction(btn.buttonType)">
            {{ btn.label }}
          </el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="completeOpen = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 用户选择对话框 -->
    <UserSelectDialog v-model="userSelectOpen" :multiple="userSelectMultiple" @confirm="onUserSelected" />

    <!-- 退回节点选择对话框 -->
    <BackNodeSelectDialog v-model="backNodeOpen" :task-id="currentTaskId" @confirm="onBackNodeSelected" />
  </div>
</template>

<script setup lang="ts" name="todo">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { parseTime } from '@/utils/yx'
import useUserStore from '@/store/modules/user'
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'
import UserSelectDialog from '@/components/UserSelectDialog.vue'
import BackNodeSelectDialog from '@/components/BackNodeSelectDialog.vue'
import { listTodoTask, claimTask, getTaskForm } from '@/api/flowable/task'
import { getCategoryTree } from '@/api/flowable/category'
import { listComments, saveFormData } from '@/api/form/data'
import {
  advanceTask, flowFreeJump, delegateFlowTask, transferFlowTask,
  addMultiInstance, deleteFlow, copyTask
} from '@/api/flowable/flow'
import { BUTTON_TYPES, getDefaultLabel, migrateButtonConfig } from '@/constants/buttonTypes'

interface ButtonConfigItem {
  buttonType: string; enabled: boolean; label: string
}

const userStore = useUserStore()

// --- List state ---
const taskList = ref<any[]>([])
const loading = ref(true)
const total = ref(0)
const queryParams = ref({ pageNum: 1, pageSize: 10, userId: userStore.name || 'admin', categoryId: undefined as number | undefined })

// --- Category tree ---
const categoryTree = ref<any[]>([])

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function loadCategoryTree() {
  getCategoryTree().then(res => {
    categoryTree.value = res.data || []
  }).catch(() => {
    categoryTree.value = []
  })
}

// --- Dialog state ---
const completeOpen = ref(false)
const formLoading = ref(false)
const actionLoading = ref(false)
const currentTaskId = ref('')
const currentProcessInstanceId = ref('')
const currentAssignee = ref('')

// --- Form data ---
const historyFormData = ref<any[]>([])
const currentFormSchema = ref<any[]>([])
const currentFormConf = ref<any>({})
const currentFormData = ref<Record<string, any>>({})
const currentDetailData = ref<Record<string, any[]>>({})
const currentFormDefinition = ref<any>(null)
const formRendererRef = ref<InstanceType<typeof FormRenderer> | null>(null)

// --- Node config ---
const fieldPermissions = ref<any[]>([])
const buttonConfig = ref<ButtonConfigItem[]>([])
const commentList = ref<any[]>([])
const approvalComment = ref('')

// --- Sub-dialogs ---
const userSelectOpen = ref(false)
const userSelectMultiple = ref(false)
const backNodeOpen = ref(false)
const pendingAction = ref('')

// Default buttons when no buttonConfig
const DEFAULT_BUTTONS: ButtonConfigItem[] = [
  { buttonType: 'approve', enabled: true, label: '通过' },
  { buttonType: 'rejectPrev', enabled: true, label: '退回上一步' }
]

// 后端返回的额外字段
const canWithdraw = ref(false)
const isResubmit = ref(false)

const hasForm = computed(() => currentFormSchema.value.length > 0)

const hasEditableFields = computed(() => {
  if (!fieldPermissions.value || fieldPermissions.value.length === 0) return hasForm.value
  return fieldPermissions.value.some((fp: any) => fp.permission === 'editable' || fp.permission === 'required')
})

const activeButtons = computed(() => {
  let cfg = buttonConfig.value && buttonConfig.value.length > 0 ? buttonConfig.value : DEFAULT_BUTTONS
  return cfg.filter(b => {
    if (!b.enabled) return false
    // 撤回按钮仅在 canWithdraw=true 时可见
    if (b.buttonType === 'withdraw' && !canWithdraw.value) return false
    return true
  }).map(b => {
    let label = b.label || getDefaultLabel(b.buttonType)
    // isResubmit 时，approve 按钮文案替换为"重新提交"（仅 label 未被自定义时）
    if (b.buttonType === 'approve' && isResubmit.value && label === getDefaultLabel('approve')) {
      label = '重新提交'
    }
    return { ...b, label }
  })
})

function getButtonColor(type: string): string {
  const def = BUTTON_TYPES[type as keyof typeof BUTTON_TYPES]
  if (def) return def.color === 'default' ? '' : def.color
  return ''
}

function parseSchema(formJson: string): any[] {
  if (!formJson) return []
  try { const p = JSON.parse(formJson); return p.drawingList || [] } catch { return [] }
}
function parseFormConf(formJson: string): any {
  if (!formJson) return {}
  try { const p = JSON.parse(formJson); return p.formConf || {} } catch { return {} }
}

// --- List ---
function getList() {
  loading.value = true
  listTodoTask(queryParams.value).then(res => {
    taskList.value = res.rows
    total.value = Number(res.total) || 0
    loading.value = false
  }).catch(() => { loading.value = false })
}

// --- Open dialog ---
async function handleComplete(row: any) {
  currentTaskId.value = row.id
  currentProcessInstanceId.value = row.processInstanceId || ''
  currentAssignee.value = row.assignee || queryParams.value.userId
  historyFormData.value = []
  currentFormSchema.value = []
  currentFormConf.value = {}
  currentFormData.value = {}
  currentDetailData.value = {}
  currentFormDefinition.value = null
  fieldPermissions.value = []
  buttonConfig.value = []
  approvalComment.value = ''
  commentList.value = []
  canWithdraw.value = false
  isResubmit.value = false
  completeOpen.value = true
  formLoading.value = true

  try {
    const [formRes, commentsRes] = await Promise.all([
      getTaskForm(row.id),
      currentProcessInstanceId.value ? listComments(currentProcessInstanceId.value).catch(() => ({ data: [] })) : Promise.resolve({ data: [] })
    ])

    const data = formRes.data
    if (data) {
      // 历史表单数据（后端字段: historyData）
      if (data.historyData?.length > 0) historyFormData.value = data.historyData

      // 当前表单 Schema（后端字段: formDefinition.formJson）
      const formDef = data.formDefinition
      if (formDef && formDef.formJson) {
        currentFormDefinition.value = formDef
        const parsed = JSON.parse(formDef.formJson)
        currentFormSchema.value = parsed.drawingList || []
        currentFormConf.value = parsed.formConf || {}
      }

      // 当前表单数据：从 historyData 中提取最新一条的 formData / detailData 作为预填数据
      if (data.historyData?.length > 0) {
        const latest = data.historyData[data.historyData.length - 1]
        if (latest.formData) currentFormData.value = latest.formData
        if (latest.detailData) currentDetailData.value = latest.detailData
      }
      // Node config
      if (data.fieldPermissions) {
        try { fieldPermissions.value = JSON.parse(data.fieldPermissions) } catch { fieldPermissions.value = [] }
      }
      if (data.buttonConfig) {
        try { buttonConfig.value = migrateButtonConfig(JSON.parse(data.buttonConfig)) } catch { buttonConfig.value = [] }
      }
      // 读取后端返回的额外字段
      if (data.canWithdraw !== undefined) canWithdraw.value = !!data.canWithdraw
      if (data.isResubmit !== undefined) isResubmit.value = !!data.isResubmit
    }
    if (commentsRes.data && Array.isArray(commentsRes.data)) commentList.value = commentsRes.data
  } catch (e) {
    console.error('获取任务表单失败', e)
  } finally {
    formLoading.value = false
  }
}

// --- Collect form data ---
async function collectFormData(): Promise<{ formData: Record<string, any>; detailData: Record<string, any[]> } | null> {
  if (!hasEditableFields.value || !formRendererRef.value) return { formData: {}, detailData: {} }
  const valid = await formRendererRef.value.validate()
  if (!valid) return null
  return formRendererRef.value.getFormData()
}

function buildAuthBase() {
  return {
    taskId: currentTaskId.value,
    assignee: currentAssignee.value,
    formDefinitionId: currentFormDefinition.value?.id,
  }
}

// --- Unified button handler ---
async function handleButtonAction(buttonType: string) {
  // 所有退回/撤回操作前弹出二次确认
  const confirmTypes = ['approve', 'submit', 'rejectPrev', 'rejectStart', 'rejectTo', 'withdraw', 'terminate']
  if (confirmTypes.includes(buttonType)) {
    const label = getDefaultLabel(buttonType)
    try {
      await ElMessageBox.confirm(`确认执行「${label}」操作？`, '确认', { type: 'warning' })
    } catch { return }
  }

  // 需要用户选择的操作
  if (['transfer', 'delegate'].includes(buttonType)) {
    pendingAction.value = buttonType
    userSelectMultiple.value = false
    userSelectOpen.value = true
    return
  }
  if (['addSignBefore', 'addSignAfter'].includes(buttonType)) {
    pendingAction.value = buttonType
    userSelectMultiple.value = true
    userSelectOpen.value = true
    return
  }
  if (buttonType === 'copy') {
    pendingAction.value = 'copy'
    userSelectMultiple.value = true
    userSelectOpen.value = true
    return
  }

  // 退回指定节点：弹出节点选择对话框
  if (buttonType === 'rejectTo') {
    pendingAction.value = 'rejectTo'
    backNodeOpen.value = true
    return
  }

  // 直接执行的操作
  actionLoading.value = true
  try {
    const fd = await collectFormData()
    if (fd === null) { actionLoading.value = false; return }

    switch (buttonType) {
      case 'approve':
        await advanceTask({
          ...buildAuthBase(), authType: '通过', authMassage: approvalComment.value,
          formData: fd.formData, detailData: fd.detailData, map: {}
        })
        break
      case 'submit':
        // 提交：走通过接口，名称不同
        await advanceTask({
          ...buildAuthBase(), authType: '提交', authMassage: approvalComment.value,
          formData: fd.formData, detailData: fd.detailData, map: {}
        })
        break
      case 'rejectPrev':
        // 退回上一步：jumpType=0，无需选节点
        await flowFreeJump({
          ...buildAuthBase(), authType: '退回上一步', authMassage: approvalComment.value,
          jumpType: '0', formData: fd.formData, detailData: fd.detailData
        })
        break
      case 'rejectStart':
        // 退回发起人：jumpType=1，无需选节点
        await flowFreeJump({
          ...buildAuthBase(), authType: '退回发起人', authMassage: approvalComment.value,
          jumpType: '1', formData: fd.formData, detailData: fd.detailData
        })
        break
      case 'withdraw':
        // 撤回：jumpType=0
        await flowFreeJump({
          ...buildAuthBase(), authType: '撤回', authMassage: approvalComment.value,
          jumpType: '0'
        })
        break
      case 'terminate':
        await deleteFlow(currentProcessInstanceId.value)
        break
      case 'save':
        await saveFormData({
          processInstanceId: currentProcessInstanceId.value,
          taskId: currentTaskId.value,
          formDefinitionId: currentFormDefinition.value?.id,
          formData: fd.formData, detailData: fd.detailData
        })
        ElMessage.success('暂存成功')
        actionLoading.value = false
        return // 暂存不关闭对话框
      case 'claim':
        await claimTask(currentTaskId.value, currentAssignee.value)
        break
    }
    ElMessage.success('操作成功')
    completeOpen.value = false
    getList()
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    actionLoading.value = false
  }
}

// --- 退回指定节点：选择节点后执行 ---
async function onBackNodeSelected(nodeKey: string) {
  actionLoading.value = true
  try {
    const fd = await collectFormData()
    if (fd === null) { actionLoading.value = false; return }
    await flowFreeJump({
      ...buildAuthBase(), authType: '退回指定节点', authMassage: approvalComment.value,
      jumpType: '2', taskDefinitionKey: nodeKey,
      formData: fd.formData, detailData: fd.detailData
    })
    ElMessage.success('退回成功')
    completeOpen.value = false
    getList()
  } catch (e: any) {
    ElMessage.error(e.message || '退回失败')
  } finally {
    actionLoading.value = false
  }
}

// --- User selected (transfer/delegate/addSign/copy) ---
async function onUserSelected(users: any[]) {
  if (!users.length) return
  actionLoading.value = true
  try {
    const action = pendingAction.value
    const userId = String(users[0].userId || users[0].userName)
    const userIds = users.map(u => String(u.userId || u.userName))

    switch (action) {
      case 'transfer':
        await transferFlowTask({ ...buildAuthBase(), authType: '转办', authMassage: approvalComment.value, transferUserId: userId })
        break
      case 'delegate':
        await delegateFlowTask({ ...buildAuthBase(), authType: '委托', authMassage: approvalComment.value, delegateUserId: userId })
        break
      case 'addSignBefore':
        await addMultiInstance({ ...buildAuthBase(), authType: '前加签', authMassage: approvalComment.value, assigneeList: userIds, type: 'before' })
        break
      case 'addSignAfter':
        await addMultiInstance({ ...buildAuthBase(), authType: '后加签', authMassage: approvalComment.value, assigneeList: userIds, type: 'after' })
        break
      case 'copy':
        await copyTask({ taskId: currentTaskId.value, userIds, comment: approvalComment.value })
        break
    }
    ElMessage.success('操作成功')
    completeOpen.value = false
    getList()
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    actionLoading.value = false
  }
}

onMounted(() => {
  loadCategoryTree()
  getList()
})
</script>

<style scoped lang="scss">
.history-form-section {
  margin-bottom: 16px; padding: 8px 12px;
  background: var(--el-fill-color-lighter); border-radius: 4px;
}
.action-buttons {
  display: flex; flex-wrap: wrap; gap: 8px;
  justify-content: flex-end; margin-top: 16px; padding-top: 12px;
  border-top: 1px solid var(--el-border-color-lighter);
}
</style>
