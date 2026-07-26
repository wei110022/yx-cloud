<template>
  <div class="my-process-designer">
    <div class="my-process-designer__header">
      <slot name="control-header"></slot>
      <template v-if="!$slots['control-header']">
        <el-button-group key="file-control">
          <el-button :size="headerButtonSize" :type="headerButtonType" @click="$refs.refFile?.click()">
            <el-icon><FolderOpened /></el-icon>打开文件
          </el-button>
          <el-tooltip effect="light">
            <template #content>
              <el-button :size="headerButtonSize" link @click="downloadProcessAsXml()">下载为XML 文件</el-button>
              <br />
              <el-button :size="headerButtonSize" link @click="downloadProcessAsSvg()">下载为SVG 文件</el-button>
              <br />
              <el-button :size="headerButtonSize" link @click="downloadProcessAsBpmn()">下载为BPMN 文件</el-button>
            </template>
            <el-button :size="headerButtonSize" :type="headerButtonType">
              <el-icon><Download /></el-icon>下载文件
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light">
            <template #content>
              <el-button :size="headerButtonSize" link @click="previewProcessXML">预览 XML</el-button>
              <br />
              <el-button :size="headerButtonSize" link @click="previewProcessJson">预览 JSON</el-button>
            </template>
            <el-button :size="headerButtonSize" :type="headerButtonType">
              <el-icon><View /></el-icon>预览
            </el-button>
          </el-tooltip>
          <el-tooltip v-if="controlForm.simulation" effect="light" :content="simulationStatus ? '退出模拟' : '开启模拟'">
            <el-button :size="headerButtonSize" :type="headerButtonType" @click="processSimulation">
              <el-icon><Monitor /></el-icon>
              模拟
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="保存">
            <el-button :size="headerButtonSize" :type="headerButtonType" :disabled="propertiesPanelRef?.formSaveDisabled" @click="saveProcess">
              <el-icon><DocumentChecked /></el-icon>保存
            </el-button>
          </el-tooltip>
        </el-button-group>
        <el-button-group key="align-control">
          <el-tooltip effect="light" content="向左对齐">
            <el-button :size="headerButtonSize" @click="elementsAlign('left')">
              <el-icon><Back /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="向右对齐">
            <el-button :size="headerButtonSize" @click="elementsAlign('right')">
              <el-icon><Right /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="向上对齐">
            <el-button :size="headerButtonSize" @click="elementsAlign('top')">
              <el-icon><Top /></el-icon>
            </el-button>                          
          </el-tooltip>
          <el-tooltip effect="light" content="向下对齐">
            <el-button :size="headerButtonSize" @click="elementsAlign('bottom')">
              <el-icon><Bottom /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="水平居中">
            <el-button :size="headerButtonSize" @click="elementsAlign('center')">
              <el-icon><Minus /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="垂直居中">
            <el-button :size="headerButtonSize" @click="elementsAlign('middle')">
              <el-icon><SemiSelect /></el-icon>
            </el-button>
          </el-tooltip>
        </el-button-group>
        <el-button-group key="scale-control">
          <el-tooltip effect="light" content="缩小视图">
            <el-button :size="headerButtonSize" :disabled="defaultZoom < 0.2" @click="processZoomOut()">
              <el-icon><ZoomOut /></el-icon>
            </el-button>
          </el-tooltip>
          <el-button :size="headerButtonSize">{{ Math.floor(defaultZoom * 10 * 10) + "%" }}</el-button>
          <el-tooltip effect="light" content="放大视图">
            <el-button :size="headerButtonSize" :disabled="defaultZoom > 4" @click="processZoomIn()">
              <el-icon><ZoomIn /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="重置视图并居中">
            <el-button :size="headerButtonSize" @click="processReZoom()">
              <el-icon><ScaleToOriginal /></el-icon>
            </el-button>
          </el-tooltip>
        </el-button-group>
        <el-button-group key="stack-control">
          <el-tooltip effect="light" content="撤销">
            <el-button :size="headerButtonSize" :disabled="!revocable" @click="processUndo()">
              <el-icon><RefreshLeft /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="恢复">
            <el-button :size="headerButtonSize" :disabled="!recoverable" @click="processRedo()">
              <el-icon><RefreshRight /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip effect="light" content="重新绘制">
            <el-button :size="headerButtonSize" @click="processRestart">
              <el-icon><Refresh /></el-icon>
            </el-button>
          </el-tooltip>
        </el-button-group>
      </template>
      <!-- 用于打开本地文件-->
      <input type="file" id="files" ref="refFile" style="display: none" accept=".xml, .bpmn" @change="importLocalFile" />
    </div>
    <div class="my-process-designer__container">
      <ProcessPalette />
      <div
        class="my-process-designer__canvas"
        ref="bpmnCanvas"
        @dragover.prevent
        @drop="onCanvasDrop"
      >
        <!-- 悬浮画布操作工具 -->
        <div class="canvas-tools">
          <div class="canvas-tool" :class="{ 'is-active': activeTool === 'hand' }" title="拖动画布" @click="activateHandTool">
            <span class="bpmn-icon-hand-tool"></span>
          </div>
          <div class="canvas-tool" :class="{ 'is-active': activeTool === 'lasso' }" title="套索选择" @click="activateLassoTool">
            <span class="bpmn-icon-lasso-tool"></span>
          </div>
          <div class="canvas-tool" :class="{ 'is-active': activeTool === 'space' }" title="创建/移除空间" @click="activateSpaceTool">
            <span class="bpmn-icon-space-tool"></span>
          </div>
          <div class="canvas-tool" :class="{ 'is-active': activeTool === 'connection' }" title="全局连线" @click="activateConnectionTool">
            <span class="bpmn-icon-connection-multi"></span>
          </div>
        </div>
      </div>
      <PropertiesPanel
        ref="propertiesPanelRef"
        :bpmn-modeler="bpmnModeler"
        :prefix="controlForm.prefix"
        :width="480"
      />
    </div>
    <el-dialog title="预览" width="60%" v-model="previewModelVisible" append-to-body destroy-on-close>
      <pre class="preview-code"><code v-html="highlightedPreview" class="hljs"></code></pre>
    </el-dialog>
    <!-- 偏好设置浮动按钮 -->
    <div class="demo-control-bar">
      <div class="open-model-button" @click="controlDrawerVisible = true">
        <el-icon :size="32"><Setting /></el-icon>
      </div>
    </div>
    <!-- 偏好设置抽屉 -->
    <el-drawer v-model="controlDrawerVisible" size="400px" title="偏好设置" append-to-body destroy-on-close>
      <el-form :model="controlForm" size="small" label-width="100px" @submit.prevent>
        <el-form-item label="流程ID">
          <el-input v-model="controlForm.processId" @change="reloadProcessDesigner(true)" />
        </el-form-item>
        <el-form-item label="流程名称">
          <el-input v-model="controlForm.processName" @change="reloadProcessDesigner(true)" />
        </el-form-item>
        <el-form-item label="流转模拟">
          <el-switch v-model="controlForm.simulation" inactive-text="停用" active-text="启用" @change="reloadProcessDesigner()" />
        </el-form-item>
        <el-form-item label="流程引擎">
          <el-radio-group v-model="controlForm.prefix" @change="reloadProcessDesigner()">
            <el-radio value="camunda">camunda</el-radio>
            <el-radio value="flowable">flowable</el-radio>
            <el-radio value="activiti">activiti</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="小地图">
          <el-switch v-model="controlForm.minimap" inactive-text="停用" active-text="启用" @change="reloadProcessDesigner()" />
        </el-form-item>
        <el-form-item label="工具栏">
          <el-radio-group v-model="controlForm.headerButtonSize">
            <el-radio value="small">small</el-radio>
            <el-radio value="default">default</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router';
import { getModelXml, updateModelXml } from '@/api/flowable/model';
import { syncNodeConfig, deleteNodeConfig, deleteNodeConfigByProcess } from '@/api/flowable/nodeConfig';
import BpmnModeler from 'bpmn-js/lib/Modeler';
// bpmn-js 核心 CSS（Palette 工具栏、元素图标等）
import 'bpmn-js/dist/assets/diagram-js.css';
import 'bpmn-js/dist/assets/bpmn-js.css';
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn-embedded.css';
// token-simulation 样式（通过 JS import，不用 SCSS @import）
import 'bpmn-js-token-simulation/assets/css/bpmn-js-token-simulation.css';
// 设计器 + 属性面板主题
import './v2/theme/process-designer.scss';
import './v2/theme/process-panel.scss';
import DefaultEmptyXML from './v2/plugins/defaultEmpty';
import customTranslate from './v2/plugins/translate/customTranslate';
import translationsCN from './v2/plugins/translate/zh';
import camundaModdleDescriptor from './v2/plugins/descriptor/camundaDescriptor.json';
import activitiModdleDescriptor from './v2/plugins/descriptor/activitiDescriptor.json';
import flowableModdleDescriptor from './v2/plugins/descriptor/flowableDescriptor.json';
import camundaModdleExtension from './v2/plugins/extension-moddle/camunda';
import activitiModdleExtension from './v2/plugins/extension-moddle/activiti';
import flowableModdleExtension from './v2/plugins/extension-moddle/flowable';
// CustomContentPadProvider 和 CustomPaletteProvider 已移除（与 bpmn-js 17.x 不兼容）
import tokenSimulation from 'bpmn-js-token-simulation';
import minimapModule from 'diagram-js-minimap';
import 'diagram-js-minimap/assets/diagram-js-minimap.css';
import hljs from 'highlight.js/lib/core';
import xmlLang from 'highlight.js/lib/languages/xml';
import jsonLang from 'highlight.js/lib/languages/json';
import 'highlight.js/styles/atom-one-light.css';
import X2JS from 'x2js';
import PropertiesPanel from './v2/penal/PropertiesPanel.vue';
import ProcessPalette from './v2/penal/ProcessPalette.vue';
import customContextPad from './v2/plugins/custom-context-pad';
import { loadOrgData } from './v2/penal/useOrgData';
import { ElMessage, ElMessageBox } from 'element-plus';

// 注册 highlight.js 语言
hljs.registerLanguage('xml', xmlLang);
hljs.registerLanguage('json', jsonLang);
import {
  FolderOpened,
  Download,
  View,
  Monitor,
  Back,
  Right,
  Top,
  Bottom,
  Minus,
  SemiSelect,
  ZoomOut,
  ZoomIn,
  ScaleToOriginal,
  RefreshLeft,
  RefreshRight,
  Refresh,
  Setting,
  DocumentChecked
} from '@element-plus/icons-vue';

// Props 定义
interface Props {
  value?: string;
  processId?: string;
  processName?: string;
  translations?: object;
  options?: object;
  additionalModel?: object | any[];
  moddleExtension?: object;
  onlyCustomizeAddi?: boolean;
  onlyCustomizeModdle?: boolean;
  simulation?: boolean;
  keyboard?: boolean;
  prefix?: string;
  events?: string[];
  headerButtonSize?: 'default' | 'small';
  headerButtonType?: 'default' | 'primary' | 'success' | 'warning' | 'danger' | 'info';
}

const props = withDefaults(defineProps<Props>(), {
  value: '',
  processId: '',
  processName: '',
  translations: () => ({}),
  options: () => ({}),
  additionalModel: () => [],
  moddleExtension: () => ({}),
  onlyCustomizeAddi: false,
  onlyCustomizeModdle: false,
  simulation: true,
  keyboard: true,
  prefix: 'flowable',
  events: () => ['element.click'],
  headerButtonSize: 'small',
  headerButtonType: 'primary'
});

// Emits 定义
const emit = defineEmits<{
  (e: 'init-finished', modeler: any): void;
  (e: 'destroy', modeler: any): void;
  (e: 'commandStack-changed', event: any): void;
  (e: 'input', xml: string): void;
  (e: 'change', xml: string): void;
  (e: 'canvas-viewbox-changed', data: { viewbox: any }): void;
  (e: 'element-click', element?: any, eventObj?: any): void;
}>();

// 路由参数
const route = useRoute();
const modelId = computed(() => (route.query.modelId as string) || '');
const routeName = computed(() => (route.query.name as string) || '');
const routeKey = computed(() => (route.query.key as string) || '');

// 响应式数据
const defaultZoom = ref(1);
const previewModelVisible = ref(false);
const simulationStatus = ref(false);
const previewResult = ref('');
const previewType = ref('xml');
const recoverable = ref(false);
const revocable = ref(false);
const bpmnModeler = ref<any>(null);
const propertiesPanelRef = ref<InstanceType<typeof PropertiesPanel> | null>(null);
const bpmnCanvas = ref<HTMLDivElement | null>(null);
const refFile = ref<HTMLInputElement | null>(null);

// 偏好设置
const controlDrawerVisible = ref(false);
const reloadIndex = ref(0);
const controlForm = reactive({
  processId: props.processId || '',
  processName: props.processName || '',
  simulation: props.simulation,
  minimap: true,
  prefix: props.prefix as string,
  headerButtonSize: props.headerButtonSize as string
});

// 计算属性：高亮预览内容
const highlightedPreview = computed(() => {
  if (!previewResult.value) return '';
  const lang = previewType.value === 'json' ? 'json' : 'xml';
  return hljs.highlight(previewResult.value, { language: lang }).value;
});

// 计算属性：工具栏按钮尺寸（优先使用 controlForm）
const headerButtonSize = computed(() => controlForm.headerButtonSize as 'default' | 'small');

// 计算属性：additionalModules
const additionalModules = computed(() => {
  const Modules: any[] = [];
  
  if (props.onlyCustomizeAddi) {
    if (Array.isArray(props.additionalModel)) {
      return props.additionalModel;
    }
    return [props.additionalModel];
  }

  if (Array.isArray(props.additionalModel)) {
    Modules.push(...props.additionalModel);
  } else if (props.additionalModel) {
    Modules.push(props.additionalModel);
  }

  // 当 props.translations 为空对象时，使用内置中文翻译
  const userTranslations = props.translations && Object.keys(props.translations).length > 0
    ? props.translations
    : translationsCN;
  const TranslateModule = {
    translate: ['value', customTranslate(userTranslations)]
  };
  Modules.push(TranslateModule);

  // 快捷追加任务改为用户任务
  Modules.push(customContextPad);

  // 注意：不加载 CustomContentPadProvider 和 CustomPaletteProvider
  // 它们是从 bpmn-js 8.x 迁移的，与 bpmn-js 17.x 的 API 不兼容
  // 会导致节点拖拽失败和连线错位
  // bpmn-js 17.x 内置的 ContextPad 和 Palette 已经足够使用

  // 流转模拟插件
  if (controlForm.simulation) {
    Modules.push(tokenSimulation);
  }

  // 小地图插件
  if (controlForm.minimap && minimapModule) {
    Modules.push(minimapModule);
  }

  const currentPrefix = controlForm.prefix;
  if (currentPrefix === 'camunda') {
    Modules.push(camundaModdleExtension);
  }
  if (currentPrefix === 'flowable') {
    Modules.push(flowableModdleExtension);
  }
  if (currentPrefix === 'activiti') {
    Modules.push(activitiModdleExtension);
  }

  return Modules;
});

// 计算属性：moddleExtensions
const moddleExtensions = computed(() => {
  const Extensions: any = {};
  
  if (props.onlyCustomizeModdle) {
    return props.moddleExtension || null;
  }

  if (props.moddleExtension) {
    for (const key in props.moddleExtension) {
      Extensions[key] = props.moddleExtension[key];
    }
  }

  const currentPrefix = controlForm.prefix;
  if (currentPrefix === 'activiti') {
    Extensions.activiti = activitiModdleDescriptor;
  }
  if (currentPrefix === 'flowable') {
    Extensions.flowable = flowableModdleDescriptor;
  }
  if (currentPrefix === 'camunda') {
    Extensions.camunda = camundaModdleDescriptor;
  }

  return Extensions;
});

// 初始化BPMN Modeler
const initBpmnModeler = () => {
  if (bpmnModeler.value) return;
  
  bpmnModeler.value = new BpmnModeler({
    container: bpmnCanvas.value!,
    keyboard: props.keyboard ? { bindTo: document } : null,
    additionalModules: additionalModules.value,
    moddleExtensions: moddleExtensions.value,
    ...props.options
  });
  
  emit('init-finished', bpmnModeler.value);
  initModelListeners();
};

// 初始化模型监听器
const initModelListeners = () => {
  const EventBus = bpmnModeler.value.get('eventBus');
  
  props.events.forEach(event => {
    EventBus.on(event, (eventObj: any) => {
      const eventName = event.replace(/\./g, '-');
      const element = eventObj ? eventObj.element : null;
      emit(eventName, element, eventObj);
    });
  });

  EventBus.on('commandStack.changed', async (event: any) => {
    try {
      recoverable.value = bpmnModeler.value.get('commandStack').canRedo();
      revocable.value = bpmnModeler.value.get('commandStack').canUndo();
      const { xml } = await bpmnModeler.value.saveXML({ format: true });
      emit('commandStack-changed', event);
      emit('input', xml);
      emit('change', xml);
    } catch (e: any) {
      console.error(`[Process Designer Warn]: ${e.message || e}`);
    }
  });

  bpmnModeler.value.on('canvas.viewbox.changed', ({ viewbox }: any) => {
    emit('canvas-viewbox-changed', { viewbox });
    const { scale } = viewbox;
    defaultZoom.value = Math.floor(scale * 100) / 100;
  });

  // 画布/元素点击后重置工具高亮
  bpmnModeler.value.on('element.click', () => { activeTool.value = ''; });

  // 节点删除时清理节点配置
  bpmnModeler.value.on('shape.remove', ({ element }: any) => {
    if (!element || !modelId.value) return;
    const type = element.type;
    if (type === 'bpmn:UserTask' || type === 'bpmn:StartEvent') {
      const registry = bpmnModeler.value.get('elementRegistry');
      const processEl = registry.find((el: any) => el.type === 'bpmn:Process');
      const processKey = processEl?.businessObject?.id;
      if (processKey) {
        deleteNodeConfig(processKey, element.id).catch(() => {});
      }
    }
  });


};
const createNewDiagram = async (xml?: string) => {
  const newId = routeKey.value || controlForm.processId || props.processId || `Process_${new Date().getTime()}`;
  const newName = routeName.value || controlForm.processName || props.processName || `业务流程_${new Date().getTime()}`;
  const xmlString = xml || DefaultEmptyXML(newId, newName, controlForm.prefix);
  
  try {
    const { warnings } = await bpmnModeler.value.importXML(xmlString);
    if (warnings && warnings.length) {
      warnings.forEach(warn => console.warn(warn));
    }
    // importXML 后强制 1:1 缩放，viewbox 起点 (0,0) 对齐画布左上角
    // 开始节点在 (50, 80) 会显示在左上方，不被右侧面板遮挡
    bpmnModeler.value.get('canvas').zoom(1, { x: 0, y: 0 });
  } catch (e: any) {
    console.error(`[Process Designer Warn]: ${e?.message || e}`);
  }
};

// 下载流程图
const downloadProcess = async (type: string, name?: string) => {
  try {
    if (type === 'xml' || type === 'bpmn') {
      const { err, xml } = await bpmnModeler.value.saveXML();
      if (err) {
        console.error(`[Process Designer Warn ]: ${err.message || err}`);
      }
      const { href, filename } = setEncoded(type.toUpperCase(), name, xml);
      downloadFunc(href, filename);
    } else {
      const { err, svg } = await bpmnModeler.value.saveSVG();
      if (err) {
        return console.error(err);
      }
      const { href, filename } = setEncoded('SVG', name, svg);
      downloadFunc(href, filename);
    }
  } catch (e: any) {
    console.error(`[Process Designer Warn ]: ${e.message || e}`);
  }

  function downloadFunc(href: string, filename: string) {
    if (href && filename) {
      const a = document.createElement('a');
      a.download = filename;
      a.href = href;
      a.click();
      URL.revokeObjectURL(a.href);
    }
  }
};

// 设置编码并返回下载地址
const setEncoded = (type: string, filename = 'diagram', data: string) => {
  const encodedData = encodeURIComponent(data);
  return {
    filename: `${filename}.${type}`,
    href: `data:application/${type === 'svg' ? 'text/xml' : 'bpmn20-xml'};charset=UTF-8,${encodedData}`,
    data: data
  };
};

// 加载本地文件
const importLocalFile = () => {
  const file = refFile.value?.files?.[0];
  if (!file) return;
  
  const reader = new FileReader();
  reader.readAsText(file);
  reader.onload = function() {
    const xmlStr = this.result as string;
    createNewDiagram(xmlStr);
  };
};

// 从 ProcessPalette 拖拽节点到画布
const onCanvasDrop = (event: DragEvent) => {
  const typeStr = event.dataTransfer?.getData('bpmn/type');
  if (!typeStr || !bpmnModeler.value) return;

  event.preventDefault();

  const modeler = bpmnModeler.value;
  const canvas = modeler.get('canvas');
  const elementFactory = modeler.get('elementFactory');
  const modeling = modeler.get('modeling');
  const moddle = modeler.get('moddle');

  const { left, top } = bpmnCanvas.value!.getBoundingClientRect();
  const viewbox = canvas.viewbox();
  const x = (event.clientX - left) / viewbox.scale + viewbox.x;
  const y = (event.clientY - top) / viewbox.scale + viewbox.y;

  // 解析 "StartEvent:TimerEventDefinition" 格式
  const parts = typeStr.split(':');
  const baseType = parts[0];
  const eventDefType = parts[1] || null;

  // 特殊处理
  const shapeOpts: any = { type: `bpmn:${baseType}` };

  // 折叠子流程
  if (typeStr === 'SubProcess:collapsed') {
    shapeOpts.type = 'bpmn:SubProcess';
    shapeOpts.isExpanded = false;
  } else if (baseType === 'SubProcess') {
    shapeOpts.isExpanded = true;
  } else if (baseType === 'Transaction') {
    shapeOpts.type = 'bpmn:Transaction';
    shapeOpts.isExpanded = true;
  } else if (typeStr === 'EventSubProcess') {
    shapeOpts.type = 'bpmn:SubProcess';
    shapeOpts.triggeredByEvent = true;
    shapeOpts.isExpanded = true;
  } else if (baseType === 'Participant') {
    // 泳道需要特殊创建
    const participant = elementFactory.createParticipantShape();
    modeling.createShape(participant, { x: Math.round(x), y: Math.round(y) }, canvas.getRootElement());
    return;
  }

  // 带事件定义的元素
  if (eventDefType && typeStr !== 'SubProcess:collapsed') {
    shapeOpts.eventDefinitionType = `bpmn:${eventDefType}`;
  }

  const shape = elementFactory.createShape(shapeOpts);
  modeling.createShape(shape, { x: Math.round(x), y: Math.round(y) }, canvas.getRootElement());
};

// 公开的方法
const downloadProcessAsXml = () => downloadProcess('xml');
const downloadProcessAsBpmn = () => downloadProcess('bpmn');
const downloadProcessAsSvg = () => downloadProcess('svg');

const processSimulation = () => {
  simulationStatus.value = !simulationStatus.value;
  if (controlForm.simulation && bpmnModeler.value) {
    bpmnModeler.value.get('toggleMode')?.toggleMode();
  }
};

// 偏好设置变更后重载设计器
const reloadProcessDesigner = (notDeep?: boolean) => {
  if (!notDeep) {
    // 引擎切换等需要清空 XML，将使用默认空流程
  }
  reloadIndex.value += 1;
  // 销毁当前 modeler
  if (bpmnModeler.value) {
    bpmnModeler.value.destroy();
    bpmnModeler.value = null;
  }
  // 重新初始化
  nextTick(() => {
    initBpmnModeler();
    createNewDiagram(notDeep ? undefined : '');
  });
};

const processRedo = () => bpmnModeler.value?.get('commandStack')?.redo();
const processUndo = () => bpmnModeler.value?.get('commandStack')?.undo();

const processZoomIn = (zoomStep = 0.1) => {
  const newZoom = Math.floor(defaultZoom.value * 100 + zoomStep * 100) / 100;
  if (newZoom > 4) {
    throw new Error('[Process Designer Warn ]: The zoom ratio cannot be greater than 4');
  }
  defaultZoom.value = newZoom;
  bpmnModeler.value?.get('canvas')?.zoom(newZoom);
};

const processZoomOut = (zoomStep = 0.1) => {
  const newZoom = Math.floor(defaultZoom.value * 100 - zoomStep * 100) / 100;
  if (newZoom < 0.2) {
    throw new Error('[Process Designer Warn ]: The zoom ratio cannot be less than 0.2');
  }
  defaultZoom.value = newZoom;
  bpmnModeler.value?.get('canvas')?.zoom(newZoom);
};

const processZoomTo = (newZoom = 1) => {
  if (newZoom < 0.2) {
    throw new Error('[Process Designer Warn ]: The zoom ratio cannot be less than 0.2');
  }
  if (newZoom > 4) {
    throw new Error('[Process Designer Warn ]: The zoom ratio cannot be greater than 4');
  }
  defaultZoom.value = newZoom;
  bpmnModeler.value?.get('canvas')?.zoom(newZoom);
};

const processReZoom = () => {
  defaultZoom.value = 1;
  bpmnModeler.value?.get('canvas')?.zoom('fit-viewport', 'auto');
};

// ===== 画布操作工具 =====
const activeTool = ref('');

const activateHandTool = () => {
  if (!bpmnModeler.value) return;
  activeTool.value = activeTool.value === 'hand' ? '' : 'hand';
  bpmnModeler.value.get('handTool')?.toggle();
};

const activateLassoTool = () => {
  if (!bpmnModeler.value) return;
  activeTool.value = activeTool.value === 'lasso' ? '' : 'lasso';
  bpmnModeler.value.get('lassoTool')?.toggle();
};

const activateSpaceTool = () => {
  if (!bpmnModeler.value) return;
  activeTool.value = activeTool.value === 'space' ? '' : 'space';
  bpmnModeler.value.get('spaceTool')?.toggle();
};

const activateConnectionTool = () => {
  if (!bpmnModeler.value) return;
  activeTool.value = activeTool.value === 'connection' ? '' : 'connection';
  bpmnModeler.value.get('globalConnect')?.toggle();
};

const processRestart = () => {
  recoverable.value = false;
  revocable.value = false;
  createNewDiagram('');
};

const elementsAlign = (align: string) => {
  const Align = bpmnModeler.value?.get('alignElements');
  const Selection = bpmnModeler.value?.get('selection');
  const SelectedElements = Selection?.get();
  
  if (!SelectedElements || SelectedElements.length <= 1) {
    ElMessage.warning('请按住Ctrl 键选择多个元素对齐');
    return;
  }
  
  ElMessageBox.confirm('自动对齐可能造成图形变形，是否继续？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => Align?.trigger(SelectedElements, align)).catch(() => {});
};

const previewProcessXML = () => {
  bpmnModeler.value?.saveXML({ format: true }).then(({ xml }) => {
    previewResult.value = xml;
    previewType.value = 'xml';
    previewModelVisible.value = true;
  });
};

const previewProcessJson = () => {
  bpmnModeler.value?.saveXML({ format: true }).then(({ xml: xmlStr }) => {
    try {
      const x2js = new X2JS();
      const jsonObj = x2js.xml2js(xmlStr);
      if (jsonObj) {
        previewResult.value = JSON.stringify(jsonObj, null, 4);
      } else {
        previewResult.value = '';
      }
    } catch (e) {
      console.error('[Process Designer Warn]: XML to JSON conversion failed', e);
      previewResult.value = '';
    }
    previewType.value = 'json';
    previewModelVisible.value = true;
  });
};

// 保存流程到后端
const saveProcess = async () => {
  if (!modelId.value) {
    ElMessage.warning('未关联模型，无法保存');
    return;
  }
  try {
    const { xml } = await bpmnModeler.value.saveXML({ format: true });
    await updateModelXml(modelId.value, xml);

    // 统一保存所有节点配置（表单绑定、字段权限、按钮配置）
    try {
      await propertiesPanelRef.value?.saveAllNodeConfigs();
    } catch (e) {
      console.warn('[Process Designer]: Node config batch save failed', e);
    }

    // 同步节点配置：提取当前 XML 中所有节点 ID，清理过期配置
    try {
      const registry = bpmnModeler.value.get('elementRegistry');
      const processEl = registry.find((el: any) => el.type === 'bpmn:Process');
      const processKey = processEl?.businessObject?.id;
      if (processKey) {
        const activeNodeIds = registry
          .filter((el: any) => el.type === 'bpmn:UserTask' || el.type === 'bpmn:StartEvent')
          .map((el: any) => el.id);
        await syncNodeConfig(processKey, activeNodeIds);
      }
    } catch (e) {
      console.warn('[Process Designer]: Node config sync failed', e);
    }

    ElMessage.success('保存成功');
  } catch (e: any) {
    console.error('[Process Designer]: Failed to save model XML', e);
    ElMessage.error('保存失败：' + (e.message || e));
  }
};

// 生命周期
onMounted(async () => {
  initBpmnModeler();
  if (modelId.value) {
    try {
      const res = await getModelXml(modelId.value);
      if (res.code === 200 && res.msg) {
        await createNewDiagram(res.msg);
      } else {
        // 没有 XML 内容（可能是原生设计器创建的模型），用空白流程初始化
        console.warn('[Process Designer]: No XML content, creating blank diagram with model info');
        await createNewDiagram();
      }
    } catch (e) {
      // 获取 XML 失败（原生设计器的 JSON 格式无法转换），用空白流程初始化
      console.warn('[Process Designer]: Failed to load model XML, creating blank diagram', e);
      ElMessage.warning('该模型尚无 BPMN 数据，已创建空白流程');
      await createNewDiagram();
    }
  } else {
    await createNewDiagram(props.value);
  }
});

onBeforeUnmount(() => {
  if (bpmnModeler.value) {
    bpmnModeler.value.destroy();
  }
  emit('destroy', bpmnModeler.value);
  bpmnModeler.value = null;
});
</script>

<style lang="scss">
/* 设计器整体布局 */
.my-process-designer {
  height: 100vh;
  display: flex;
  flex-direction: column;
}
.my-process-designer__container {
  display: flex !important;
  flex-direction: row !important;
  flex: 1;
  width: 100%;
  min-height: 0;
}
.my-process-designer__canvas {
  flex: 1;
  height: 100%;
  position: relative;
  min-width: 0;
}

/* 隐藏原生浮动工具栏 */
.djs-palette { display: none !important; }

/* 悬浮画布操作工具 */
.canvas-tools {
  position: absolute;
  top: 12px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 10;
  display: flex;
  gap: 4px;
  padding: 4px;
  background: var(--el-bg-color, #fff);
  border: 1px solid var(--el-border-color-light, #e4e7ed);
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.canvas-tool {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.15s;
  font-size: 18px;
  color: var(--el-text-color-regular, #606266);

  &:hover {
    background: var(--el-color-primary-light-9, #ecf5ff);
    color: var(--el-color-primary, #409eff);
  }

  &.is-active {
    background: var(--el-color-primary-light-8, #d9ecff);
    color: var(--el-color-primary, #409eff);
  }
}

/* 预览代码块 */
.preview-code {
  max-height: 500px;
  overflow: auto;
  background: var(--el-fill-color-lighter, #f5f7fa);
  padding: 16px;
  border-radius: 4px;
  font-size: 13px;
}

/* 偏好设置浮动按钮 */
.demo-control-bar { position: fixed; right: 8px; bottom: 48px; z-index: 1; }
.open-model-button {
  width: 48px; height: 48px; display: flex; align-items: center; justify-content: center;
  border-radius: 4px; font-size: 32px; background: var(--el-color-primary, #409eff); color: #fff; cursor: pointer;
}

/* ===== 暗黑模式 ===== */
html.dark {
  /* 画布网格：用暗色网格替换亮色网格（#e0e0e0 → #3a3a3c） */
  .my-process-designer .my-process-designer__container .my-process-designer__canvas {
    background: url("data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iNDAiIGhlaWdodD0iNDAiIHhtbG5zPSJodHRwOi8vd3d3LnczLm9yZy8yMDAwL3N2ZyI+PGRlZnM+PHBhdHRlcm4gaWQ9ImEiIHdpZHRoPSI0MCIgaGVpZ2h0PSI0MCIgcGF0dGVyblVuaXRzPSJ1c2VyU3BhY2VPblVzZSI+PHBhdGggZD0iTTAgMTBoNDBNMTAgMHY0ME0wIDIwaDQwTTIwIDB2NDBNMCAzMGg0ME0zMCAwdjQwIiBmaWxsPSJub25lIiBzdHJva2U9IiMzYTNhM2MiIG9wYWNpdHk9Ii4yIi8+PHBhdGggZD0iTTQwIDBIMHY0MCIgZmlsbD0ibm9uZSIgc3Ryb2tlPSIjM2EzYTNjIi8+PC9wYXR0ZXJuPjwvZGVmcz48cmVjdCB3aWR0aD0iMTAwJSIgaGVpZ2h0PSIxMDAlIiBmaWxsPSJ1cmwoI2EpIi8+PC9zdmc+") repeat !important;
    background-color: var(--el-bg-color, #141414) !important;
  }
  .djs-visual path, .djs-visual rect, .djs-visual circle,
  .djs-visual polygon, .djs-visual polyline { stroke: #a3a6ad !important; }
  .djs-visual rect:not([style*="fill: none"]),
  .djs-visual circle:not([style*="fill: none"]) { fill: #232323 !important; }
  .djs-visual text, .djs-label text { fill: #cfd3dc !important; }
  marker path { fill: #a3a6ad !important; stroke: #a3a6ad !important; }
  .djs-outline { stroke: var(--el-color-primary, #409eff) !important; }

  /* context pad 容器及按钮 */
  .djs-context-pad { background: transparent !important; }
  .djs-context-pad .entry {
    background: #484a4d !important; border: 1px solid #6b6d70; border-radius: 4px; margin: 1px;
    &:hover { background: #2a5a8f !important; border-color: #5ba0f5; }
  }
  .djs-context-pad .entry [class^="bpmn-icon-"]:before,
  .djs-context-pad .entry [class*=" bpmn-icon-"]:before { color: #f0f0f3; }
  .djs-context-pad .entry:hover [class^="bpmn-icon-"]:before,
  .djs-context-pad .entry:hover [class*=" bpmn-icon-"]:before { color: #fff; }

  /* 悬浮工具栏暗黑 */
  .canvas-tools {
    background: #2a2a2c;
    border-color: #4a4a4c;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.4);
  }
  .canvas-tool {
    color: #cfd3dc;
    &:hover { background: rgba(51, 112, 255, 0.2); color: #5ba0f5; }
    &.is-active { background: rgba(51, 112, 255, 0.25); color: #5ba0f5; }
  }

  /* popup menu */
  .djs-popup {
    background: #1e1e1e !important; border: 1px solid #3a3a3c !important;
    box-shadow: 0 4px 16px rgba(0,0,0,.6) !important; border-radius: 6px !important;
  }
  .djs-popup .entry { color: #cfd3dc !important; &:hover { background: #2a4a6b !important; color: #fff !important; } }
  .djs-popup .entry [class^="bpmn-icon-"]:before,
  .djs-popup .entry [class*=" bpmn-icon-"]:before { color: #a3a6ad; }
  .djs-popup .entry:hover [class^="bpmn-icon-"]:before,
  .djs-popup .entry:hover [class*=" bpmn-icon-"]:before { color: #fff; }
  .djs-popup .djs-popup-header {
    background: #141414 !important; border-bottom: 1px solid #3a3a3c !important; color: #cfd3dc !important;
    input { background: #1e1e1e !important; color: #cfd3dc !important; border-color: #3a3a3c !important; }
  }
}

/* 暗黑模式下 light tooltip 适配（全局样式在 index.scss，此处补充箭头） */
html.dark .el-popper.is-light .el-popper__arrow::before {
  background: var(--el-bg-color-overlay) !important;
  border-color: var(--el-border-color) !important;
}
</style>
