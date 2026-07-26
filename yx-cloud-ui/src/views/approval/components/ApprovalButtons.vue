<template>
  <div class="approval-buttons">
    <!-- 意见/原因输入 -->
    <div class="comment-input">
      <el-input
        v-model="comment"
        type="textarea"
        :rows="2"
        :placeholder="commentPlaceholder"
        maxlength="500"
        show-word-limit
      />
    </div>

    <!-- 操作按钮 -->
    <div class="buttons-container">
      <template v-for="button in visibleButtons" :key="button.buttonCode">
        <el-tooltip
          v-if="!button.enabled && button.disableReason"
          :content="button.disableReason"
          placement="top"
        >
          <span>
            <el-button
              :type="button.buttonType"
              disabled
            >
              {{ button.buttonName }}
            </el-button>
          </span>
        </el-tooltip>
        <el-button
          v-else
          :type="button.buttonType"
          :disabled="!button.enabled || loading"
          :loading="loading && currentAction === button.buttonCode"
          @click="handleClick(button)"
        >
          {{ button.buttonName }}
        </el-button>
      </template>
    </div>

    <!-- 退回节点选择对话框 -->
    <el-dialog v-model="backNodeDialogVisible" title="选择退回节点" width="400px" append-to-body>
      <el-radio-group v-model="selectedBackNode" class="back-node-list">
        <el-radio
          v-for="node in backNodes"
          :key="node.id"
          :value="node.id"
          class="back-node-item"
        >
          {{ node.name }}
        </el-radio>
      </el-radio-group>
      <template #footer>
        <el-button @click="backNodeDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedBackNode" @click="confirmBack">确定</el-button>
      </template>
    </el-dialog>

    <!-- 用户选择对话框（转办/委托/加签/抄送） -->
    <el-dialog v-model="userDialogVisible" :title="userDialogTitle" width="500px" append-to-body>
      <el-form :inline="true" @submit.prevent="searchUsers">
        <el-form-item>
          <el-input v-model="userSearchKey" placeholder="请输入用户名搜索" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchUsers">搜索</el-button>
        </el-form-item>
      </el-form>
      <!-- 单选模式（转办/委托） -->
      <el-radio-group v-if="userSelectMode === 'single'" v-model="selectedUserId" class="user-list">
        <el-radio
          v-for="user in userList"
          :key="user.userId"
          :value="String(user.userId)"
          class="user-item"
        >
          {{ user.nickName }}（{{ user.userName }}）
        </el-radio>
      </el-radio-group>
      <!-- 多选模式（加签/抄送） -->
      <el-checkbox-group v-else v-model="selectedUserIds" class="user-list">
        <el-checkbox
          v-for="user in userList"
          :key="user.userId"
          :value="String(user.userId)"
          class="user-item"
        >
          {{ user.nickName }}（{{ user.userName }}）
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :disabled="userSelectMode === 'single' ? !selectedUserId : selectedUserIds.length === 0"
          @click="confirmUserSelect"
        >
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import type { ButtonConfigVO } from '../types/approval'
import { ElMessage, ElMessageBox } from 'element-plus'
import { advanceTask, flowFreeJump, delegateFlowTask, transferFlowTask, addMultiInstance, getBackNodes, copyTask, deleteFlow } from '@/api/flowable/flow'
import { withdrawProcess, rejectTerminateProcess, approverWithdraw } from '@/api/approval/cards'
import { saveFormData } from '@/api/form/data'
import { listUser } from '@/api/system/user'
import useUserStore from '@/store/modules/user'

const props = defineProps<{
  buttons: ButtonConfigVO[]
  taskId: string
  processInstanceId: string
  category?: string
  getFormData?: () => { formData: Record<string, any>; detailData: Record<string, any[]> } | null
  hasEditableFields?: boolean
}>()

const emit = defineEmits<{
  (e: 'action-complete', action: string): void
}>()

const loading = ref(false)
const currentAction = ref<string>('')
const comment = ref('')

// 根据分类动态显示输入框提示
const commentPlaceholder = computed(() => {
  if (props.category === 'myStarted') return '请输入撤回原因'
  if (props.category === 'done') return '请输入撤回原因'
  return '请输入审批意见'
})

// 退回节点相关
const backNodeDialogVisible = ref(false)
const backNodes = ref<any[]>([])
const selectedBackNode = ref('')

// 用户选择相关
const userDialogVisible = ref(false)
const userDialogTitle = ref('')
const userSelectMode = ref<'single' | 'multiple'>('single')
const userSearchKey = ref('')
const userList = ref<any[]>([])
const selectedUserId = ref('')
const selectedUserIds = ref<string[]>([])
// 记录当前用户选择对应的操作类型
const pendingUserAction = ref('')

// 可见的按钮（包含禁用按钮，禁用按钮展示 tooltip 提示原因）
const visibleButtons = computed(() => {
  const buttons = props.buttons
    .filter(btn => btn.visible !== false)
    .sort((a, b) => a.order - b.order)

  // 有可编辑字段时，自动插入暂存按钮（在所有按钮最前面）
  if (props.hasEditableFields) {
    const hasSave = buttons.some(btn => btn.buttonCode === 'save')
    if (!hasSave) {
      buttons.unshift({
        buttonCode: 'save',
        buttonName: '暂存',
        buttonType: '',
        enabled: true,
        visible: true,
        order: -1
      } as any)
    }
  }

  return buttons
})

// 处理按钮点击
const handleClick = async (button: ButtonConfigVO) => {
  const action = button.buttonCode
  switch (action) {
    case 'approve':
    case 'submit':
      await handleApprove()
      break
    case 'rejectPrev':
    case 'rejectStart':
    case 'rejectTo':
      await handleReject(action)
      break
    case 'transfer':
      openUserDialog('转办', 'single', 'transfer')
      break
    case 'delegate':
      openUserDialog('委托', 'single', 'delegate')
      break
    case 'addSignBefore':
    case 'addSignAfter':
      openUserDialog('加签', 'multiple', action)
      break
    case 'copy':
      openUserDialog('抄送', 'multiple', 'copy')
      break
    case 'withdraw':
      await handleWithdraw()
      break
    case 'save':
      await handleSave()
      break
    case 'terminate':
      await handleTerminate()
      break
    case 'rejectTerminate':
      await handleRejectTerminate()
      break
    default:
      ElMessage.warning(`未知操作: ${action}`)
  }
}

// 通过
const handleApprove = async () => {
  loading.value = true
  currentAction.value = 'approve'
  try {
    const reqData: any = {
      taskId: props.taskId,
      authType: 'approve',
      authMassage: comment.value || '同意'
    }
    // 携带表单数据（用户可能修改了可编辑字段）
    if (props.getFormData) {
      const data = props.getFormData()
      if (data) {
        reqData.formData = data.formData
        reqData.detailData = data.detailData
        reqData.formDefinitionId = data.formDefinitionId
      }
    }
    await advanceTask(reqData)
    ElMessage.success('审批通过')
    comment.value = ''
    emit('action-complete', 'approve')
  } catch (error: any) {
    ElMessage.error(error?.message || '操作失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}

// 暂存（只保存表单数据，不推进流程）
const handleSave = async () => {
  if (!props.getFormData) return
  const data = props.getFormData()
  if (!data || (!data.formData || Object.keys(data.formData).length === 0)) {
    ElMessage.warning('没有可保存的表单数据')
    return
  }
  loading.value = true
  currentAction.value = 'save'
  try {
    await saveFormData({
      processInstanceId: props.processInstanceId,
      formDefinitionId: data.formDefinitionId,
      formData: data.formData,
      detailData: data.detailData,
      comment: comment.value || undefined
    })
    ElMessage.success('暂存成功')
  } catch (error: any) {
    ElMessage.error(error?.message || '暂存失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}

// 退回 — 根据类型处理
const handleReject = async (rejectType: string) => {
  loading.value = true
  currentAction.value = rejectType
  try {
    if (rejectType === 'rejectPrev') {
      // 退回上一步：获取可退回节点，默认选第一个（即上一步）
      const res = await getBackNodes(props.taskId)
      const nodes = res.data || []
      if (nodes.length === 0) {
        ElMessage.warning('没有可退回的节点')
        return
      }
      // 直接退回到上一步（第一个节点）
      await flowFreeJump({
        taskId: props.taskId,
        taskDefinitionKey: nodes[0].id,
        jumpType: '2',
        authType: 'reject',
        authMassage: comment.value || '退回上一步'
      })
      ElMessage.success('已退回上一步')
      comment.value = ''
      emit('action-complete', 'reject')
    } else if (rejectType === 'rejectStart') {
      // 退回发起人：获取可退回节点，选最早的节点
      const res = await getBackNodes(props.taskId)
      const nodes = res.data || []
      if (nodes.length === 0) {
        ElMessage.warning('没有可退回的节点')
        return
      }
      // 退回到最后一个节点（即最早的，发起人节点）
      const startNode = nodes[nodes.length - 1]
      await flowFreeJump({
        taskId: props.taskId,
        taskDefinitionKey: startNode.id,
        jumpType: '2',
        authType: 'reject',
        authMassage: comment.value || '退回发起人'
      })
      ElMessage.success('已退回发起人')
      comment.value = ''
      emit('action-complete', 'reject')
    } else {
      // rejectTo：退回指定节点，弹出选择框
      const res = await getBackNodes(props.taskId)
      backNodes.value = res.data || []
      if (backNodes.value.length === 0) {
        ElMessage.warning('没有可退回的节点')
        return
      }
      selectedBackNode.value = backNodes.value[0]?.id || ''
      backNodeDialogVisible.value = true
    }
  } catch (error: any) {
    ElMessage.error(error?.message || '退回失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}

// 确认退回
const confirmBack = async () => {
  if (!selectedBackNode.value) return
  loading.value = true
  currentAction.value = 'reject'
  try {
    await flowFreeJump({
      taskId: props.taskId,
      taskDefinitionKey: selectedBackNode.value,
      jumpType: '2',
      authType: 'reject',
      authMassage: comment.value || '退回'
    })
    ElMessage.success('已退回')
    comment.value = ''
    backNodeDialogVisible.value = false
    emit('action-complete', 'reject')
  } catch (error: any) {
    ElMessage.error(error?.message || '退回失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}

// 打开用户选择对话框
const openUserDialog = (title: string, mode: 'single' | 'multiple', action: string) => {
  userDialogTitle.value = `选择${title}人员`
  userSelectMode.value = mode
  pendingUserAction.value = action
  selectedUserId.value = ''
  selectedUserIds.value = []
  userSearchKey.value = ''
  userList.value = []
  userDialogVisible.value = true
  searchUsers()
}

// 搜索用户
const searchUsers = async () => {
  try {
    const res = await listUser({ userName: userSearchKey.value, pageNum: 1, pageSize: 50 })
    userList.value = res.rows || []
  } catch (error: any) {
    ElMessage.error('查询用户失败')
  }
}

// 确认用户选择
const confirmUserSelect = async () => {
  const action = pendingUserAction.value
  loading.value = true
  currentAction.value = action
  try {
    switch (action) {
      case 'transfer':
        await transferFlowTask({
          taskId: props.taskId,
          transferUserId: selectedUserId.value,
          authType: 'transfer',
          authMassage: comment.value || '转办'
        })
        ElMessage.success('转办成功')
        break
      case 'delegate':
        await delegateFlowTask({
          taskId: props.taskId,
          delegateUserId: selectedUserId.value,
          authType: 'delegate',
          authMassage: comment.value || '委托'
        })
        ElMessage.success('委托成功')
        break
      case 'addSignBefore':
      case 'addSignAfter':
        await addMultiInstance({
          taskId: props.taskId,
          addMultiInstanceUsers: selectedUserIds.value,
          authType: 'addSign',
          authMassage: comment.value || (action === 'addSignBefore' ? '前加签' : '后加签')
        })
        ElMessage.success('加签成功')
        break
      case 'copy':
        await copyTask({
          taskId: props.taskId,
          userIds: selectedUserIds.value,
          comment: comment.value || '抄送'
        })
        ElMessage.success('抄送成功')
        break
    }
    comment.value = ''
    userDialogVisible.value = false
    emit('action-complete', action)
  } catch (error: any) {
    ElMessage.error(error?.message || '操作失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}

// 撤回 — 区分发起人撤回和审批人撤回
const handleWithdraw = async () => {
  try {
    await ElMessageBox.confirm('确认撤回该审批？', '提示', {
      type: 'warning',
      confirmButtonText: '确认撤回',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  loading.value = true
  currentAction.value = 'withdraw'
  try {
    if (props.category === 'myStarted') {
      // 发起人撤回
      const userId = useUserStore().name
      await withdrawProcess(props.processInstanceId, userId, comment.value || undefined)
      ElMessage.success('撤回成功')
    } else if (props.category === 'done') {
      // 审批人撤回
      const userId = useUserStore().name
      await approverWithdraw(props.processInstanceId, userId, comment.value || undefined)
      ElMessage.success('撤回成功')
    } else {
      // 待办中的撤回（原有逻辑）
      await flowFreeJump({
        taskId: props.taskId,
        jumpType: '3',
        authType: 'withdraw',
        authMassage: comment.value || '撤回'
      })
      ElMessage.success('已撤回')
    }
    comment.value = ''
    emit('action-complete', 'withdraw')
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.msg || error?.message || '撤回失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}

// 终止流程
const handleTerminate = async () => {
  try {
    await ElMessageBox.confirm('确认终止该流程？终止后不可恢复。', '提示', {
      type: 'warning',
      confirmButtonText: '确认终止',
      cancelButtonText: '取消'
    })
  } catch {
    return // 用户取消
  }
  loading.value = true
  currentAction.value = 'terminate'
  try {
    await deleteFlow(props.processInstanceId)
    ElMessage.success('流程已终止')
    comment.value = ''
    emit('action-complete', 'terminate')
  } catch (error: any) {
    ElMessage.error(error?.message || '终止失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}

// 驳回终止
const handleRejectTerminate = async () => {
  try {
    await ElMessageBox.confirm('确认驳回终止该流程？流程将被终止，表单数据将保存为发起人草稿。', '提示', {
      type: 'warning',
      confirmButtonText: '确认驳回终止',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  loading.value = true
  currentAction.value = 'rejectTerminate'
  try {
    const userId = useUserStore().name
    await rejectTerminateProcess(props.processInstanceId, userId, comment.value || undefined)
    ElMessage.success('驳回终止成功')
    comment.value = ''
    emit('action-complete', 'rejectTerminate')
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.msg || error?.message || '驳回终止失败')
  } finally {
    loading.value = false
    currentAction.value = ''
  }
}
</script>

<style scoped>
.approval-buttons {
  padding: 16px 0;
}

.comment-input {
  margin-bottom: 12px;
}

.buttons-container {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.back-node-list,
.user-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 300px;
  overflow-y: auto;
}

.back-node-item,
.user-item {
  margin: 0 !important;
}
</style>
