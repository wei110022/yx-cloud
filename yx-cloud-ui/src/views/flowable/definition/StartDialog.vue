<template>
  <el-dialog
    :title="`启动流程 - ${processName}`"
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    :width="hasForm ? '800px' : '500px'"
    append-to-body
    destroy-on-close
  >
    <div v-loading="formLoading">
      <!-- 有表单：渲染动态表单 -->
      <template v-if="hasForm">
        <FormRenderer
          ref="formRendererRef"
          :schema="formSchema"
          :form-conf="formConf"
        />
      </template>
      <!-- 无表单：简单确认 -->
      <template v-else-if="!formLoading">
        <el-result icon="info" title="该流程未配置启动表单" sub-title="点击提交直接启动流程" />
      </template>

      <!-- 审批流程预览 -->
      <div v-if="previewNodes.length > 0" class="process-preview">
        <el-divider content-position="left">审批流程</el-divider>
        <ApprovalTimeline :nodes="previewNodes" mode="nodes" :hide-comments="true" :hide-status="true" />
      </div>
    </div>
    <template #footer>
      <div class="dialog-footer">
        <!-- 发起页固定显示"提交"和"暂存"按钮，不受 node_config 控制 -->
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">提 交</el-button>
        <el-button :loading="saveLoading" @click="handleSave" v-if="hasForm">暂 存</el-button>
        <el-button @click="$emit('update:visible', false)">取 消</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { getStartForm } from '@/api/flowable/definition'
import { startInstance } from '@/api/flowable/instance'
import { saveFormData } from '@/api/form/data'
import { getProcessPreview } from '@/api/approval/cards'
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'
import ApprovalTimeline from '@/views/approval/components/ApprovalTimeline.vue'
import useUserStore from '@/store/modules/user'

const props = defineProps<{
  visible: boolean
  processDefinitionKey: string
  processName: string
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
  (e: 'success'): void
}>()

const formRendererRef = ref<InstanceType<typeof FormRenderer> | null>(null)
const formLoading = ref(false)
const submitLoading = ref(false)
const saveLoading = ref(false)
const userStore = useUserStore()

// 表单定义数据
const formDefinition = ref<any>(null)
const formSchema = ref<any[]>([])
const formConf = ref<any>({})

const hasForm = computed(() => formSchema.value.length > 0)

// 流程预览节点
const previewNodes = ref<any[]>([])

/** 加载启动表单 */
async function loadStartForm() {
  formLoading.value = true
  formDefinition.value = null
  formSchema.value = []
  formConf.value = {}
  previewNodes.value = []

  try {
    const res = await getStartForm(props.processDefinitionKey)
    const data = res.data
    if (data && data.formJson) {
      formDefinition.value = data
      const parsed = JSON.parse(data.formJson)
      formSchema.value = parsed.drawingList || []
      formConf.value = parsed.formConf || {}
    }
  } catch (e) {
    console.error('获取启动表单失败', e)
  }

  // 加载流程预览
  try {
    const previewRes = await getProcessPreview(props.processDefinitionKey)
    previewNodes.value = (previewRes.data || []).filter(
      (n: any) => n.nodeType?.includes('UserTask') || n.nodeType?.includes('StartEvent') || n.nodeType?.includes('EndEvent')
    )
  } catch (e) {
    console.warn('加载流程预览失败', e)
  }

  formLoading.value = false
}

/** 提交：校验必填 → 保存表单 → 启动流程 → 更新状态为"审批中" */
async function handleSubmit() {
  submitLoading.value = true
  try {
    const startReq: any = {
      processDefinitionKey: props.processDefinitionKey,
    }

    if (hasForm.value && formRendererRef.value) {
      // ① 校验必填字段
      const valid = await formRendererRef.value.validate()
      if (!valid) {
        submitLoading.value = false
        return
      }
      const { formData, detailData } = formRendererRef.value.getFormData()

      startReq.formDefinitionId = formDefinition.value.id
      startReq.formData = formData
      startReq.detailData = detailData
    }

    // ② 启动流程（后端会保存表单数据并更新状态为"审批中"）
    try {
      await startInstance(startReq)
    } catch (startErr: any) {
      ElMessage.warning('流程启动失败，请重试')
      submitLoading.value = false
      return
    }

    // ③ 启动成功
    ElMessage.success('提交成功')
    emit('update:visible', false)
    emit('success')
  } catch (e: any) {
    ElMessage.error(e.message || '提交失败')
  } finally {
    submitLoading.value = false
  }
}

/** 暂存：仅保存表单数据，状态保持"草稿" */
async function handleSave() {
  if (!hasForm.value || !formRendererRef.value) return
  saveLoading.value = true
  try {
    const { formData, detailData } = formRendererRef.value.getFormData()
    await saveFormData({
      processDefinitionKey: props.processDefinitionKey,
      formDefinitionId: formDefinition.value.id,
      formData,
      detailData,
      submitUser: userStore.name,
      deptId: userStore.deptId,
      deptName: userStore.deptName,
      status: 'draft'
    })
    ElMessage.success('暂存成功')
  } catch (e: any) {
    ElMessage.error('暂存失败：' + (e.message || '未知错误'))
  } finally {
    saveLoading.value = false
  }
}

watch(() => props.visible, (val) => {
  if (val) {
    loadStartForm()
  }
})
</script>
