<template>
  <div class="bpmn-editor-container">
    <!-- 顶部工具栏 -->
    <div class="bpmn-toolbar">
      <div class="toolbar-left">
        <span class="model-title">{{ modelName || '未命名流程' }}</span>
      </div>
      <div class="toolbar-center">
        <el-button-group>
          <el-button size="small" @click="handleUndo" :disabled="!canUndo" title="撤销">
            <el-icon><RefreshLeft /></el-icon>
          </el-button>
          <el-button size="small" @click="handleRedo" :disabled="!canRedo" title="重做">
            <el-icon><RefreshRight /></el-icon>
          </el-button>
        </el-button-group>
        <el-divider direction="vertical" />
        <el-button size="small" @click="handleZoomIn" title="放大">
          <el-icon><ZoomIn /></el-icon>
        </el-button>
        <el-button size="small" @click="handleZoomOut" title="缩小">
          <el-icon><ZoomOut /></el-icon>
        </el-button>
        <el-button size="small" @click="handleFitView" title="适应窗口">
          <el-icon><FullScreen /></el-icon>
        </el-button>
      </div>
      <div class="toolbar-right">
        <el-button size="small" @click="handleImportXml" title="导入 XML">
          <el-icon><Upload /></el-icon> 导入
        </el-button>
        <el-button size="small" @click="handleExportXml" title="导出 XML">
          <el-icon><Download /></el-icon> 导出
        </el-button>
        <el-button size="small" type="primary" @click="handleSave" :loading="saving">
          <el-icon><Check /></el-icon> 保存
        </el-button>
        <el-button size="small" type="success" @click="handleDeploy" :loading="deploying">
          <el-icon><Upload /></el-icon> 部署
        </el-button>
      </div>
    </div>

    <!-- 主体区域 -->
    <div class="bpmn-main">
      <!-- bpmn-js 画布 -->
      <div ref="canvasRef" class="bpmn-canvas"></div>
      <!-- 右侧属性面板 -->
      <div ref="propertiesRef" class="bpmn-properties"></div>
    </div>

    <!-- 隐藏的文件输入 -->
    <input ref="fileInputRef" type="file" accept=".bpmn,.bpmn20.xml,.xml" style="display:none" @change="onFileSelected" />
  </div>
</template>

<script setup lang="ts" name="bpmn-editor">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import BpmnModeler from 'bpmn-js/lib/Modeler'
import { saveModelXml, updateModelXml, getModelXml, deployModel } from '@/api/flowable/model'
// 引入 Camunda moddle 扩展（Flowable 与 Camunda 使用相同的扩展属性格式）
import camundaModdleDescriptor from 'camunda-bpmn-moddle/resources/camunda.json'
// 引入属性面板
import {
  BpmnPropertiesPanelModule,
  BpmnPropertiesProviderModule
} from 'bpmn-js-properties-panel'
// 引入自定义 Flowable 属性提供器
import FlowablePropertiesProviderModule from './properties-provider'
// 引入属性面板样式
import '@bpmn-io/properties-panel/dist/assets/properties-panel.css'
// 引入 bpmn-js 核心样式（Palette 工具栏、元素图标等）
import 'bpmn-js/dist/assets/diagram-js.css'
import 'bpmn-js/dist/assets/bpmn-js.css'
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn-embedded.css'

const route = useRoute()

const canvasRef = ref<HTMLElement>()
const propertiesRef = ref<HTMLElement>()
const fileInputRef = ref<HTMLInputElement>()

const mode = ref<string>((route.query.mode as string) || 'create')
const modelId = ref<string>((route.query.modelId as string) || '')
const modelName = ref<string>((route.query.name as string) || '')
const modelKey = ref<string>((route.query.key as string) || '')
const modelDesc = ref<string>((route.query.description as string) || '')

const saving = ref(false)
const deploying = ref(false)
const canUndo = ref(false)
const canRedo = ref(false)

let modeler: any = null

// 默认空白 BPMN XML（函数形式，确保每次调用时读取最新的 modelKey/modelName）
function getDefaultXml() {
  const processId = modelKey.value || 'process'
  const processName = modelName.value || '新流程'
  return `<?xml version="1.0" encoding="UTF-8"?>
<definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
  xmlns:flowable="http://flowable.org/bpmn"
  xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
  xmlns:omgdc="http://www.omg.org/spec/DD/20100524/DC"
  xmlns:omgdi="http://www.omg.org/spec/DD/20100524/DI"
  typeLanguage="http://www.w3.org/2001/XMLSchema"
  expressionLanguage="http://www.w3.org/1999/XPath"
  targetNamespace="http://www.flowable.org/processdef">
  <process id="${processId}" name="${processName}" isExecutable="true">
    <startEvent id="startEvent1" name="开始" />
  </process>
  <bpmndi:BPMNDiagram id="BPMNDiagram_1">
    <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="${processId}">
      <bpmndi:BPMNShape id="_BPMNShape_StartEvent_2" bpmnElement="startEvent1">
        <omgdc:Bounds height="30.0" width="30.0" x="100.0" y="163.0" />
      </bpmndi:BPMNShape>
    </bpmndi:BPMNPlane>
  </bpmndi:BPMNDiagram>
</definitions>`
}

onMounted(async () => {
  await initModeler()
  if (mode.value === 'edit' && modelId.value) {
    await loadXml()
  } else {
    await modeler.importXML(getDefaultXml())
    modeler.get('canvas').zoom('fit-viewport')
  }
})

onBeforeUnmount(() => {
  if (modeler) {
    modeler.destroy()
    modeler = null
  }
})

async function initModeler() {
  modeler = new BpmnModeler({
    container: canvasRef.value,
    keyboard: { bindTo: document },
    // 注册 Flowable 命名空间扩展（使用 camunda-bpmn-moddle）
    moddleExtensions: {
      flowable: camundaModdleDescriptor
    },
    // 集成属性面板
    propertiesPanel: {
      parent: propertiesRef.value
    },
    additionalModules: [
      BpmnPropertiesPanelModule,
      BpmnPropertiesProviderModule,
      FlowablePropertiesProviderModule
    ]
  })

  // 监听命令栈变化，更新撤销/重做状态
  const eventBus = modeler.get('eventBus')
  eventBus.on('commandStack.changed', () => {
    const commandStack = modeler.get('commandStack')
    canUndo.value = commandStack.canUndo()
    canRedo.value = commandStack.canRedo()
  })
}

async function loadXml() {
  try {
    const res = await getModelXml(modelId.value)
    const xml = res.data
    await modeler.importXML(xml)
    modeler.get('canvas').zoom('fit-viewport')
  } catch (e) {
    ElMessage.error('加载流程图失败')
  }
}

async function getXml(): Promise<string> {
  const { xml } = await modeler.saveXML({ format: true })
  return xml
}

/** 保存 */
async function handleSave() {
  saving.value = true
  try {
    const xml = await getXml()
    if (mode.value === 'create') {
      const res = await saveModelXml({
        name: modelName.value,
        key: modelKey.value,
        description: modelDesc.value,
        xml
      })
      modelId.value = res.data
      mode.value = 'edit'
      ElMessage.success('保存成功')
    } else {
      await updateModelXml(modelId.value, xml)
      ElMessage.success('保存成功')
    }
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

/** 部署 */
async function handleDeploy() {
  if (!modelId.value) {
    ElMessage.warning('请先保存流程')
    return
  }
  await ElMessageBox.confirm(`确认要部署流程"${modelName.value}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info'
  })
  deploying.value = true
  try {
    await deployModel(modelId.value, modelName.value)
    ElMessage.success('部署成功')
  } catch (e) {
    ElMessage.error('部署失败')
  } finally {
    deploying.value = false
  }
}

/** 导出 XML */
async function handleExportXml() {
  const xml = await getXml()
  const blob = new Blob([xml], { type: 'application/xml' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${modelKey.value || 'process'}.bpmn20.xml`
  a.click()
  URL.revokeObjectURL(url)
}

/** 导入 XML */
function handleImportXml() {
  fileInputRef.value?.click()
}

async function onFileSelected(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (!file) return
  const text = await file.text()
  try {
    await modeler.importXML(text)
    modeler.get('canvas').zoom('fit-viewport')
    ElMessage.success('导入成功')
  } catch (err) {
    ElMessage.error('导入失败，请检查文件格式')
  }
  ;(e.target as HTMLInputElement).value = ''
}

/** 撤销 */
function handleUndo() {
  modeler?.get('commandStack').undo()
}

/** 重做 */
function handleRedo() {
  modeler?.get('commandStack').redo()
}

/** 放大 */
function handleZoomIn() {
  const canvas = modeler?.get('canvas')
  canvas?.zoom(canvas.zoom() * 1.2)
}

/** 缩小 */
function handleZoomOut() {
  const canvas = modeler?.get('canvas')
  canvas?.zoom(canvas.zoom() * 0.8)
}

/** 适应窗口 */
function handleFitView() {
  modeler?.get('canvas').zoom('fit-viewport')
}
</script>

<style scoped>
.bpmn-editor-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f5f5f5;
}

.bpmn-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 16px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  height: 48px;
  flex-shrink: 0;
}

.toolbar-left .model-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.toolbar-center {
  display: flex;
  align-items: center;
  gap: 4px;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.bpmn-main {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.bpmn-canvas {
  flex: 1;
  height: 100%;
  background: #fff;
}

.bpmn-properties {
  width: 300px;
  height: 100%;
  background: #fff;
  border-left: 1px solid #e4e7ed;
  overflow-y: auto;
}

/* bpmn-js 样式覆盖 */
:deep(.bjs-powered-by) {
  display: none;
}

/* 属性面板样式调整 */
:deep(.bio-properties-panel) {
  height: 100%;
}

:deep(.bio-properties-panel-header) {
  padding: 12px 16px;
  border-bottom: 1px solid #e4e7ed;
  font-weight: 600;
}

:deep(.bio-properties-panel-group) {
  border-bottom: 1px solid #e4e7ed;
}

:deep(.bio-properties-panel-group-header) {
  padding: 12px 16px;
  background: #f5f7fa;
  font-weight: 600;
  cursor: pointer;
}

:deep(.bio-properties-panel-entry) {
  padding: 8px 16px;
}

:deep(.bio-properties-panel-input) {
  width: 100%;
  padding: 4px 8px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  font-size: 13px;
}

:deep(.bio-properties-panel-input:focus) {
  border-color: #409eff;
  outline: none;
}

:deep(.bio-properties-panel-description) {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
</style>
