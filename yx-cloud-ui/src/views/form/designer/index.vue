<template>
  <div class="container">
    <!-- 步骤条 -->
    <div class="wizard-steps-bar">
        <el-steps :active="wizardStep" finish-status="success" align-center>
          <el-step title="基本信息" @click="goToStep(0)" :style="{ cursor: wizardStep > 0 ? 'pointer' : 'default' }" />
          <el-step title="表单设计" @click="goToStep(1)" :style="{ cursor: wizardStep > 1 ? 'pointer' : 'default' }" />
          <el-step title="确认发布" />
        </el-steps>
      </div>

      <!-- 步骤1：基本信息 -->
      <div v-show="wizardStep === 0" class="wizard-step-content">
        <div class="wizard-basic-info">
          <el-form ref="basicFormRef" :model="basicForm" :rules="basicRules" label-width="100px" style="max-width: 500px; margin: 40px auto;">
            <el-form-item label="表单名称" prop="formName">
              <el-input v-model="basicForm.formName" placeholder="请输入表单名称" />
            </el-form-item>
            <el-form-item label="表单标识" prop="formKey">
              <el-input v-model="basicForm.formKey" placeholder="如 leave_apply" :disabled="isEdit" />
            </el-form-item>
            <el-form-item label="存储引擎" prop="engineType">
              <el-select v-model="basicForm.engineType" style="width: 100%;">
                <el-option label="表结构引擎" value="table" />
                <el-option label="JSON引擎" value="json" />
              </el-select>
            </el-form-item>
            <el-form-item label="表单描述">
              <el-input v-model="basicForm.description" type="textarea" :rows="3" placeholder="选填" />
            </el-form-item>
          </el-form>
          <div class="wizard-actions">
            <el-button type="primary" @click="wizardNext">下一步</el-button>
          </div>
        </div>
      </div>

      <!-- 步骤2：表单设计（使用 v-show 保持画布状态） -->
      <div v-show="wizardStep === 1" class="wizard-designer-wrapper">
        <div class="main-content">
          <div class="left-board">
            <div class="logo-wrapper">
              <div class="logo">
                <img :src="logo" alt="logo"> Form Designer
              </div>
            </div>
            <el-scrollbar class="left-scrollbar">
              <div class="components-list">
                <div class="components-title">
                  <svg-icon icon-class="component" />输入型组件
                </div>
                <draggable class="components-draggable" :list="inputComponents"
                  :group="{ name: 'componentsGroup', pull: 'clone', put: false }" :clone="cloneComponent"
                  draggable=".components-item" :sort="false" @end="onEnd" item-key="label">
                  <template #item="{ element, index }">
                    <div :key="index" class="components-item" @click="addComponent(element)">
                      <div class="components-body">
                        <svg-icon :icon-class="element.tagIcon" />
                        {{ element.label }}
                      </div>
                    </div>
                  </template>
                </draggable>
                <div class="components-title">
                  <svg-icon icon-class="component" />选择型组件
                </div>
                <draggable class="components-draggable" :list="selectComponents"
                  :group="{ name: 'componentsGroup', pull: 'clone', put: false }" :clone="cloneComponent"
                  draggable=".components-item" :sort="false" @end="onEnd" item-key="label">
                  <template #item="{ element, index }">
                    <div :key="index" class="components-item" @click="addComponent(element)">
                      <div class="components-body">
                        <svg-icon :icon-class="element.tagIcon" />
                        {{ element.label }}
                      </div>
                    </div>
                  </template>
                </draggable>
                <div class="components-title">
                  <svg-icon icon-class="component" /> 布局型组件
                </div>
                <draggable class="components-draggable" :list="layoutComponents"
                  :group="{ name: 'componentsGroup', pull: 'clone', put: false }" :clone="cloneComponent"
                  draggable=".components-item" :sort="false" @end="onEnd" item-key="label">
                  <template #item="{ element, index }">
                    <div :key="index" class="components-item" @click="addComponent(element)">
                      <div class="components-body">
                        <svg-icon :icon-class="element.tagIcon" />
                        {{ element.label }}
                      </div>
                    </div>
                  </template>
                </draggable>
              </div>
            </el-scrollbar>
          </div>

          <div class="center-board">
            <div class="action-bar">
              <el-button icon="View" text @click="handleWizardPreviewForm">预览页面</el-button>
              <el-button icon="Grid" text @click="handleWizardPreviewTable">预览表结构</el-button>
              <el-button class="delete-btn" icon="Delete" text @click="empty" type="danger">
                清空
              </el-button>
            </div>
            <el-scrollbar class="center-scrollbar">
              <el-row class="center-board-row" :gutter="formConf.gutter">
                <el-form :size="formConf.size" :label-position="formConf.labelPosition" :disabled="formConf.disabled"
                  :label-width="formConf.labelWidth + 'px'">
                  <draggable class="drawing-board" :list="drawingList" :animation="150" group="componentsGroup"
                    item-key="label">
                    <template #item="{ element, index }">
                      <draggable-item :key="element.renderKey" :drawing-list="drawingList" :element="element" :index="index"
                        :active-id="activeId" :form-conf="formConf" @activeItem="activeFormItem" @copyItem="drawingItemCopy"
                        @deleteItem="drawingItemDelete" />
                    </template>
                  </draggable>
                  <div v-show="!drawingList.length" class="empty-info">
                    从左侧拖入或点选组件进行表单设计
                  </div>
                </el-form>
              </el-row>
            </el-scrollbar>
          </div>

          <right-panel :active-data="activeData" :form-conf="formConf" :show-field="!!drawingList.length"
            @tag-change="tagChange" />
        </div>
        <div class="wizard-actions wizard-actions--designer">
          <el-button @click="wizardPrev">上一步</el-button>
          <el-button type="primary" @click="wizardNext">下一步</el-button>
        </div>
      </div>

      <!-- 步骤3：确认发布 -->
      <div v-show="wizardStep === 2" class="wizard-step-content">
        <div class="wizard-confirm">
          <el-descriptions title="表单信息摘要" :column="2" border style="margin-bottom: 20px;">
            <el-descriptions-item label="表单名称">{{ basicForm.formName }}</el-descriptions-item>
            <el-descriptions-item label="表单标识">{{ basicForm.formKey }}</el-descriptions-item>
            <el-descriptions-item label="存储引擎">{{ basicForm.engineType === 'table' ? '表结构引擎' : 'JSON引擎' }}</el-descriptions-item>
            <el-descriptions-item label="字段数量">{{ fieldCount }} 个</el-descriptions-item>
            <el-descriptions-item v-if="basicForm.description" label="描述" :span="2">{{ basicForm.description }}</el-descriptions-item>
          </el-descriptions>

          <!-- 表单预览 -->
          <div class="wizard-preview-section">
            <h4 style="margin-bottom: 12px;">表单预览</h4>
            <div class="wizard-preview-box">
              <FormRenderer
                v-if="drawingList.length > 0"
                :schema="drawingList"
                :form-conf="formConf"
                :readonly="true"
              />
              <div v-else style="text-align: center; color: #999; padding: 40px 0;">
                暂无表单字段
              </div>
            </div>
          </div>

          <div class="wizard-actions">
            <el-button @click="wizardPrev">上一步</el-button>
            <el-button type="primary" :loading="publishLoading" @click="handlePublish">{{ isEdit ? '保存' : '发布' }}</el-button>
          </div>
        </div>
      </div>

    <!-- 表单预览弹窗 -->
    <FormPreview v-model="formPreviewVisible" :form-definition-id="formDefinitionId" />
    <!-- 表结构预览弹窗 -->
    <TablePreview v-model="tablePreviewVisible" :form-definition-id="formDefinitionId" />

    <!-- 步骤向导：预览页面弹窗（基于内存 drawingList） -->
    <el-dialog v-model="wizardPreviewFormVisible" title="预览页面" width="800px" destroy-on-close>
      <FormRenderer
        v-if="drawingList.length > 0"
        :schema="drawingList"
        :form-conf="formConf"
        :readonly="true"
      />
      <div v-else style="text-align: center; color: #999; padding: 40px 0;">
        暂无表单数据
      </div>
    </el-dialog>

    <!-- 步骤向导：预览表结构弹窗（基于内存 drawingList，模拟后端 TablePreview 展示方式） -->
    <el-dialog v-model="wizardPreviewTableVisible" title="表结构预览" width="900px" destroy-on-close>
      <!-- JSON 引擎提示 -->
      <el-alert
        v-if="basicForm.engineType === 'json' || engineType === 'json'"
        title="当前使用 JSON 引擎，不会创建物理表"
        type="info"
        show-icon
        :closable="false"
        style="margin-bottom: 16px;"
      />

      <template v-if="wizardTablePreview">
        <!-- 主表 -->
        <div v-if="wizardTablePreview.mainTable" style="margin-bottom: 24px;">
          <h4 style="margin: 0 0 8px 0;">主表：{{ wizardTablePreview.mainTable.tableName }}</h4>

          <div style="margin-bottom: 12px;">
            <span style="font-weight: 500; color: #606266;">固定字段</span>
            <el-table :data="wizardTablePreview.mainTable.fixedColumns" border size="small" style="margin-top: 4px;">
              <el-table-column prop="columnName" label="列名" />
              <el-table-column prop="columnType" label="列类型" />
              <el-table-column prop="comment" label="注释" />
            </el-table>
          </div>

          <div>
            <span style="font-weight: 500; color: #606266;">业务字段</span>
            <el-table :data="wizardTablePreview.mainTable.bizColumns" border size="small" style="margin-top: 4px;">
              <el-table-column prop="columnName" label="列名" />
              <el-table-column prop="columnType" label="列类型" />
              <el-table-column prop="comment" label="注释" />
            </el-table>
            <div v-if="!wizardTablePreview.mainTable.bizColumns?.length" style="color: #999; font-size: 13px; padding: 8px 0;">
              暂无业务字段
            </div>
          </div>
        </div>

        <!-- 明细表 -->
        <div v-for="detail in wizardTablePreview.detailTables" :key="detail.detailKey" style="margin-bottom: 24px;">
          <h4 style="margin: 0 0 8px 0;">明细表：{{ detail.tableName }}</h4>

          <div style="margin-bottom: 12px;">
            <span style="font-weight: 500; color: #606266;">固定字段</span>
            <el-table :data="detail.fixedColumns" border size="small" style="margin-top: 4px;">
              <el-table-column prop="columnName" label="列名" />
              <el-table-column prop="columnType" label="列类型" />
              <el-table-column prop="comment" label="注释" />
            </el-table>
          </div>

          <div>
            <span style="font-weight: 500; color: #606266;">业务字段</span>
            <el-table :data="detail.bizColumns" border size="small" style="margin-top: 4px;">
              <el-table-column prop="columnName" label="列名" />
              <el-table-column prop="columnType" label="列类型" />
              <el-table-column prop="comment" label="注释" />
            </el-table>
            <div v-if="!detail.bizColumns?.length" style="color: #999; font-size: 13px; padding: 8px 0;">
              暂无业务字段
            </div>
          </div>
        </div>
      </template>

      <div v-else style="text-align: center; color: #999; padding: 40px 0;">
        暂无预览数据
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import draggable from "vuedraggable/dist/vuedraggable.common"
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import logo from '@/assets/logo/logo.png'
import { inputComponents, selectComponents, layoutComponents, formConf as formConfData } from '@/components/FormEngine/config'
import { ElMessage, ElMessageBox } from 'element-plus'
import DraggableItem from '@/components/FormEngine/DraggableItem.vue'
import RightPanel from '@/components/FormEngine/RightPanel.vue'
import FormPreview from '@/components/FormEngine/FormPreview.vue'
import TablePreview from '@/components/FormEngine/TablePreview.vue'
import FormRenderer from '@/components/FormEngine/FormRenderer.vue'
import { createFormDefinition, updateFormDefinition, getFormDefinition } from '@/api/form/definition'
import { getFormRelations } from '@/api/flowable/nodeConfig'

const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance()

// --- 顶部表单元数据 ---
const formName = ref<string>('')
const formKey = ref<string>('')
const engineType = ref<string>('table')
const formDefinitionId = ref<string | undefined>(undefined)
const syncStatus = ref<string>('unsynced')
const isEdit = computed(() => !!route.params.id)
const engineTypeDisabled = computed(() => syncStatus.value === 'synced' || syncStatus.value === 'need_update')

// --- 步骤向导状态（新建和编辑统一使用步骤向导） ---
const showWizard = ref(true)
// 编辑模式初始跳到步骤2（表单设计），新建模式从步骤1 开始
const wizardStep = ref<number>(isEdit.value ? 1 : 0)
const publishLoading = ref<boolean>(false)
const basicFormRef = ref<FormInstance>()

// 步骤1 基本信息表单
const basicForm = reactive({
  formName: '',
  formKey: '',
  engineType: 'table',
  description: '',
})

// 步骤1 校验规则
const formKeyRegex = /^[a-z_][a-z0-9_]*$/
const basicRules = reactive<FormRules>({
  formName: [{ required: true, message: '请输入表单名称', trigger: 'blur' }],
  formKey: [
    { required: true, message: '请输入表单标识', trigger: 'blur' },
    { pattern: formKeyRegex, message: '只允许小写字母、数字、下划线，且不能以数字开头', trigger: 'blur' },
  ],
})

// 字段数量统计（步骤3 摘要用）
const fieldCount = computed(() => {
  let count = 0
  function countFields(items: any[]) {
    items.forEach((item: any) => {
      if (item.layout === 'colFormItem') count++
      if (item.layout === 'rowFormItem' && item.children) countFields(item.children)
    })
  }
  countFields(drawingList.value)
  return count
})

// 步骤导航
async function wizardNext() {
  if (wizardStep.value === 0) {
    // 校验步骤1 必填
    if (!basicFormRef.value) return
    try {
      await basicFormRef.value.validate()
    } catch {
      return
    }
    // 同步到顶部变量（编辑模式共用）
    formName.value = basicForm.formName
    formKey.value = basicForm.formKey
    engineType.value = basicForm.engineType
    wizardStep.value = 1
  } else if (wizardStep.value === 1) {
    wizardStep.value = 2
  }
}

function wizardPrev() {
  if (wizardStep.value > 0) {
    wizardStep.value--
  }
}

// 点击已完成步骤回退
function goToStep(step: number) {
  if (step < wizardStep.value) {
    wizardStep.value = step
  }
}

// 步骤3 发布
async function handlePublish() {
  // 校验 vModel
  const vModelSet = new Set<string>()
  const detailKeySet = new Set<string>()
  let validationError = ''

  function validateItems(items: any[], parentDetailKey?: string) {
    for (const item of items) {
      if (item.layout === 'colFormItem' && item.tag !== 'el-button') {
        if (!item.vModel || !item.vModel.trim()) {
          validationError = `字段"${item.label || '未命名'}"的字段标识（vModel）不能为空`
          return false
        }
        if (!vModelRegex.test(item.vModel)) {
          validationError = `字段"${item.label}"的字段标识"${item.vModel}"格式不正确`
          return false
        }
        const key = parentDetailKey ? `${parentDetailKey}.${item.vModel}` : item.vModel
        if (vModelSet.has(key)) {
          validationError = `字段标识"${item.vModel}"重复`
          return false
        }
        vModelSet.add(key)
      }
      if (item.layout === 'rowFormItem' && item.type === 'detail') {
        if (!item.detailKey || !item.detailKey.trim()) {
          validationError = `明细表"${item.label || '未命名'}"的明细标识不能为空`
          return false
        }
        if (detailKeySet.has(item.detailKey)) {
          validationError = `明细标识"${item.detailKey}"重复`
          return false
        }
        detailKeySet.add(item.detailKey)
        if (Array.isArray(item.children)) {
          if (!validateItems(item.children, item.detailKey)) return false
        }
      }
      if (item.layout === 'rowFormItem' && item.type !== 'detail' && Array.isArray(item.children)) {
        if (!validateItems(item.children, parentDetailKey)) return false
      }
    }
    return true
  }

  if (!validateItems(drawingList.value)) {
    ElMessage.warning(validationError)
    return
  }

  const formJson = JSON.stringify({ drawingList: drawingList.value, formConf: formConf.value })

  publishLoading.value = true
  try {
    if (isEdit.value && formDefinitionId.value) {
      // 编辑模式：检查是否被流程引用
      let hasRelations = false
      let relationsCount = 0
      try {
        const relRes = await getFormRelations(formDefinitionId.value)
        hasRelations = relRes.data && relRes.data.length > 0
        relationsCount = relRes.data?.length || 0
      } catch {
        // 查询失败时不阻断保存
      }

      if (hasRelations) {
        try {
          await ElMessageBox.confirm(
            `该表单已被 ${relationsCount} 个流程引用，修改可能影响运行中的流程。建议另存为新表单。`,
            '表单已被引用',
            {
              confirmButtonText: '另存为新表单',
              cancelButtonText: '仍然保存',
              distinguishCancelAndClose: true,
              type: 'warning'
            }
          )
          // 用户点击"另存为新表单"
          const res = await createFormDefinition({
            name: basicForm.formName.trim() + '_副本',
            formKey: basicForm.formKey.trim() + '_copy_' + Date.now(),
            formJson,
            engineType: basicForm.engineType,
          })
          if (res.code === 200) {
            ElMessage.success('已另存为新表单')
            proxy.$tab.closePage()
            router.push(`/form/designer/${res.data.id}`)
          }
        } catch (action: any) {
          if (action === 'cancel') {
            // 用户点击"仍然保存" → 直接更新
            const res = await updateFormDefinition(formDefinitionId.value, {
              name: basicForm.formName.trim(),
              formJson,
              engineType: basicForm.engineType,
            })
            if (res.code === 200) {
              ElMessage.success('保存成功')
              if (res.data?.id) {
                formDefinitionId.value = res.data.id
              }
              syncStatus.value = res.data?.syncStatus || syncStatus.value
              proxy.$tab.closePage()
            }
          }
          // action === 'close' 关闭弹窗，不做任何操作
        }
      } else {
        // 无流程引用 → 直接更新
        const res = await updateFormDefinition(formDefinitionId.value, {
          name: basicForm.formName.trim(),
          formJson,
          engineType: basicForm.engineType,
        })
        if (res.code === 200) {
          ElMessage.success('保存成功')
          if (res.data?.id) {
            formDefinitionId.value = res.data.id
          }
          syncStatus.value = res.data?.syncStatus || syncStatus.value
          proxy.$tab.closePage()
        }
      }
    } else {
      // 新建模式：创建表单
      const res = await createFormDefinition({
        name: basicForm.formName.trim(),
        formKey: basicForm.formKey.trim(),
        formJson,
        engineType: basicForm.engineType,
      })
      if (res.code === 200) {
        ElMessage.success('发布成功')
        proxy.$tab.closePage()
      }
    }
  } catch (e: any) {
    ElMessage.error(e.message || '发布失败')
  } finally {
    publishLoading.value = false
  }
}

// --- beforeunload 防数据丢失（步骤2/3） ---
function onBeforeUnload(e: BeforeUnloadEvent) {
  if (showWizard.value && wizardStep.value >= 1 && drawingList.value.length > 0) {
    e.preventDefault()
    e.returnValue = ''
  }
}

onMounted(() => {
  window.addEventListener('beforeunload', onBeforeUnload)
  if (route.params.id) {
    loadFormDefinition(String(route.params.id))
  }
})

onUnmounted(() => {
  window.removeEventListener('beforeunload', onBeforeUnload)
})

// --- 预览弹窗 ---
const formPreviewVisible = ref<boolean>(false)
const tablePreviewVisible = ref<boolean>(false)

// --- 步骤向导预览弹窗（基于内存 drawingList） ---
const wizardPreviewFormVisible = ref<boolean>(false)
const wizardPreviewTableVisible = ref<boolean>(false)

// 步骤2 预览页面：基于内存 drawingList 直接渲染
function handleWizardPreviewForm() {
  if (!drawingList.value.length) {
    ElMessage.warning('请先添加表单字段')
    return
  }
  wizardPreviewFormVisible.value = true
}

// 步骤2 预览表结构：基于内存 drawingList 展示字段列表
function handleWizardPreviewTable() {
  if (!drawingList.value.length) {
    ElMessage.warning('请先添加表单字段')
    return
  }
  wizardPreviewTableVisible.value = true
}

// 从 drawingList 构建完整表结构预览（模拟后端 TablePreview 数据结构）
const wizardTablePreview = computed(() => {
  if (!drawingList.value.length) return null

  const currentFormKey = basicForm.formKey || formKey.value || 'untitled'

  // 主表固定字段（与后端 BizTableManager.MAIN_FIXED_PREVIEWS 保持一致）
  const mainFixedColumns = [
    { columnName: 'id', columnType: 'BIGINT NOT NULL AUTO_INCREMENT', comment: '主键' },
    { columnName: 'process_instance_id', columnType: 'VARCHAR(64)', comment: '流程实例 ID' },
    { columnName: 'process_definition_key', columnType: 'VARCHAR(200)', comment: '流程定义标识' },
    { columnName: 'status', columnType: "VARCHAR(20) DEFAULT 'draft'", comment: '流程状态' },
    { columnName: 'current_assignee', columnType: 'VARCHAR(64)', comment: '当前处理人' },
    { columnName: 'current_task_name', columnType: 'VARCHAR(200)', comment: '当前处理节点名称' },
    { columnName: 'dept_id', columnType: 'VARCHAR(64)', comment: '部门 ID' },
    { columnName: 'dept_name', columnType: 'VARCHAR(200)', comment: '部门名称' },
    { columnName: 'create_by', columnType: 'VARCHAR(64)', comment: '创建人' },
    { columnName: 'create_time', columnType: 'DATETIME DEFAULT CURRENT_TIMESTAMP', comment: '创建时间' },
    { columnName: 'update_by', columnType: 'VARCHAR(64)', comment: '最后更新人' },
    { columnName: 'update_time', columnType: 'DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP', comment: '最后更新时间' },
  ]

  // 明细表固定字段
  const detailFixedColumns = [
    { columnName: 'id', columnType: 'BIGINT NOT NULL AUTO_INCREMENT', comment: '主键' },
    { columnName: 'main_id', columnType: 'BIGINT NOT NULL', comment: '主表 ID' },
  ]

  // camelCase → snake_case 转换
  function camelToSnake(str: string) {
    return str.replace(/([A-Z])/g, '_$1').toLowerCase()
  }

  // 根据组件 tag 推断列类型（与后端 FieldMappingServiceImpl.resolveColumnType 保持一致）
  function resolveColumnType(tag: string, subType?: string) {
    if (!tag) return 'VARCHAR(500)'
    switch (tag) {
      case 'el-input':
        if (subType === 'textarea') return 'TEXT'
        return 'VARCHAR(500)'
      case 'el-input-number': return 'DECIMAL(18,4)'
      case 'el-select': return 'VARCHAR(200)'
      case 'el-cascader': return 'VARCHAR(500)'
      case 'el-radio-group': return 'VARCHAR(200)'
      case 'el-checkbox-group': return 'VARCHAR(1000)'
      case 'el-switch': return 'TINYINT(1)'
      case 'el-slider': return 'INT'
      case 'el-time-picker': return 'VARCHAR(50)'
      case 'el-date-picker':
        if (subType === 'daterange') return 'VARCHAR(100)'
        return 'DATETIME'
      case 'el-rate': return 'DECIMAL(3,1)'
      case 'el-color-picker': return 'VARCHAR(20)'
      case 'el-upload': return 'TEXT'
      default: return 'VARCHAR(500)'
    }
  }

  // 收集主表和明细表字段
  const mainBizColumns: Array<{ columnName: string; columnType: string; comment: string }> = []
  const detailTablesMap: Record<string, Array<{ columnName: string; columnType: string; comment: string }>> = {}
  const detailKeyNames: Record<string, string> = {}

  function collectFields(items: any[], detailKey?: string) {
    items.forEach((item: any) => {
      if (item.layout === 'colFormItem' && item.vModel) {
        const col = {
          columnName: camelToSnake(item.vModel),
          columnType: resolveColumnType(item.tag, item.type),
          comment: item.label || item.vModel,
        }
        if (detailKey) {
          if (!detailTablesMap[detailKey]) detailTablesMap[detailKey] = []
          detailTablesMap[detailKey].push(col)
        } else {
          mainBizColumns.push(col)
        }
      }
      if (item.layout === 'rowFormItem' && item.type === 'detail' && item.detailKey) {
        detailKeyNames[item.detailKey] = item.label || item.detailKey
        if (Array.isArray(item.children)) {
          collectFields(item.children, item.detailKey)
        }
      } else if (item.layout === 'rowFormItem' && Array.isArray(item.children)) {
        collectFields(item.children, detailKey)
      }
    })
  }
  collectFields(drawingList.value)

  const detailTables = Object.entries(detailTablesMap).map(([key, cols]) => ({
    detailKey: key,
    tableName: `form_biz_${currentFormKey}_detail_${key}`,
    fixedColumns: [...detailFixedColumns],
    bizColumns: cols,
  }))

  return {
    engineType: basicForm.engineType || engineType.value || 'table',
    mainTable: {
      tableName: `form_biz_${currentFormKey}`,
      fixedColumns: mainFixedColumns,
      bizColumns: mainBizColumns,
    },
    detailTables,
  }
})

// --- 设计器状态 ---
const drawingList = ref<any[]>([])
const idGlobal = ref<number>(100)
const activeData = ref<any>({})
const activeId = ref<number>(0)
const formConf = ref<any>({ ...formConfData })
let oldActiveId: number
let tempActiveData: any

// --- 校验正则 ---
const vModelRegex = /^[a-zA-Z_][a-zA-Z0-9_]*$/

// --- 编辑模式加载 ---
async function loadFormDefinition(id: string) {
  try {
    const res = await getFormDefinition(id)
    const def = res.data
    if (def) {
      formName.value = def.name || ''
      formKey.value = def.formKey || ''
      engineType.value = def.engineType || 'table'
      syncStatus.value = def.syncStatus || 'unsynced'
      formDefinitionId.value = def.id

      // 回填步骤1 基本信息表单
      basicForm.formName = def.name || ''
      basicForm.formKey = def.formKey || ''
      basicForm.engineType = def.engineType || 'table'
      basicForm.description = def.description || ''

      if (def.formJson) {
        const parsed = JSON.parse(def.formJson)
        drawingList.value = parsed.drawingList || []
        if (parsed.formConf) {
          formConf.value = parsed.formConf
        }
        // 计算最大 formId 以避免 ID 冲突
        let maxId = 100
        function findMaxId(list: any[]) {
          list.forEach((item: any) => {
            if (item.formId && item.formId > maxId) maxId = item.formId
            if (Array.isArray(item.children)) findMaxId(item.children)
          })
        }
        findMaxId(drawingList.value)
        idGlobal.value = maxId

        // 设置初始选中
        if (drawingList.value.length > 0) {
          activeFormItem(drawingList.value[0])
        }
      }
    }
  } catch (e) {
    ElMessage.error('加载表单定义失败')
    console.error(e)
  }
}

// 监听路由参数变化（同组件内 router.replace 不会重新触发 onMounted）
watch(() => route.params.id, (newId) => {
  if (newId) {
    loadFormDefinition(String(newId))
  }
})

// --- 保存逻辑 ---
async function handleSave() {
  // 1. 校验名称和 formKey 非空
  if (!formName.value.trim()) {
    ElMessage.warning('请输入表单名称')
    return
  }
  if (!formKey.value.trim()) {
    ElMessage.warning('请输入表单标识')
    return
  }
  // 2. 校验 formKey 格式
  if (!formKeyRegex.test(formKey.value)) {
    ElMessage.warning('表单标识只允许小写字母、数字、下划线，且不能以数字开头')
    return
  }
  // 3. 校验所有 colFormItem 的 vModel
  const vModelSet = new Set<string>()
  const detailKeySet = new Set<string>()
  let validationError = ''

  function validateItems(items: any[], parentDetailKey?: string) {
    for (const item of items) {
      if (item.layout === 'colFormItem' && item.tag !== 'el-button') {
        if (!item.vModel || !item.vModel.trim()) {
          validationError = `字段"${item.label || '未命名'}"的字段标识（vModel）不能为空`
          return false
        }
        if (!vModelRegex.test(item.vModel)) {
          validationError = `字段"${item.label}"的字段标识"${item.vModel}"格式不正确，只允许字母、数字、下划线，且不能以数字开头`
          return false
        }
        const key = parentDetailKey ? `${parentDetailKey}.${item.vModel}` : item.vModel
        if (vModelSet.has(key)) {
          validationError = `字段标识"${item.vModel}"重复，请确保${parentDetailKey ? '同一明细表内' : '主表'}字段标识唯一`
          return false
        }
        vModelSet.add(key)
      }
      if (item.layout === 'rowFormItem' && item.type === 'detail') {
        if (!item.detailKey || !item.detailKey.trim()) {
          validationError = `明细表"${item.label || '未命名'}"的明细标识（detailKey）不能为空`
          return false
        }
        if (detailKeySet.has(item.detailKey)) {
          validationError = `明细标识"${item.detailKey}"重复，请确保明细标识唯一`
          return false
        }
        detailKeySet.add(item.detailKey)
        if (Array.isArray(item.children)) {
          if (!validateItems(item.children, item.detailKey)) return false
        }
      }
      if (item.layout === 'rowFormItem' && item.type !== 'detail' && Array.isArray(item.children)) {
        if (!validateItems(item.children, parentDetailKey)) return false
      }
    }
    return true
  }

  if (!validateItems(drawingList.value)) {
    ElMessage.warning(validationError)
    return
  }

  // 5. 组装 formJson
  const formJson = JSON.stringify({ drawingList: drawingList.value, formConf: formConf.value })

  try {
    if (isEdit.value && formDefinitionId.value) {
      // 编辑模式：检查是否被流程引用
      let hasRelations = false
      try {
        const relRes = await getFormRelations(formDefinitionId.value)
        hasRelations = relRes.data && relRes.data.length > 0
      } catch {
        // 查询失败时不阻断保存
      }

      if (hasRelations) {
        // 被流程引用 → 弹窗提示另存为新表单
        try {
          await ElMessageBox.confirm(
            '该表单已被流程引用，修改可能影响运行中的流程。建议另存为新表单。',
            '表单已被引用',
            {
              confirmButtonText: '另存为新表单',
              cancelButtonText: '仍然保存',
              distinguishCancelAndClose: true,
              type: 'warning'
            }
          )
          // 用户点击"另存为新表单"
          const res = await createFormDefinition({
            name: formName.value.trim() + '_副本',
            formKey: formKey.value.trim() + '_' + Date.now(),
            formJson,
            engineType: engineType.value,
          })
          if (res.code === 200) {
            ElMessage.success('已另存为新表单')
            formDefinitionId.value = res.data?.id
            formKey.value = res.data?.formKey || formKey.value
            syncStatus.value = res.data?.syncStatus || 'unsynced'
            router.replace({ path: `/form/designer/${res.data.id}` })
          }
        } catch (action: any) {
          if (action === 'cancel') {
            // 用户点击"仍然保存" → 直接更新
            const res = await updateFormDefinition(formDefinitionId.value, {
              name: formName.value.trim(),
              formJson,
              engineType: engineType.value,
            })
            if (res.code === 200) {
              ElMessage.success('保存成功')
              syncStatus.value = res.data?.syncStatus || syncStatus.value
            }
          }
          // action === 'close' 关闭弹窗，不做任何操作
        }
      } else {
        // 无流程引用 → 直接更新
        const res = await updateFormDefinition(formDefinitionId.value, {
          name: formName.value.trim(),
          formJson,
          engineType: engineType.value,
        })
        if (res.code === 200) {
          ElMessage.success('保存成功')
          syncStatus.value = res.data?.syncStatus || syncStatus.value
        }
      }
    } else {
      // 新建模式
      const res = await createFormDefinition({
        name: formName.value.trim(),
        formKey: formKey.value.trim(),
        formJson,
        engineType: engineType.value,
      })
      if (res.code === 200) {
        ElMessage.success('创建成功')
        formDefinitionId.value = res.data?.id
        syncStatus.value = res.data?.syncStatus || 'unsynced'
        router.replace({ path: `/form/designer/${res.data.id}` })
      }
    }
  } catch (e: any) {
    ElMessage.error(e.message || '保存失败')
  }
}

// --- 预览 ---
function handlePreviewForm() {
  if (!formDefinitionId.value) {
    ElMessage.warning('请先保存表单后再预览')
    return
  }
  formPreviewVisible.value = true
}

function handlePreviewTable() {
  if (!formDefinitionId.value) {
    ElMessage.warning('请先保存表单后再预览表结构')
    return
  }
  tablePreviewVisible.value = true
}

// --- 设计器交互逻辑 ---
function activeFormItem(element: any): void {
  activeData.value = element
  activeId.value = element.formId
}

function empty(): void {
  proxy.$modal.confirm('确定要清空所有组件吗？', '提示', { type: 'warning' }).then(() => {
    idGlobal.value = 100
    drawingList.value = []
  })
}

function onEnd(obj: any): void {
  if (obj.from !== obj.to) {
    activeData.value = tempActiveData
    activeId.value = idGlobal.value
  }
}

function addComponent(item: any): void {
  const clone = cloneComponent(item)
  drawingList.value.push(clone)
  activeFormItem(clone)
}

function cloneComponent(origin: any): any {
  const clone = JSON.parse(JSON.stringify(origin)) as any
  clone.formId = ++idGlobal.value
  clone.span = formConf.value.span
  clone.renderKey = +new Date()
  if (!clone.layout) clone.layout = 'colFormItem'
  if (clone.layout === 'colFormItem') {
    clone.vModel = `field${idGlobal.value}`
    if (clone.placeholder !== undefined) {
      clone.placeholder += clone.label
    }
    tempActiveData = clone
  } else if (clone.layout === 'rowFormItem') {
    delete clone.label
    clone.componentName = `row${idGlobal.value}`
    clone.gutter = formConf.value.gutter
    tempActiveData = clone
  }
  return tempActiveData
}

function drawingItemCopy(item: any, parent: any[]): void {
  let clone = JSON.parse(JSON.stringify(item))
  clone = createIdAndKey(clone)
  parent.push(clone)
  activeFormItem(clone)
}

function createIdAndKey(item: any): any {
  item.formId = ++idGlobal.value
  item.renderKey = +new Date()
  if (item.layout === 'colFormItem') {
    item.vModel = `field${idGlobal.value}`
  } else if (item.layout === 'rowFormItem') {
    item.componentName = `row${idGlobal.value}`
  }
  if (Array.isArray(item.children)) {
    item.children = item.children.map((childItem: any) => createIdAndKey(childItem))
  }
  return item
}

function drawingItemDelete(index: number, parent: any[]): void {
  parent.splice(index, 1)
  nextTick(() => {
    const len = drawingList.value.length
    if (len) {
      activeFormItem(drawingList.value[len - 1])
    }
  })
}

function tagChange(newTag: any): void {
  let clonedTag = cloneComponent(newTag)
  clonedTag.vModel = activeData.value.vModel
  clonedTag.formId = activeId.value
  clonedTag.span = activeData.value.span
  delete activeData.value.tag
  delete activeData.value.tagIcon
  delete activeData.value.document
  Object.keys(clonedTag).forEach(key => {
    if (activeData.value[key] !== undefined
      && typeof activeData.value[key] === typeof clonedTag[key]) {
      clonedTag[key] = activeData.value[key]
    }
  })
  activeData.value = clonedTag
  updateDrawingList(clonedTag, drawingList.value)
}

function updateDrawingList(newTag: any, list: any[]): void {
  const index = list.findIndex(item => item.formId === activeId.value)
  if (index > -1) {
    list.splice(index, 1, newTag)
  } else {
    list.forEach(item => {
      if (Array.isArray(item.children)) updateDrawingList(newTag, item.children)
    })
  }
}

watch(() => activeData.value.label, (val: string, oldVal: string) => {
  if (
    activeData.value.placeholder === undefined
    || !activeData.value.tag
    || oldActiveId !== activeId.value
  ) {
    return
  }
  activeData.value.placeholder = activeData.value.placeholder.replace(oldVal, '') + val
})

watch(activeId, (val: number) => {
  oldActiveId = val
}, { immediate: true })
</script>

<style lang='scss'>
$lighterBlue: #409EFF;

.container {
  position: relative;
  width: 100%;
  background-color: var(--el-bg-color-overlay);
  height: calc(100vh - 50px - 40px);
  overflow: hidden;
  display: flex;
  flex-direction: column;

  /* 步骤向导样式 */
  .wizard-steps-bar {
    padding: 16px 40px 12px;
    border-bottom: 1px solid var(--el-border-color-extra-light);
    background: var(--el-bg-color-overlay);
    flex-shrink: 0;
  }

  .wizard-step-content {
    flex: 1;
    overflow-y: auto;
    padding: 20px;
  }

  .wizard-designer-wrapper {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;

    .main-content {
      flex: 1;
    }
  }

  .wizard-actions {
    display: flex;
    justify-content: center;
    gap: 12px;
    padding: 16px 0;

    &--designer {
      border-top: 1px solid var(--el-border-color-extra-light);
      flex-shrink: 0;
    }
  }

  .wizard-basic-info {
    max-width: 600px;
    margin: 0 auto;
  }

  .wizard-confirm {
    max-width: 800px;
    margin: 0 auto;
  }

  .wizard-preview-section {
    h4 {
      font-size: 14px;
      color: var(--el-text-color-primary);
    }
  }

  .wizard-preview-box {
    border: 1px solid var(--el-border-color-light);
    border-radius: 4px;
    padding: 16px;
    max-height: 400px;
    overflow-y: auto;
    margin-bottom: 16px;
  }

  .top-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 6px 15px;
    border-bottom: 1px solid var(--el-border-color-extra-light);
    background: var(--el-bg-color-overlay);
    flex-shrink: 0;

    .top-bar-left {
      display: flex;
      align-items: center;

      .edit-form-name {
        font-size: 15px;
        font-weight: 600;
        color: var(--el-text-color-primary);
      }

      .el-form-item {
        margin-bottom: 0;
        margin-right: 12px;
      }
    }

    .top-bar-right {
      display: flex;
      gap: 8px;
      flex-shrink: 0;
    }
  }

  .main-content {
    flex: 1;
    position: relative;
    overflow: hidden;
  }

  .left-board {
    width: 260px;
    position: absolute;
    left: 0;
    top: 0;
    height: 100%;

    .logo-wrapper {
      position: relative;
      height: 42px;
      border-bottom: 1px solid var(--el-border-color-extra-light);
      box-sizing: border-box;

      .logo {
        position: absolute;
        left: 12px;
        top: 6px;
        line-height: 30px;
        color: #00afff;
        font-weight: 600;
        font-size: 17px;
        white-space: nowrap;

        >img {
          width: 30px;
          height: 30px;
          vertical-align: top;
        }
      }
    }

    .left-scrollbar {
      .el-scrollbar__bar {
        &.is-vertical {
          width: 8px;
        }
      }

      .el-scrollbar__thumb {
        background-color: rgba(144, 147, 153, 0.5);
        border-radius: 4px;

        &:hover {
          background-color: rgba(144, 147, 153, 0.7);
        }
      }

      .el-scrollbar__wrap {
        box-sizing: border-box;
        overflow-x: hidden !important;
        margin-bottom: 0 !important;

        .components-list {
          padding: 8px;
          box-sizing: border-box;
          height: 100%;

          .components-title {
            font-size: 14px;
            margin: 6px 2px;

            .svg-icon {
              font-size: 18px;
              margin-right: 5px;
            }
          }

          .components-draggable {
            padding-bottom: 20px;

            .components-item {
              display: inline-block;
              width: 48%;
              margin: 1%;
              transition: transform 0ms !important;

              .components-body {
                padding: 8px 10px;
                background: var(--el-border-color-extra-light);
                font-size: 12px;
                cursor: move;
                border: 1px dashed var(--el-border-color-extra-light);
                border-radius: 3px;

                .svg-icon {
                  font-size: 15px;
                  margin-right: 5px;
                }

                &:hover {
                  border: 1px dashed #787be8;
                  color: #787be8;

                  .svg-icon {
                    color: #787be8;
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  .center-board {
    height: 100%;
    width: auto;
    margin: 0 350px 0 260px;
    box-sizing: border-box;

    .action-bar {
      position: relative;
      height: 42px;
      padding: 0 15px;
      box-sizing: border-box;
      border: 1px solid var(--el-border-color-extra-light);
      border-top: none;
      border-left: none;
      display: flex;
      align-items: center;
      justify-content: flex-end;

      .delete-btn {
        color: #F56C6C;
      }
    }

    .center-scrollbar {
      height: calc(100% - 42px);
      overflow: hidden;
      border-left: 1px solid var(--el-border-color-extra-light);
      border-right: 1px solid var(--el-border-color-extra-light);
      box-sizing: border-box;

      .el-scrollbar__bar {
        &.is-vertical {
          width: 8px;
        }
        &.is-horizontal {
          height: 8px;
        }
      }

      .el-scrollbar__thumb {
        background-color: rgba(144, 147, 153, 0.5);
        border-radius: 4px;

        &:hover {
          background-color: rgba(144, 147, 153, 0.7);
        }
      }

      .el-scrollbar__view {
        overflow-x: hidden;
        min-height: 100%;
        display: flex;
        flex-direction: column;
      }

      .center-board-row {
        padding: 12px 12px 15px 12px;
        box-sizing: border-box;
        flex: 1;
        display: flex;
        flex-direction: column;

        &>.el-form {
          flex: 1;
          display: flex;
          flex-direction: column;

          .drawing-board {
            flex: 1;
            min-height: 300px;
            position: relative;

            .components-body {
              padding: 0;
              margin: 0;
              font-size: 0;
            }

            .sortable-ghost {
              position: relative;
              display: block;
              overflow: hidden;

              &::before {
                content: " ";
                position: absolute;
                left: 0;
                right: 0;
                top: 0;
                height: 3px;
                background: rgb(89, 89, 223);
                z-index: 2;
              }
            }

            .components-item.sortable-ghost {
              width: 100%;
              height: 60px;
              background: var(--el-border-color-extra-light);
            }

            .active-from-item {
              &>.el-form-item {
                background: var(--el-border-color-extra-light);
                border-radius: 6px;
              }

              &>.drawing-item-copy,
              &>.drawing-item-delete {
                display: initial;
              }

              &>.component-name {
                color: $lighterBlue;
              }

              .el-input__wrapper {
                box-shadow: 0 0 0 1px var(--el-input-hover-border-color) inset;
              }
            }

            .el-form-item {
              margin-bottom: 15px;
            }
          }

          .drawing-item {
            position: relative;
            cursor: move;

            &.unfocus-bordered:not(.activeFromItem)>div:first-child {
              border: 1px dashed #ccc;
            }

            .el-form-item {
              padding: 12px 10px;
            }
          }

          .drawing-row-item {
            position: relative;
            cursor: move;
            box-sizing: border-box;
            border: 1px dashed #ccc;
            border-radius: 3px;
            padding: 0 2px;
            margin-bottom: 15px;

            .drawing-row-item {
              margin-bottom: 2px;
            }

            .el-col {
              margin-top: 22px;
            }

            .el-form-item {
              margin-bottom: 0;
            }

            .drag-wrapper {
              min-height: 80px;
              flex: 1;
              display: flex;
              flex-wrap: wrap;
            }

            &.active-from-item {
              border: 1px dashed $lighterBlue;
            }

            .component-name {
              position: absolute;
              top: 0;
              left: 0;
              font-size: 12px;
              color: #bbb;
              display: inline-block;
              padding: 0 6px;
            }
          }

          .drawing-item,
          .drawing-row-item {
            &:hover {
              &>.el-form-item {
                background: var(--el-border-color-extra-light);
                border-radius: 6px;
              }

              &>.drawing-item-copy,
              &>.drawing-item-delete {
                display: initial;
              }
            }

            &>.drawing-item-copy,
            &>.drawing-item-delete {
              display: none;
              position: absolute;
              top: -10px;
              width: 22px;
              height: 22px;
              line-height: 22px;
              text-align: center;
              border-radius: 50%;
              font-size: 12px;
              border: 1px solid;
              cursor: pointer;
              z-index: 1;
            }

            &>.drawing-item-copy {
              right: 56px;
              border-color: $lighterBlue;
              color: $lighterBlue;
              background: #fff;

              &:hover {
                background: $lighterBlue;
                color: #fff;
              }
            }

            &>.drawing-item-delete {
              right: 24px;
              border-color: #F56C6C;
              color: #F56C6C;
              background: #fff;

              &:hover {
                background: #F56C6C;
                color: #fff;
              }
            }
          }

          .empty-info {
            position: absolute;
            top: 46%;
            left: 0;
            right: 0;
            text-align: center;
            font-size: 18px;
            color: #ccb1ea;
            letter-spacing: 4px;
          }
        }
      }
    }
  }
}
</style>
