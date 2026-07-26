<template>
  <div class="panel-tab__content" v-loading="loading">
    <!-- 未绑定表单提示 -->
    <div v-if="!formDefinitionId" class="no-form-tip">
      <el-icon :size="16"><WarningFilled /></el-icon>
      <span>请先在表单配置中关联表单</span>
    </div>

    <template v-else>
      <!-- 模板选择 -->
      <div class="btn-toolbar">
        <el-select v-model="currentTemplate" size="small" placeholder="选择模板" @change="applyTemplate" style="width: 180px;">
          <el-option v-for="t in BUTTON_TEMPLATES" :key="t.name"
            :label="`${t.name}（${t.enabledTypes.length}个按钮）`" :value="t.name" />
          <el-option v-if="isCustom" label="自定义" value="__custom__" disabled />
        </el-select>
        <el-button size="small" type="warning" plain @click="resetToDefault">重置</el-button>
      </div>

      <!-- 已添加按钮列表 -->
      <el-table :data="enabledButtons" border size="small" style="margin-top: 8px;">
        <el-table-column label="按钮名称" width="110" align="center">
          <template #default="{ row }">{{ getDefaultLabel(row.buttonType) }}</template>
        </el-table-column>
        <el-table-column label="别名" min-width="120">
          <template #default="{ row }">
            <el-input v-model="row.label" size="small" :placeholder="getDefaultLabel(row.buttonType)"
              @blur="onLabelBlur(row)" @change="doSave" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="60" align="center">
          <template #default="{ row }">
            <el-button link type="danger" size="small" @click="removeButton(row.buttonType)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="enabledButtons.length === 0" class="empty-tip">暂无按钮，请从下方添加</div>

      <!-- 添加按钮 -->
      <div class="add-btn-row">
        <el-select v-model="addButtonType" size="small" placeholder="选择要添加的按钮" style="flex: 1;">
          <el-option v-for="opt in availableButtons" :key="opt.buttonType"
            :label="getDefaultLabel(opt.buttonType)" :value="opt.buttonType" />
        </el-select>
        <el-button size="small" type="primary" plain :disabled="!addButtonType" @click="addButton">添加</el-button>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { WarningFilled } from '@element-plus/icons-vue'
import { getNodeConfig } from '@/api/flowable/nodeConfig'
import { BUTTON_TYPES, BUTTON_TEMPLATES, getDefaultLabel, migrateButtonConfig } from '@/constants/buttonTypes'

interface ButtonConfigItem { buttonType: string; enabled: boolean; label: string }
interface Props {
  processDefinitionKey: string; nodeId: string; nodeType: string; formDefinitionId: string | null
  /** 父组件内存暂存的按钮配置（JSON 字符串），优先于后端 API */
  cachedButtonConfig?: string | null
}

const props = defineProps<Props>()
const emit = defineEmits<{ (e: 'configChange', payload: { buttonConfig: string }): void }>()

const loading = ref(false)
const currentTemplate = ref('')
const isCustom = ref(false)
const addButtonType = ref('')

// 所有可用按钮类型（过滤掉 save）
const ALL_BUTTON_TYPES = Object.entries(BUTTON_TYPES)
  .filter(([key]) => key !== 'save')
  .map(([key, val]) => ({ buttonType: key, label: val.label }))

// 当前已添加的按钮列表（只存启用的）
const buttonList = ref<ButtonConfigItem[]>([])

// 已启用的按钮
const enabledButtons = computed(() => buttonList.value.filter(b => b.enabled))

// 可添加的按钮（未在列表中启用的）
const availableButtons = computed(() => {
  const enabledSet = new Set(enabledButtons.value.map(b => b.buttonType))
  return ALL_BUTTON_TYPES.filter(t => !enabledSet.has(t.buttonType))
})

function getButtonColor(type: string): string {
  return BUTTON_TYPES[type as keyof typeof BUTTON_TYPES]?.color || 'default'
}

function onLabelBlur(btn: ButtonConfigItem) {
  if (!btn.label || !btn.label.trim()) {
    btn.label = getDefaultLabel(btn.buttonType)
    doSave()
  }
}

// 添加按钮
function addButton() {
  if (!addButtonType.value) return
  const existing = buttonList.value.find(b => b.buttonType === addButtonType.value)
  if (existing) {
    existing.enabled = true
    existing.label = getDefaultLabel(existing.buttonType)
  } else {
    buttonList.value.push({ buttonType: addButtonType.value, enabled: true, label: getDefaultLabel(addButtonType.value) })
  }
  addButtonType.value = ''
  detectTemplate()
  doSave()
}

// 删除按钮
function removeButton(buttonType: string) {
  const idx = buttonList.value.findIndex(b => b.buttonType === buttonType)
  if (idx !== -1) {
    buttonList.value[idx].enabled = false
  }
  detectTemplate()
  doSave()
}

// 默认配置
function getDefaultButtons(): ButtonConfigItem[] {
  return ALL_BUTTON_TYPES.map(t => ({
    buttonType: t.buttonType, enabled: ['approve', 'rejectPrev'].includes(t.buttonType),
    label: t.label
  }))
}

// 加载已有配置
async function loadData() {
  if (!props.formDefinitionId || !props.processDefinitionKey || !props.nodeId) { buttonList.value = []; return }
  loading.value = true
  try {
    let saved: ButtonConfigItem[] | null = null

    // 优先从父组件传入的内存暂存读取
    if (props.cachedButtonConfig) {
      try { saved = migrateButtonConfig(typeof props.cachedButtonConfig === 'string' ? JSON.parse(props.cachedButtonConfig) : props.cachedButtonConfig) } catch { /* ignore */ }
    }

    // 内存无数据时从后端 API 加载
    if (!saved) {
      try {
        const res = await getNodeConfig(props.processDefinitionKey, props.nodeId)
        if (res.data?.buttonConfig) { saved = migrateButtonConfig(JSON.parse(res.data.buttonConfig)) }
      } catch { /* 无已有配置 */ }
    }

    if (saved && saved.length > 0) {
      const savedMap = new Map(saved.map(b => [b.buttonType, b]))
      buttonList.value = ALL_BUTTON_TYPES.map(t => ({
        buttonType: t.buttonType,
        enabled: savedMap.get(t.buttonType)?.enabled ?? false,
        label: savedMap.get(t.buttonType)?.label || t.label
      }))
    } else {
      buttonList.value = getDefaultButtons()
    }
    detectTemplate()
  } catch (e) {
    console.error('加载按钮配置失败', e)
    buttonList.value = getDefaultButtons()
  } finally {
    loading.value = false
    if (buttonList.value.length > 0) doSave()
  }
}

function detectTemplate() {
  const enabledTypes = new Set(buttonList.value.filter(b => b.enabled).map(b => b.buttonType))
  for (const t of BUTTON_TEMPLATES) {
    const tSet = new Set(t.enabledTypes)
    if (enabledTypes.size === tSet.size && [...enabledTypes].every(x => tSet.has(x))) {
      currentTemplate.value = t.name; isCustom.value = false; return
    }
  }
  currentTemplate.value = '__custom__'; isCustom.value = true
}

function applyTemplate(name: string) {
  const tpl = BUTTON_TEMPLATES.find(t => t.name === name)
  if (!tpl) return
  const enabledSet = new Set(tpl.enabledTypes)
  buttonList.value.forEach(b => { b.enabled = enabledSet.has(b.buttonType); b.label = getDefaultLabel(b.buttonType) })
  isCustom.value = false; doSave()
}

function doSave() { emit('configChange', { buttonConfig: JSON.stringify(buttonList.value) }) }

function resetToDefault() { buttonList.value = getDefaultButtons(); detectTemplate(); doSave() }

watch(() => [props.processDefinitionKey, props.nodeId, props.formDefinitionId], () => loadData(), { immediate: true })
</script>

<style scoped>
.no-form-tip { display: flex; align-items: center; gap: 6px; padding: 16px; color: #909399; font-size: 13px; }
.btn-toolbar { display: flex; align-items: center; gap: 8px; padding: 4px 0; }
.empty-tip { text-align: center; color: #c0c4cc; font-size: 13px; padding: 12px 0; }
.add-btn-row { display: flex; align-items: center; gap: 8px; margin-top: 8px; }
</style>
