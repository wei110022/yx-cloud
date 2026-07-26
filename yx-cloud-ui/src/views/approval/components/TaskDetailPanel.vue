<template>
  <div class="task-detail-panel">
    <div v-if="!selectedTask" class="empty-state">
      <el-empty description="请选择一个任务查看详情" />
    </div>
    
    <div v-else-if="loading" class="loading-state">
      <el-skeleton :rows="10" animated />
    </div>
    
    <div v-else class="detail-content">
      <!-- 顶部：流程名称 -->
      <div class="detail-header">
        <h3 class="process-title">{{ displayTitle }}</h3>
        <div class="process-meta">
          <!-- 草稿：只展示提交人和保存时间 -->
          <template v-if="isDraft">
            <span class="meta-item"><span class="meta-label">提交人：</span>{{ displayInitiator }}</span>
            <span class="meta-sep">·</span>
            <span class="meta-item"><span class="meta-label">保存时间：</span>{{ displayTime }}</span>
            <span class="meta-sep">·</span>
            <el-tag type="info" size="small">草稿</el-tag>
          </template>
          <!-- 非草稿：展示任务号、提交人、提交时间、状态 -->
          <template v-else>
            <span class="meta-item"><span class="meta-label">任务号：</span>{{ taskDetail?.processInstanceId || selectedTask?.processInstanceId || '' }}</span>
            <span class="meta-sep">·</span>
            <span class="meta-item"><span class="meta-label">提交人：</span>{{ displayInitiator }}</span>
            <span class="meta-sep">·</span>
            <span class="meta-item"><span class="meta-label">提交时间：</span>{{ displayTime }}</span>
            <span class="meta-sep">·</span>
            <el-tag :type="getStatusType(taskDetail?.status || selectedTask?.status)" size="small">
              {{ getStatusText(taskDetail?.status || selectedTask?.status) }}
            </el-tag>
          </template>
        </div>
      </div>

      <!-- 表单数据 -->
      <div v-if="formSchema.length > 0" class="detail-section">
        <h4 class="section-title">表单数据</h4>
        <FormRenderer
          ref="formRendererRef"
          :schema="formSchema"
          :form-conf="formConf"
          :data="formData"
          :detail-data="detailData"
          :field-permissions="fieldPermissions"
          :readonly="isReadonly"
        />
      </div>
      
      <!-- 审批流程时间线（非草稿：运行态；草稿：静态预览） -->
      <div v-if="showTimeline" class="detail-section">
        <h4 class="section-title">审批流程</h4>
        <ApprovalTimeline
          v-if="!isDraft && taskDetail?.processNodes?.length"
          :nodes="taskDetail!.processNodes"
          mode="nodes"
        />
        <!-- 草稿/发起：静态预览 -->
        <ApprovalTimeline
          v-else-if="isDraft && previewNodes.length > 0"
          :nodes="previewNodes"
          mode="nodes"
          :hide-comments="true"
          :hide-status="true"
        />
      </div>
      
      <!-- 草稿：提交和删除按钮 -->
      <div v-if="isDraft" class="detail-section draft-buttons-section">
        <div class="draft-buttons">
          <el-button type="primary" :loading="submitting" @click="handleDraftSubmit">提交</el-button>
          <el-button type="danger" plain @click="handleDraftDelete">删除草稿</el-button>
        </div>
      </div>

      <!-- 审批按钮：只展示配置的按钮，没有配置则不展示 -->
      <div v-if="showApprovalButtons" class="detail-section approval-buttons-section">
        <ApprovalButtons
          :buttons="taskDetail!.buttons"
          :task-id="taskDetail!.taskId || selectedTask?.taskId || ''"
          :process-instance-id="taskDetail!.processInstanceId || selectedTask?.processInstanceId || ''"
          :category="approvalStore.currentCategory"
          :get-form-data="getFormDataForApproval"
          :has-editable-fields="hasEditableFields"
          @action-complete="handleActionComplete"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useApprovalStore } from '../store/approval'
import { CategoryType } from '../types/approval'
import type { TaskDetailVO, ProcessNodeVO } from '../types/approval'
import ApprovalTimeline from './ApprovalTimeline.vue'
import ApprovalButtons from './ApprovalButtons.vue'
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'
import { getTodoDetail, getInstanceDetail, getProcessPreview, deleteDraft } from '@/api/approval/cards'
import { getTaskForm, getInstanceForm } from '@/api/flowable/task'
import { startInstance } from '@/api/flowable/instance'
import { getStartForm } from '@/api/flowable/definition'
import { getFormDataDetail, getDraftDetail } from '@/api/form/data'
import useUserStore from '@/store/modules/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getStatusType, getStatusText } from '../utils/statusHelper'

const approvalStore = useApprovalStore()
const userStore = useUserStore()

const selectedTask = computed(() => approvalStore.selectedTask)
const taskDetail = ref<TaskDetailVO | null>(null)
const loading = ref(false)
const submitting = ref(false)
const formRendererRef = ref()

// 表单相关
const formSchema = ref<any[]>([])
const formConf = ref<any>({})
const formData = ref<Record<string, any>>({})
const detailData = ref<Record<string, any[]>>({})
const fieldPermissions = ref<any[]>([])

// 流程预览节点（草稿用）
const previewNodes = ref<ProcessNodeVO[]>([])

// 草稿表单定义（提交时需要）
const draftFormDefinition = ref<any>(null)

// 是否草稿分类
const isDraft = computed(() => approvalStore.currentCategory === CategoryType.MY_DRAFT)

// 待办和草稿可编辑，其他只读
const isReadonly = computed(() => {
  const cat = approvalStore.currentCategory
  return cat !== CategoryType.TODO && cat !== CategoryType.MY_DRAFT
})

// 展示标题
const displayTitle = computed(() => {
  return taskDetail?.value?.processName || taskDetail?.value?.processDefinitionName
    || selectedTask.value?.processName || selectedTask.value?.processDefinitionName || '-'
})

// 展示发起人
const displayInitiator = computed(() => {
  return taskDetail?.value?.initiatorName || taskDetail?.value?.initiator
    || selectedTask.value?.initiatorName || selectedTask.value?.initiator || '-'
})

// 展示时间
const displayTime = computed(() => {
  const time = taskDetail?.value?.startTime || selectedTask.value?.startTime
  if (!time) return '-'
  if (typeof time === 'string') return time
  if (typeof time === 'number') return new Date(time).toLocaleString('zh-CN')
  return String(time)
})

// 是否展示时间线
const showTimeline = computed(() => {
  if (isDraft.value) return previewNodes.value.length > 0
  return taskDetail.value?.processNodes?.length
})

// 是否展示审批按钮（草稿不展示，草稿有自己的提交按钮）
const showApprovalButtons = computed(() => {
  if (isDraft.value) return false
  if (!taskDetail.value?.buttons || taskDetail.value.buttons.length === 0) return false
  const category = approvalStore.currentCategory
  if (category === CategoryType.TODO || category === CategoryType.DONE || category === CategoryType.MY_STARTED) return true
  return false
})

// 审批操作完成后刷新
const handleActionComplete = async (action: string) => {
  approvalStore.triggerRefresh()
  taskDetail.value = null
  resetForm()
  approvalStore.selectTask(undefined as any)
}

// 为 ApprovalButtons 提供获取表单数据的函数
const getFormDataForApproval = () => {
  if (!formRendererRef.value) return null
  try {
    const { formData: fd, detailData: dd } = formRendererRef.value.getFormData()
    return {
      formData: fd,
      detailData: dd,
      formDefinitionId: draftFormDefinition.value?.id || undefined
    }
  } catch {
    return null
  }
}

// 是否有可编辑字段（决定是否显示暂存按钮）
const hasEditableFields = computed(() => {
  if (!fieldPermissions.value || fieldPermissions.value.length === 0) return false
  return fieldPermissions.value.some((fp: any) => fp.permission === 'editable' || fp.permission === 'required')
})

// 草稿提交
const handleDraftSubmit = async () => {
  if (formRendererRef.value) {
    try {
      const valid = await formRendererRef.value.validate()
      if (!valid) return
    } catch { return }
  }

  submitting.value = true
  try {
    const task = selectedTask.value
    const processKey = task?.processDefinitionKey
    if (!processKey) {
      ElMessage.error('流程定义Key缺失，无法提交')
      return
    }

    const startReq: any = {
      processDefinitionKey: processKey,
      submitUser: userStore.name,
    }

    if (formRendererRef.value) {
      const { formData: fd, detailData: dd } = formRendererRef.value.getFormData()
      startReq.formData = fd
      startReq.detailData = dd
      if (draftFormDefinition.value) {
        startReq.formDefinitionId = draftFormDefinition.value.id
      }
    }

    await startInstance(startReq)

    // 提交成功后删除草稿
    if (task?.id) {
      try { await deleteDraft(task.id, userStore.name) } catch {}
    }

    ElMessage.success('提交成功')
    approvalStore.triggerRefresh()
    taskDetail.value = null
    resetForm()
    approvalStore.selectTask(undefined as any)
  } catch (e: any) {
    ElMessage.error('提交失败：' + (e.message || '未知错误'))
  } finally {
    submitting.value = false
  }
}

// 草稿删除
const handleDraftDelete = async () => {
  try {
    await ElMessageBox.confirm('确认删除该草稿？', '提示', { type: 'warning' })
  } catch { return }

  const task = selectedTask.value
  if (!task?.id) return

  try {
    await deleteDraft(task.id, userStore.name)
    ElMessage.success('删除成功')
    approvalStore.triggerRefresh()
    taskDetail.value = null
    resetForm()
    approvalStore.selectTask(undefined as any)
  } catch (e: any) {
    ElMessage.error('删除失败：' + (e.message || '未知错误'))
  }
}

const resetForm = () => {
  formSchema.value = []
  formConf.value = {}
  formData.value = {}
  detailData.value = {}
  fieldPermissions.value = []
  previewNodes.value = []
  draftFormDefinition.value = null
}

// 监听任务选择变化
watch(selectedTask, async (task) => {
  if (!task) {
    taskDetail.value = null
    resetForm()
    return
  }
  await loadTaskDetail(task)
}, { immediate: true })

// 加载任务详情
const loadTaskDetail = async (task: any) => {
  loading.value = true
  resetForm()
  try {
    const userId = userStore.name

    if (isDraft.value) {
      // 草稿：不调用后端详情接口，直接用卡片数据 + 加载表单
      taskDetail.value = {
        processName: task.processName,
        processDefinitionKey: task.processDefinitionKey,
        initiator: task.initiator,
        initiatorName: task.initiatorName,
        startTime: task.startTime,
        status: '草稿',
        processNodes: [],
        buttons: [],
      } as any

      // 加载草稿表单数据
      await loadDraftFormData(task)

      // 加载流程预览或历史节点
      if (task.processInstanceId) {
        // 有 processInstanceId（撤回产生的草稿）：加载历史执行节点，展示实际走过的状态
        try {
          const detailRes = await getInstanceDetail(task.processInstanceId, userId, 'myStarted')
          if (detailRes.data?.processNodes?.length) {
            previewNodes.value = detailRes.data.processNodes
          }
        } catch {
          // 降级：加载静态预览
          if (task.processDefinitionKey) {
            try {
              const previewRes = await getProcessPreview(task.processDefinitionKey)
              previewNodes.value = (previewRes.data || []).filter(
                (n: any) => n.nodeType?.includes('UserTask') || n.nodeType?.includes('StartEvent') || n.nodeType?.includes('EndEvent')
              )
            } catch {}
          }
        }
      } else if (task.processDefinitionKey) {
        // 无 processInstanceId（纯草稿，未提交过）：加载静态预览
        try {
          const previewRes = await getProcessPreview(task.processDefinitionKey)
          previewNodes.value = (previewRes.data || []).filter(
            (n: any) => n.nodeType?.includes('UserTask') || n.nodeType?.includes('StartEvent') || n.nodeType?.includes('EndEvent')
          )
        } catch {}
      }
    } else {
      // 非草稿：调用后端详情接口
      let response
      if (approvalStore.currentCategory === CategoryType.TODO) {
        response = await getTodoDetail(task.taskId, userId)
      } else {
        response = await getInstanceDetail(task.processInstanceId, userId, approvalStore.currentCategory)
      }
      taskDetail.value = response.data
      approvalStore.setTaskDetail(response.data)

      // 加载表单数据
      if (task.taskId) {
        await loadFormData(task.taskId, task.processInstanceId)
      } else if (task.processInstanceId) {
        // "我发起的"等没有 taskId 的场景，通过 processInstanceId 获取表单
        await loadFormDataByInstance(task.processInstanceId)
      }
    }
  } catch (error) {
    console.error('加载任务详情失败:', error)
  } finally {
    loading.value = false
  }
}

// 加载草稿表单数据
const loadDraftFormData = async (task: any) => {
  if (!task.processDefinitionKey) return

  try {
    // 1. 加载表单定义（通过 processDefinitionKey 获取启动表单）
    const formRes = await getStartForm(task.processDefinitionKey)
    const formDef = formRes.data
    if (formDef && formDef.formJson) {
      draftFormDefinition.value = formDef
      const parsed = JSON.parse(formDef.formJson)
      formSchema.value = parsed.drawingList || []
      formConf.value = parsed.formConf || {}
    }

    // 2. 加载草稿保存的表单数据
    // 有 processInstanceId（撤回产生的草稿）：按 processInstanceId 查询
    // 无 processInstanceId（纯新建草稿）：按草稿记录 id 查询
    try {
      let detailRes: any = null
      if (task.processInstanceId) {
        detailRes = await getFormDataDetail(task.processInstanceId)
      } else if (task.id) {
        detailRes = await getDraftDetail(task.id)
      }
      const data = detailRes?.data
      if (data) {
        // 如果接口返回了 formJson，优先用它（保证和保存时的 schema 一致）
        if (data.formJson) {
          const parsed = JSON.parse(data.formJson)
          formSchema.value = parsed.drawingList || []
          formConf.value = parsed.formConf || {}
        }
        // 回显表单填写的值
        if (data.formData) {
          formData.value = typeof data.formData === 'string' ? JSON.parse(data.formData) : data.formData
        }
        if (data.detailData) {
          detailData.value = typeof data.detailData === 'string' ? JSON.parse(data.detailData) : data.detailData
        }
      }
    } catch (e) {
      console.warn('加载草稿表单数据失败:', e)
    }
  } catch (e) {
    console.warn('加载草稿表单数据失败:', e)
  }
}

// 加载表单数据（复用 TaskController 的 getTaskForm 接口）
const loadFormData = async (taskId: string, processInstanceId: string) => {
  try {
    const res = await getTaskForm(taskId)
    const data = res.data
    if (!data) return

    const formDef = data.formDefinition
    if (formDef && formDef.formJson) {
      draftFormDefinition.value = formDef
      const parsed = JSON.parse(formDef.formJson)
      formSchema.value = parsed.drawingList || []
      formConf.value = parsed.formConf || {}
    }

    const historyData = data.historyData
    if (historyData && Array.isArray(historyData) && historyData.length > 0) {
      const latest = historyData[historyData.length - 1]
      if (latest.formData) {
        formData.value = typeof latest.formData === 'string' ? JSON.parse(latest.formData) : latest.formData
      }
      if (latest.detailData) {
        detailData.value = typeof latest.detailData === 'string' ? JSON.parse(latest.detailData) : latest.detailData
      }
    }

    if (data.fieldPermissions) {
      const perms = typeof data.fieldPermissions === 'string' ? JSON.parse(data.fieldPermissions) : data.fieldPermissions
      fieldPermissions.value = Array.isArray(perms) ? perms : []
    }
  } catch (e) {
    console.warn('加载表单数据失败:', e)
  }
}

// 按 processInstanceId 加载表单数据（"我发起的"等无 taskId 场景）
const loadFormDataByInstance = async (processInstanceId: string) => {
  try {
    const res = await getInstanceForm(processInstanceId)
    const data = res.data
    if (!data) return

    const formDef = data.formDefinition
    if (formDef && formDef.formJson) {
      draftFormDefinition.value = formDef
      const parsed = JSON.parse(formDef.formJson)
      formSchema.value = parsed.drawingList || []
      formConf.value = parsed.formConf || {}
    }

    const historyData = data.historyData
    if (historyData && Array.isArray(historyData) && historyData.length > 0) {
      const latest = historyData[historyData.length - 1]
      if (latest.formData) {
        formData.value = typeof latest.formData === 'string' ? JSON.parse(latest.formData) : latest.formData
      }
      if (latest.detailData) {
        detailData.value = typeof latest.detailData === 'string' ? JSON.parse(latest.detailData) : latest.detailData
      }
    }
  } catch (e) {
    console.warn('按流程实例加载表单数据失败:', e)
  }
}
</script>

<style scoped>
.task-detail-panel { height: 100%; overflow-y: auto; padding: 16px; }
.task-detail-panel::-webkit-scrollbar { width: 6px; }
.task-detail-panel::-webkit-scrollbar-track { background: transparent; }
.task-detail-panel::-webkit-scrollbar-thumb { background: var(--el-border-color); border-radius: 3px; }
.task-detail-panel::-webkit-scrollbar-thumb:hover { background: var(--el-border-color-darker); }
.empty-state, .loading-state { padding: 60px 20px; display: flex; align-items: center; justify-content: center; min-height: 300px; }
.detail-content { display: flex; flex-direction: column; gap: 20px; }
.detail-header { padding-bottom: 16px; border-bottom: 1px solid var(--el-border-color-lighter); }
.process-title { margin: 0 0 8px 0; font-size: 18px; font-weight: 600; color: var(--el-text-color-primary); }
.process-meta { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; font-size: 13px; color: var(--el-text-color-secondary); }
.meta-sep { color: var(--el-border-color); }
.meta-label { color: var(--el-text-color-regular); }
.detail-section { padding-bottom: 16px; border-bottom: 1px solid var(--el-border-color-lighter); }
.detail-section:last-child { border-bottom: none; }
.section-title { margin: 0 0 12px 0; font-size: 15px; font-weight: 600; color: var(--el-text-color-primary); }
.approval-buttons-section { border-bottom: none; padding-top: 8px; }
.draft-buttons-section { border-bottom: none; padding-top: 8px; }
.draft-buttons { display: flex; gap: 12px; }
</style>
