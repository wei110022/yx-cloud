<template>
  <el-dialog
    v-model="dialogVisible"
    :title="`发起流程：${process?.name || ''}`"
    width="900px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div v-if="loading" class="loading-container">
      <el-skeleton :rows="10" animated />
    </div>
    
    <div v-else class="form-container">
      <el-alert
        v-if="error"
        :title="error"
        type="error"
        show-icon
        :closable="false"
        class="error-alert"
      />
      
      <!-- 表单渲染 -->
      <FormRenderer
        v-if="formSchema.length > 0"
        ref="formRendererRef"
        :schema="formSchema"
        :form-conf="formConf"
        :data="formData"
        :field-permissions="fieldPermissions"
        :readonly="false"
      />
      
      <el-empty v-else-if="!error" description="该流程未配置表单" />

      <!-- 审批流程预览 -->
      <div v-if="previewNodes.length > 0" class="process-preview">
        <el-divider content-position="left">审批流程</el-divider>
        <ApprovalTimeline :nodes="previewNodes" mode="nodes" :hide-comments="true" :hide-status="true" />
      </div>
    </div>
    
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button @click="handleSaveDraft" :loading="submitting">
          暂存草稿
        </el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          提交
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'
import { getStartForm } from '@/api/flowable/definition'
import { getProcessPreview } from '@/api/approval/cards'
import ApprovalTimeline from '@/views/approval/components/ApprovalTimeline.vue'
import type { FormProcess } from '../../types/launch'

const props = defineProps<{
  modelValue: boolean
  process: FormProcess | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'submit', data: any): void
  (e: 'save-draft', data: any): void
}>()

const formRendererRef = ref()
const loading = ref(false)
const submitting = ref(false)
const error = ref('')

// 表单数据
const formSchema = ref<any[]>([])
const formConf = ref<Record<string, any>>({})
const formData = ref<Record<string, any>>({})
const formDefinition = ref<any>(null)
const fieldPermissions = ref<any[]>([])

// 流程预览节点
const previewNodes = ref<any[]>([])
// 对话框可见性
const dialogVisible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

// 监听对话框打开
watch(() => props.modelValue, async (visible) => {
  if (visible && props.process) {
    await loadFormSchema()
  }
})

// 加载表单Schema
const loadFormSchema = async () => {
  loading.value = true
  error.value = ''
  
  try {
    const res = await getStartForm(props.process!.key)
    const data = res.data
    if (data && data.formJson) {
      formDefinition.value = data
      const parsed = JSON.parse(data.formJson)
      formSchema.value = parsed.drawingList || []
      formConf.value = parsed.formConf || {}
    } else {
      // 流程未配置表单
      formSchema.value = []
      formConf.value = {}
    }
    formData.value = {}
    fieldPermissions.value = []

    // 加载流程预览
    try {
      const previewRes = await getProcessPreview(props.process!.key)
      previewNodes.value = (previewRes.data || []).filter(
        (n: any) => n.nodeType?.includes('UserTask') || n.nodeType?.includes('StartEvent') || n.nodeType?.includes('EndEvent')
      )
    } catch (e) {
      console.warn('加载流程预览失败', e)
    }
  } catch (err: any) {
    error.value = '加载表单失败：' + (err.message || '未知错误')
  } finally {
    loading.value = false
  }
}

// 提交表单
const handleSubmit = async () => {
  if (!formRendererRef.value) return
  
  try {
    submitting.value = true
    
    // 验证表单
    const valid = await formRendererRef.value.validate()
    if (!valid) {
      error.value = '请完善表单信息'
      return
    }
    
    // 获取表单数据
    const { formData: fd, detailData: dd } = formRendererRef.value.getFormData()
    
    // 提交
    emit('submit', {
      processKey: props.process?.key,
      formData: fd,
      detailData: dd,
      formDefinitionId: formDefinition.value?.id
    })
    
    dialogVisible.value = false
  } catch (err: any) {
    error.value = '提交失败：' + (err.message || '未知错误')
  } finally {
    submitting.value = false
  }
}

// 保存草稿
const handleSaveDraft = async () => {
  if (!formRendererRef.value) return
  
  try {
    submitting.value = true
    
    // 获取表单数据
    const { formData: fd, detailData: dd } = formRendererRef.value.getFormData()
    
    // 保存草稿
    emit('save-draft', {
      processKey: props.process?.key,
      formData: fd,
      detailData: dd,
      formDefinitionId: formDefinition.value?.id
    })
    
    dialogVisible.value = false
  } catch (err: any) {
    error.value = '保存草稿失败：' + (err.message || '未知错误')
  } finally {
    submitting.value = false
  }
}

// 关闭对话框
const handleClose = () => {
  dialogVisible.value = false
  formSchema.value = []
  formConf.value = {}
  formData.value = {}
  formDefinition.value = null
  fieldPermissions.value = []
  previewNodes.value = []
  error.value = ''
}
</script>

<style scoped>
.loading-container {
  padding: 20px;
  min-height: 300px;
}

.form-container {
  max-height: 600px;
  overflow-y: auto;
  padding: 0 8px;
}

.error-alert {
  margin-bottom: 16px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
