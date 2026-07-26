<template>
  <el-dialog
    title="流程图"
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    width="900px"
    append-to-body
    destroy-on-close
  >
    <el-tabs v-model="activeTab">
      <!-- BPMN 流程图 Tab -->
      <el-tab-pane label="BPMN 流程图" name="bpmn">
        <div ref="bpmnContainer" class="bpmn-container" v-loading="bpmnLoading">
          <div v-if="bpmnError" class="load-error">{{ bpmnErrorMsg }}</div>
          <!-- 节点悬浮提示框 -->
          <div
            v-show="tooltip.visible"
            class="node-tooltip"
            :style="{ left: tooltip.x + 'px', top: tooltip.y + 'px' }"
          >
            <div class="tooltip-title">{{ tooltip.name }}</div>
            <div class="tooltip-rows">
              <div v-for="(item, idx) in tooltip.records" :key="idx" class="tooltip-record">
                <div v-if="item.assignee" class="tooltip-row"><span class="tooltip-label">处理人：</span>{{ item.assignee }}</div>
                <div v-if="item.startTime" class="tooltip-row"><span class="tooltip-label">开始时间：</span>{{ item.startTime }}</div>
                <div v-if="item.endTime" class="tooltip-row"><span class="tooltip-label">结束时间：</span>{{ item.endTime }}</div>
                <div v-if="item.duration != null" class="tooltip-row"><span class="tooltip-label">耗时：</span>{{ formatDuration(item.duration) }}</div>
                <div v-if="!item.endTime && !item.assignee" class="tooltip-row" style="color:#909399">暂无处理信息</div>
                <el-divider v-if="tooltip.records.length > 1 && idx < tooltip.records.length - 1" style="margin:6px 0" />
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
      <!-- 原生流程图 Tab -->
      <el-tab-pane label="原生流程图" name="native">
        <div v-loading="nativeLoading" class="native-container">
          <img v-if="nativeImgUrl" :src="nativeImgUrl" class="native-img" @load="nativeLoading = false" @error="handleNativeError" />
          <div v-if="nativeError" class="load-error">加载失败</div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch, nextTick, onBeforeUnmount } from 'vue'
import NavigatedViewer from 'bpmn-js/lib/NavigatedViewer'
import 'bpmn-js/dist/assets/diagram-js.css'
import 'bpmn-js/dist/assets/bpmn-js.css'
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn-embedded.css'
import { getInstanceHighlight } from '@/api/flowable/instance'
import { getDefinitionDiagram } from '@/api/flowable/definition'
import { listActivities } from '@/api/flowable/history'

const props = defineProps<{
  visible: boolean
  processDefinitionId: string
  instanceId?: string
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
}>()

const activeTab = ref('bpmn')
const bpmnContainer = ref<HTMLDivElement | null>(null)
let bpmnViewer: any = null

const bpmnLoading = ref(false)
const bpmnError = ref(false)
const bpmnErrorMsg = ref('加载失败')

const nativeImgUrl = ref('')
const nativeLoading = ref(false)
const nativeError = ref(false)

// 节点悬浮提示框状态
const tooltip = reactive({
  visible: false,
  x: 0,
  y: 0,
  name: '',
  records: [] as Array<{ assignee?: string; startTime?: string; endTime?: string; duration?: number }>
})
// 活动历史数据，按 activityId 分组
let activityMap: Record<string, Array<{ assignee?: string; startTime?: string; endTime?: string; duration?: number; activityName?: string }>> = {}
// hover 事件清理函数
let hoverCleanup: (() => void) | null = null

/** 格式化耗时（毫秒 → 可读文本） */
function formatDuration(ms: number): string {
  if (ms < 1000) return ms + '毫秒'
  const seconds = Math.floor(ms / 1000)
  if (seconds < 60) return seconds + '秒'
  const minutes = Math.floor(seconds / 60)
  if (minutes < 60) return minutes + '分' + (seconds % 60 > 0 ? seconds % 60 + '秒' : '')
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return hours + '小时' + (minutes % 60 > 0 ? minutes % 60 + '分' : '')
  const days = Math.floor(hours / 24)
  return days + '天' + (hours % 24 > 0 ? hours % 24 + '小时' : '')
}

/** 格式化日期 */
function formatTime(val: any): string {
  if (!val) return ''
  const d = new Date(val)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

/** 加载活动历史数据 */
async function loadActivities() {
  if (!props.instanceId) return
  try {
    const res = await listActivities(props.instanceId)
    const rows: any[] = res.rows || res.data || []
    activityMap = {}
    for (const row of rows) {
      // 跳过连线类型
      if (row.activityType === 'sequenceFlow') continue
      const key = row.activityId
      if (!activityMap[key]) activityMap[key] = []
      activityMap[key].push({
        assignee: row.assignee || '',
        startTime: formatTime(row.startTime),
        endTime: formatTime(row.endTime),
        duration: row.duration,
        activityName: row.activityName
      })
    }
  } catch {
    // 活动数据加载失败不影响流程图展示
  }
}

/** 注册 bpmn-js hover 事件 + 鼠标跟踪 */
function registerHoverEvents() {
  if (!bpmnViewer) return
  const eventBus = bpmnViewer.get('eventBus')

  // 记录当前 hover 的元素 id，用于 mousemove 判断是否需要更新
  let hoveredElementId: string | null = null

  // 鼠标移动时更新悬浮框位置（相对于 bpmn-container）
  const onMouseMove = (ev: MouseEvent) => {
    if (!hoveredElementId || !tooltip.visible) return
    const containerRect = bpmnContainer.value?.getBoundingClientRect()
    if (!containerRect) return
    // 鼠标相对于容器的位置，悬浮框显示在鼠标右下方 12px 处
    let x = ev.clientX - containerRect.left + 12
    let y = ev.clientY - containerRect.top + 12
    // 防止悬浮框超出容器右侧
    const tooltipWidth = 320 // max-width
    if (x + tooltipWidth > containerRect.width) {
      x = ev.clientX - containerRect.left - tooltipWidth - 12
    }
    // 防止超出容器底部
    const tooltipHeight = 200 // 估算高度
    if (y + tooltipHeight > containerRect.height) {
      y = ev.clientY - containerRect.top - tooltipHeight - 12
    }
    tooltip.x = x
    tooltip.y = y
  }

  bpmnContainer.value?.addEventListener('mousemove', onMouseMove)

  eventBus.on('element.hover', (e: any) => {
    const element = e.element
    // 只对非根元素显示提示
    if (!element || element.type === 'bpmn:Process' || element.type === 'bpmn:Collaboration') {
      tooltip.visible = false
      hoveredElementId = null
      return
    }
    const records = activityMap[element.id]
    if (!records || records.length === 0) {
      tooltip.visible = false
      hoveredElementId = null
      return
    }
    hoveredElementId = element.id
    tooltip.name = records[0].activityName || element.businessObject?.name || element.id
    tooltip.records = records
    tooltip.visible = true
  })

  eventBus.on('element.out', () => {
    tooltip.visible = false
    hoveredElementId = null
  })

  // 保存清理函数，在 destroyViewer 时移除监听
  hoverCleanup = () => {
    bpmnContainer.value?.removeEventListener('mousemove', onMouseMove)
  }
}

/** 加载 BPMN 流程图并高亮节点 */
async function loadBpmn() {
  bpmnLoading.value = true
  bpmnError.value = false
  try {
    const response = await getInstanceHighlight(props.instanceId!)
    const { xml, finishedActivityIds, activeActivityIds, finishedFlowIds } = response.data

    await nextTick()
    if (!bpmnContainer.value) return

    bpmnViewer = new NavigatedViewer({ container: bpmnContainer.value })
    await bpmnViewer.importXML(xml)

    const canvas = bpmnViewer.get('canvas')
    canvas.zoom('fit-viewport')

    // 高亮已完成节点（绿色）
    if (finishedActivityIds) {
      finishedActivityIds.forEach((id: string) => {
        try { canvas.addMarker(id, 'highlight-finished') } catch {}
      })
    }
    // 高亮当前活动节点（橙色）
    if (activeActivityIds) {
      activeActivityIds.forEach((id: string) => {
        try { canvas.addMarker(id, 'highlight-active') } catch {}
      })
    }
    // 高亮已走过的连线（绿色）
    if (finishedFlowIds) {
      finishedFlowIds.forEach((id: string) => {
        try { canvas.addMarker(id, 'highlight-flow') } catch {}
      })
    }

    // 加载活动历史并注册 hover 事件
    await loadActivities()
    registerHoverEvents()
  } catch {
    bpmnError.value = true
    bpmnErrorMsg.value = '加载失败'
  } finally {
    bpmnLoading.value = false
  }
}

/** 加载原生流程图 */
async function loadNative() {
  nativeLoading.value = true
  nativeError.value = false
  if (nativeImgUrl.value) { URL.revokeObjectURL(nativeImgUrl.value); nativeImgUrl.value = '' }
  try {
    const blob = await getDefinitionDiagram(props.processDefinitionId, props.instanceId)
    nativeImgUrl.value = URL.createObjectURL(blob)
  } catch {
    nativeError.value = true
    nativeLoading.value = false
  }
}

function handleNativeError() { nativeLoading.value = false; nativeError.value = true }

function destroyViewer() {
  tooltip.visible = false
  activityMap = {}
  if (hoverCleanup) { hoverCleanup(); hoverCleanup = null }
  if (bpmnViewer) { bpmnViewer.destroy(); bpmnViewer = null }
}

watch(() => props.visible, (val) => {
  if (val) {
    activeTab.value = 'bpmn'
    nextTick(() => loadBpmn())
  } else {
    destroyViewer()
    if (nativeImgUrl.value) { URL.revokeObjectURL(nativeImgUrl.value); nativeImgUrl.value = '' }
    nativeError.value = false
  }
})

watch(activeTab, (val) => {
  if (val === 'bpmn') { destroyViewer(); nextTick(() => loadBpmn()) }
  else if (val === 'native') { loadNative() }
})

onBeforeUnmount(() => { destroyViewer() })
</script>

<style scoped>
.bpmn-container { width: 100%; height: 500px; min-height: 500px; border: 1px solid #e4e7ed; position: relative; overflow: hidden; }
.native-container { min-height: 300px; text-align: center; }
.native-img { max-width: 100%; cursor: zoom-in; }
.load-error { position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); color: #f56c6c; font-size: 14px; }

/* 节点悬浮提示框 */
.node-tooltip {
  position: absolute;
  z-index: 10;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  padding: 10px 14px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  max-width: 320px;
  min-width: 180px;
  font-size: 13px;
  line-height: 1.6;
  pointer-events: none;
}
.tooltip-title {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 6px;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
  padding-bottom: 6px;
}
.tooltip-row {
  color: #606266;
  padding: 1px 0;
}
.tooltip-label {
  color: #909399;
}
</style>

<!-- 暗黑模式容器样式（非 scoped 才能匹配 html.dark） -->
<style>
html.dark .bpmn-container {
  border-color: #4c4d4f;
  background-color: #1e1e1e;
}
html.dark .node-tooltip {
  background: #2b2b2b;
  border-color: #4c4d4f;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.4);
}
html.dark .node-tooltip .tooltip-title {
  color: #cfd3dc;
  border-bottom-color: #4c4d4f;
}
html.dark .node-tooltip .tooltip-row {
  color: #a3a6ad;
}
html.dark .node-tooltip .tooltip-label {
  color: #8b8e96;
}
</style>

<!-- 非 scoped 样式：bpmn-js SVG 高亮 -->
<style>
/* ===== 高亮样式 ===== */
.highlight-finished .djs-visual > :nth-child(1) {
  stroke: #52c41a !important;
  fill: rgba(82, 196, 26, 0.15) !important;
}
.highlight-active .djs-visual > :nth-child(1) {
  stroke: #fa8c16 !important;
  fill: rgba(250, 140, 22, 0.15) !important;
}
.highlight-flow .djs-visual > :nth-child(1) {
  stroke: #52c41a !important;
}

/* ===== 暗黑模式：复用设计器已验证的选择器 ===== */
html.dark .bpmn-container .djs-visual path,
html.dark .bpmn-container .djs-visual rect,
html.dark .bpmn-container .djs-visual circle,
html.dark .bpmn-container .djs-visual polygon,
html.dark .bpmn-container .djs-visual polyline {
  stroke: #a3a6ad !important;
}
html.dark .bpmn-container .djs-visual rect:not([style*="fill: none"]),
html.dark .bpmn-container .djs-visual circle:not([style*="fill: none"]) {
  fill: #232323 !important;
}
html.dark .bpmn-container .djs-visual text,
html.dark .bpmn-container .djs-label text {
  fill: #cfd3dc !important;
}
html.dark .bpmn-container marker path {
  fill: #a3a6ad !important;
  stroke: #a3a6ad !important;
}

/* ===== 暗黑模式下高亮优先级 ===== */
html.dark .bpmn-container .highlight-finished .djs-visual > :nth-child(1) {
  stroke: #52c41a !important;
  fill: rgba(82, 196, 26, 0.25) !important;
}
html.dark .bpmn-container .highlight-active .djs-visual > :nth-child(1) {
  stroke: #fa8c16 !important;
  fill: rgba(250, 140, 22, 0.25) !important;
}
html.dark .bpmn-container .highlight-flow .djs-visual > :nth-child(1) {
  stroke: #52c41a !important;
}
</style>
