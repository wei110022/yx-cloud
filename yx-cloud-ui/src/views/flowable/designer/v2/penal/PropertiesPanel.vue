<template>
  <div class="process-panel__wrapper">
    <!-- 拉起/放出 切换按钮 -->
    <div class="panel-toggle-btn" @click="panelCollapsed = !panelCollapsed">
      <el-icon :size="14"><DArrowLeft v-if="panelCollapsed" /><DArrowRight v-else /></el-icon>
    </div>

    <div class="process-panel__container" :style="{ width: panelCollapsed ? '0px' : `${width}px` }">
      <!-- 标题栏 -->
      <div class="panel-header">
        <span class="panel-header__icon" :class="elementIconClass"></span>
        <span class="panel-header__name">{{ drawerTitle }}</span>
        <el-tooltip :content="isAllExpanded ? '全部收起' : '全部展开'" placement="bottom">
          <el-button link class="panel-header__toggle" @click="toggleAll">
            <el-icon :size="16"><DArrowRight v-if="!isAllExpanded" /><DArrowLeft v-else /></el-icon>
          </el-button>
        </el-tooltip>
      </div>

      <el-collapse v-model="activeTab" :key="panelKey">
        <el-collapse-item name="base">
          <template #title><div class="panel-tab__title"><el-icon><InfoFilled /></el-icon>常规</div></template>
          <!-- 节点 ID 始终禁止手动编辑，由 bpmn-js 自动生成 -->
          <ElementBaseInfo :id-edit-disabled="true" :business-object="elementBusinessObject" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="message" v-if="elementType === 'Process'" key="message">
          <template #title><div class="panel-tab__title"><el-icon><ChatDotRound /></el-icon>消息与信号</div></template>
          <SignalAndMassage />
        </el-collapse-item>
        <el-collapse-item name="condition" v-if="conditionFormVisible" key="condition">
          <template #title><div class="panel-tab__title"><el-icon><Promotion /></el-icon>流转条件</div></template>
          <FlowCondition :business-object="elementBusinessObject" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="form" v-if="formVisible" key="form">
          <template #title><div class="panel-tab__title"><el-icon><Document /></el-icon>表单配置</div></template>
          <ElementForm :id="elementId" :type="elementType"
            @form-change="onFormChange"
            @save-disabled="onFormSaveDisabled" />
          <el-divider style="margin: 12px 0 8px;" />
          <div class="panel-tab__subtitle"><el-icon><Grid /></el-icon>字段权限</div>
          <FieldPermissionPanel
            :process-definition-key="processDefinitionKey"
            :node-id="elementId"
            :node-type="elementType"
            :form-definition-id="currentFormId"
            @config-change="onFieldPermissionConfigChange"
          />
          <!-- 按钮配置：仅 UserTask 显示，开始节点不显示 -->
          <template v-if="elementType === 'UserTask'">
            <el-divider style="margin: 12px 0 8px;" />
            <div class="panel-tab__subtitle"><el-icon><Operation /></el-icon>按钮配置</div>
            <ButtonConfigPanel
              :process-definition-key="processDefinitionKey"
              :node-id="elementId"
              :node-type="elementType"
              :form-definition-id="currentFormId"
              :cached-button-config="nodeConfigStore.get(elementId)?.buttonConfig || null"
              @config-change="onButtonConfigChange"
            />
          </template>
          <!-- 预览表单按钮 -->
          <el-divider style="margin: 12px 0 8px;" />
          <el-button type="primary" plain size="small" :icon="View" :disabled="!currentFormId" @click="handlePreviewForm">预览表单</el-button>
        </el-collapse-item>
        <el-collapse-item name="task" v-if="elementType.indexOf('Task') !== -1" key="task">
          <template #title><div class="panel-tab__title"><el-icon><Stamp /></el-icon>任务</div></template>
          <ElementTask :id="elementId" :type="elementType" :task-type="taskType" />
        </el-collapse-item>
        <el-collapse-item name="multiInstance" v-if="elementType.indexOf('Task') !== -1 || elementType === 'SubProcess' || elementType === 'CallActivity'" key="multiInstance">
          <template #title><div class="panel-tab__title"><el-icon><QuestionFilled /></el-icon>多实例</div></template>
          <ElementMultiInstance :business-object="elementBusinessObject" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="eventDefinition" v-if="isEvent" key="eventDefinition">
          <template #title><div class="panel-tab__title"><el-icon><Timer /></el-icon>事件定义</div></template>
          <ElementEvent :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="boundaryEvent" v-if="isBoundaryEvent" key="boundaryEvent">
          <template #title><div class="panel-tab__title"><el-icon><Warning /></el-icon>边界事件</div></template>
          <ElementBoundaryEvent :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="gateway" v-if="isInclusiveGateway" key="gateway">
          <template #title><div class="panel-tab__title"><el-icon><Connection /></el-icon>网关属性</div></template>
          <ElementGateway :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="subProcess" v-if="isSubProcess" key="subProcess">
          <template #title><div class="panel-tab__title"><el-icon><FolderOpened /></el-icon>子流程属性</div></template>
          <ElementSubProcess :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="callActivity" v-if="isCallActivity" key="callActivity">
          <template #title><div class="panel-tab__title"><el-icon><Link /></el-icon>调用活动</div></template>
          <ElementCallActivity :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="listeners" key="listeners">
          <template #title><div class="panel-tab__title"><el-icon><Bell /></el-icon>执行监听器</div></template>
          <ElementListeners :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="taskListeners" v-if="elementType === 'UserTask'" key="taskListeners">
          <template #title><div class="panel-tab__title"><el-icon><Bell /></el-icon>任务监听器</div></template>
          <UserTaskListeners :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="extensions" key="extensions">
          <template #title><div class="panel-tab__title"><el-icon><CirclePlus /></el-icon>扩展属性</div></template>
          <ElementProperties :id="elementId" :type="elementType" />
        </el-collapse-item>
        <el-collapse-item name="other" key="other">
          <template #title><div class="panel-tab__title"><el-icon><Promotion /></el-icon>其他</div></template>
          <ElementOtherConfig :id="elementId" />
        </el-collapse-item>
      </el-collapse>
    </div>

    <!-- 表单预览弹窗 -->
    <FormPreviewDialog
      v-model:visible="previewVisible"
      :node-name="elementName"
      :form-name="previewFormName"
      :form-schema="previewFormSchema"
      :form-conf="previewFormConf"
      :field-permissions="previewFieldPermissions"
      :button-config="previewButtonConfig"
      :node-type="elementType"
    />
  </div>
</template>

<script setup lang="ts">
import { InfoFilled, ChatDotRound, Promotion, Document, Stamp, QuestionFilled, Bell, CirclePlus, Timer, Warning, Connection, FolderOpened, Link, DArrowRight, DArrowLeft, Grid, Operation, View } from '@element-plus/icons-vue';
import ElementBaseInfo from './base/ElementBaseInfo.vue';
import FlowCondition from './flow-condition/FlowCondition.vue';
import ElementForm from '@/components/FormEngine/FormSelector.vue';
import FieldPermissionPanel from './field-permission/FieldPermissionPanel.vue';
import ButtonConfigPanel from './button-config/ButtonConfigPanel.vue';
import ElementTask from './task/ElementTask.vue';
import ElementMultiInstance from './multi-instance/ElementMultiInstance.vue';
import SignalAndMassage from './signal-message/SignalAndMessage.vue';
import ElementListeners from './listeners/ElementListeners.vue';
import UserTaskListeners from './listeners/UserTaskListeners.vue';
import ElementProperties from './properties/ElementProperties.vue';
import ElementOtherConfig from './other/ElementOtherConfig.vue';
import ElementEvent from './event/ElementEvent.vue';
import ElementBoundaryEvent from './boundary/ElementBoundaryEvent.vue';
import ElementGateway from './gateway/ElementGateway.vue';
import ElementSubProcess from './subprocess/ElementSubProcess.vue';
import ElementCallActivity from './call-activity/ElementCallActivity.vue';
import { batchSaveNodeConfig, deleteNodeConfig } from '@/api/flowable/nodeConfig';
import { getFormDefinition } from '@/api/form/definition';
import FormPreviewDialog from '@/components/FormEngine/FormPreviewDialog.vue';
import { ElMessage } from 'element-plus';
import Log from '../Log';

const typeIconMap: Record<string, string> = {
  Process: 'bpmn-icon-subprocess-expanded', StartEvent: 'bpmn-icon-start-event-none',
  EndEvent: 'bpmn-icon-end-event-none', UserTask: 'bpmn-icon-user-task',
  Task: 'bpmn-icon-task', ServiceTask: 'bpmn-icon-service-task',
  SendTask: 'bpmn-icon-send-task', ReceiveTask: 'bpmn-icon-receive-task',
  ScriptTask: 'bpmn-icon-script-task', ManualTask: 'bpmn-icon-manual-task',
  BusinessRuleTask: 'bpmn-icon-business-rule-task', CallActivity: 'bpmn-icon-call-activity',
  SubProcess: 'bpmn-icon-subprocess-expanded',
  ExclusiveGateway: 'bpmn-icon-gateway-xor', ParallelGateway: 'bpmn-icon-gateway-parallel',
  InclusiveGateway: 'bpmn-icon-gateway-or', ComplexGateway: 'bpmn-icon-gateway-complex',
  EventBasedGateway: 'bpmn-icon-gateway-eventbased',
  IntermediateThrowEvent: 'bpmn-icon-intermediate-event-none',
  IntermediateCatchEvent: 'bpmn-icon-intermediate-event-none',
  BoundaryEvent: 'bpmn-icon-intermediate-event-none',
  SequenceFlow: 'bpmn-icon-connection', DataObjectReference: 'bpmn-icon-data-object',
  DataStoreReference: 'bpmn-icon-data-store', TextAnnotation: 'bpmn-icon-text-annotation',
  Group: 'bpmn-icon-group', Participant: 'bpmn-icon-participant',
  Collaboration: 'bpmn-icon-subprocess-expanded',
};

const typeNameMap: Record<string, string> = {
  Process: '流程', StartEvent: '开始事件', EndEvent: '结束事件',
  UserTask: '用户任务', Task: '任务', ServiceTask: '服务任务',
  SendTask: '发送任务', ReceiveTask: '接收任务', ScriptTask: '脚本任务',
  ManualTask: '手工任务', BusinessRuleTask: '业务规则任务',
  CallActivity: '调用活动', SubProcess: '子流程',
  ExclusiveGateway: '排他网关', ParallelGateway: '并行网关',
  InclusiveGateway: '包容网关', ComplexGateway: '复杂网关',
  EventBasedGateway: '事件网关',
  IntermediateThrowEvent: '中间抛出事件', IntermediateCatchEvent: '中间捕获事件',
  BoundaryEvent: '边界事件', SequenceFlow: '顺序流',
  DataObjectReference: '数据对象', DataStoreReference: '数据存储',
  TextAnnotation: '文本注释', Group: '分组',
  Participant: '参与者', Collaboration: '协作',
};

interface Props {
  bpmnModeler?: any;
  prefix?: string;
  width?: number;
  idEditDisabled?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  bpmnModeler: null, prefix: 'flowable', width: 480, idEditDisabled: false
});

provide('prefix', props.prefix);
provide('width', props.width);

// 开始节点表单 ID（响应式），供子组件 inject 实时继承
const startEventFormId = ref<string>('');
provide('startEventFormId', startEventFormId);

// 面板收起/展开
const panelCollapsed = ref(false);

const taskType = ref(false);
const activeTab = ref<string | string[]>('base');
const elementId = ref('');
const elementType = ref('');
const elementName = ref('');
const elementBusinessObject = ref<any>({});
const conditionFormVisible = ref(false);
const formVisible = ref(false);
const timer = ref<any>(null);

// 节点配置面板所需的响应式数据
const processDefinitionKey = ref('');
const currentFormId = ref<string | null>(null);

// 表单预览弹窗相关
const previewVisible = ref(false);
const previewFormSchema = ref<any[]>([]);
const previewFormConf = ref<Record<string, any>>({});
const previewFieldPermissions = ref<any[]>([]);
const previewButtonConfig = ref<any[]>([]);
const previewFormName = ref('');

// 内存暂存所有节点配置（nodeId -> config），统一保存时批量提交
const nodeConfigStore = reactive(new Map<string, Record<string, any>>());
provide('nodeConfigStore', nodeConfigStore);

// 表单失效时禁用保存（由 FormSelector 的 FormStatusWarning 触发）
const formSaveDisabled = ref(false);

/** 表单失效警告：禁用/恢复保存功能 */
function onFormSaveDisabled(disabled: boolean) {
  formSaveDisabled.value = disabled;
}

// 子组件 configChange 事件处理：暂存到内存
function onFieldPermissionConfigChange(payload: { fieldPermissions: string }) {
  const nodeId = elementId.value;
  if (!nodeId) return;
  const existing = nodeConfigStore.get(nodeId) || {};
  nodeConfigStore.set(nodeId, {
    ...existing,
    processDefinitionKey: processDefinitionKey.value,
    nodeId,
    nodeType: elementType.value,
    formDefinitionId: currentFormId.value || undefined,
    fieldPermissions: payload.fieldPermissions
  });
}

function onButtonConfigChange(payload: { buttonConfig: string }) {
  const nodeId = elementId.value;
  if (!nodeId) return;
  const existing = nodeConfigStore.get(nodeId) || {};
  nodeConfigStore.set(nodeId, {
    ...existing,
    processDefinitionKey: processDefinitionKey.value,
    nodeId,
    nodeType: elementType.value,
    formDefinitionId: currentFormId.value || undefined,
    buttonConfig: payload.buttonConfig
  });
}

// 预览表单：从 nodeConfigStore 读取当前节点的暂存配置，通过 API 加载表单 Schema
async function handlePreviewForm() {
  const formId = currentFormId.value;
  if (!formId) {
    ElMessage.warning('当前节点未绑定表单');
    return;
  }
  try {
    // 加载表单 Schema
    const res = await getFormDefinition(formId);
    if (res.code === 200 && res.data) {
      const formDef = res.data;
      previewFormName.value = formDef.formName || '';
      if (formDef.formJson) {
        const parsed = JSON.parse(formDef.formJson);
        previewFormSchema.value = parsed.drawingList || [];
        previewFormConf.value = parsed.formConf || {};
      } else {
        previewFormSchema.value = [];
        previewFormConf.value = {};
      }
    }
    // 从 nodeConfigStore 读取当前节点的暂存配置
    const nodeId = elementId.value;
    const config = nodeConfigStore.get(nodeId) || {};
    // fieldPermissions 和 buttonConfig 在 nodeConfigStore 中以 JSON 字符串存储
    previewFieldPermissions.value = config.fieldPermissions
      ? (typeof config.fieldPermissions === 'string' ? JSON.parse(config.fieldPermissions) : config.fieldPermissions)
      : [];
    previewButtonConfig.value = config.buttonConfig
      ? (typeof config.buttonConfig === 'string' ? JSON.parse(config.buttonConfig) : config.buttonConfig)
      : [];
    previewVisible.value = true;
  } catch (e) {
    console.error('预览表单加载失败', e);
    ElMessage.error('预览表单加载失败');
  }
}

// 表单变更事件处理：更新 currentFormId，主动清除时清空该节点及所有继承节点的内存暂存配置
function onFormChange(formId: string | null, meta?: { cleared?: boolean }) {
  currentFormId.value = formId;
  if (meta?.cleared) {
    const nodeId = elementId.value;
    if (!nodeId) return;
    const procKey = processDefinitionKey.value;
    // 主动清除：将该节点配置标记为全部置空
    nodeConfigStore.set(nodeId, {
      processDefinitionKey: procKey,
      nodeId,
      nodeType: elementType.value,
      formDefinitionId: null,
      fieldPermissions: null,
      buttonConfig: null
    });
    // 如果清除的是开始节点，也要标记所有继承该表单的 UserTask 节点为清除
    if (elementType.value === 'StartEvent') {
      const registry = window.bpmnInstances?.elementRegistry;
      if (registry) {
        registry.forEach((el: any) => {
          if (el.type !== 'bpmn:UserTask') return;
          // 没有手动绑定 formKey 的 UserTask 就是继承节点
          const fk = el.businessObject?.formKey;
          if (!fk) {
            // 如果数据库中已有该节点的配置，标记为清除
            nodeConfigStore.set(el.id, {
              processDefinitionKey: procKey,
              nodeId: el.id,
              nodeType: 'UserTask',
              formDefinitionId: null,
              fieldPermissions: null,
              buttonConfig: null
            });
          }
        });
      }
    }
  }
}

// 统一保存所有暂存的节点配置（在"保存模型"时调用）
// 即使用户没有手动修改任何配置，也要为所有绑定了表单的节点生成默认记录
async function saveAllNodeConfigs() {
  // 扫描 elementRegistry，为所有有 formKey 的 StartEvent / UserTask 补充默认记录
  // 也包括通过继承获得表单的 UserTask（没有 formKey 但 startEventFormId 有值）
  const registry = window.bpmnInstances?.elementRegistry;
  if (registry) {
    const procEl = registry.find((el: any) => el.type === 'bpmn:Process');
    const procKey = procEl?.businessObject?.id || processDefinitionKey.value;
    // 获取开始节点的 formKey 用于判断继承
    const startEl = registry.find((el: any) => el.type === 'bpmn:StartEvent');
    const startFormKey = startEl?.businessObject?.formKey;

    registry.forEach((el: any) => {
      if (el.type !== 'bpmn:StartEvent' && el.type !== 'bpmn:UserTask') return;
      const nodeId = el.id;
      if (nodeConfigStore.has(nodeId)) return; // 用户已手动修改过，跳过

      const formKey = el.businessObject?.formKey;
      // 确定该节点的有效 formId：自身 formKey 优先，UserTask 无 formKey 时继承开始节点
      let effectiveFormId: string | null = formKey ? String(formKey) : null;
      if (!effectiveFormId && el.type === 'bpmn:UserTask' && startFormKey) {
        effectiveFormId = String(startFormKey);
      }
      if (!effectiveFormId) return;

      nodeConfigStore.set(nodeId, {
        processDefinitionKey: procKey,
        nodeId,
        nodeType: el.type.split(':')[1] || '',
        formDefinitionId: effectiveFormId
      });
    });
  }

  if (nodeConfigStore.size === 0) return;

  // 分离：已清除表单的节点需要删除记录，其余 batch-save
  const toSave: Record<string, any>[] = [];
  const toDelete: { processDefinitionKey: string; nodeId: string }[] = [];
  for (const config of nodeConfigStore.values()) {
    if (config.formDefinitionId === null || config.formDefinitionId === undefined) {
      if (config.processDefinitionKey && config.nodeId) {
        toDelete.push({ processDefinitionKey: config.processDefinitionKey, nodeId: config.nodeId });
      }
    } else {
      toSave.push(config);
    }
  }

  // 删除已清除表单的节点配置
  for (const d of toDelete) {
    try {
      await deleteNodeConfig(d.processDefinitionKey, d.nodeId);
    } catch (e) {
      console.warn('删除节点配置失败', d, e);
    }
  }

  // 批量保存有表单的节点配置
  if (toSave.length > 0) {
    await batchSaveNodeConfig(toSave);
  }

  nodeConfigStore.clear();
}

// 暴露给父组件调用
defineExpose({ saveAllNodeConfigs, formSaveDisabled });

// 用于强制刷新整个 collapse（扳手切换类型时 ID 会变，但万一不变就靠这个 key）
const panelKey = ref(0);

const drawerTitle = computed(() => {
  const name = elementName.value;
  const typeCN = typeNameMap[elementType.value] || elementType.value;
  return name ? `${name}（${typeCN}）` : typeCN;
});

const elementIconClass = computed(() => typeIconMap[elementType.value] || 'bpmn-icon-task');

const isEvent = computed(() => elementType.value.indexOf('Event') !== -1);
const isBoundaryEvent = computed(() => elementType.value === 'BoundaryEvent');
const isInclusiveGateway = computed(() => elementType.value === 'InclusiveGateway');
const isSubProcess = computed(() => elementType.value === 'SubProcess');
const isCallActivity = computed(() => elementType.value === 'CallActivity');

const allTabNames = computed(() => {
  const names = ['base'];
  if (elementType.value === 'Process') names.push('message');
  if (conditionFormVisible.value) names.push('condition');
  if (formVisible.value) names.push('form');
  if (elementType.value.indexOf('Task') !== -1) names.push('task');
  if (elementType.value.indexOf('Task') !== -1 || elementType.value === 'SubProcess' || elementType.value === 'CallActivity') names.push('multiInstance');
  if (isEvent.value) names.push('eventDefinition');
  if (isBoundaryEvent.value) names.push('boundaryEvent');
  if (isInclusiveGateway.value) names.push('gateway');
  if (isSubProcess.value) names.push('subProcess');
  if (isCallActivity.value) names.push('callActivity');
  names.push('listeners');
  if (elementType.value === 'UserTask') names.push('taskListeners');
  names.push('extensions', 'other');
  return names;
});

const isAllExpanded = computed(() => {
  const tabs = Array.isArray(activeTab.value) ? activeTab.value : [activeTab.value];
  return allTabNames.value.every(n => tabs.includes(n));
});

const toggleAll = () => {
  activeTab.value = isAllExpanded.value ? [] : [...allTabNames.value];
};

const initModels = () => {
  if (!props.bpmnModeler) {
    timer.value = setTimeout(() => initModels(), 10);
    return;
  }
  if (timer.value) clearTimeout(timer.value);

  window.bpmnInstances = {
    modeler: props.bpmnModeler,
    modeling: props.bpmnModeler.get('modeling'),
    moddle: props.bpmnModeler.get('moddle'),
    eventBus: props.bpmnModeler.get('eventBus'),
    bpmnFactory: props.bpmnModeler.get('bpmnFactory'),
    elementFactory: props.bpmnModeler.get('elementFactory'),
    elementRegistry: props.bpmnModeler.get('elementRegistry'),
    replace: props.bpmnModeler.get('replace'),
    selection: props.bpmnModeler.get('selection')
  };
  getActiveElement();
};

const getActiveElement = () => {
  initFormOnChanged(null);
  props.bpmnModeler.on('import.done', () => {
    initFormOnChanged(null);
  });

  // 选中元素变化（包括扳手 replace 后自动选中新元素）
  props.bpmnModeler.on('selection.changed', ({ newSelection }: any) => {
    initFormOnChanged(newSelection[0] || null);
  });

  // 元素属性变化（名称修改等）
  props.bpmnModeler.on('element.changed', ({ element }: any) => {
    // 检测 StartEvent 的 formKey 变化，实时更新 startEventFormId 供子组件继承
    if (element && element.type === 'bpmn:StartEvent') {
      const fk = element.businessObject?.formKey;
      startEventFormId.value = fk ? String(fk) : '';
    }
    if (element && element.id === elementId.value) {
      // 只更新 businessObject 快照和名称，不重置整个面板
      window.bpmnInstances.bpmnElement = element;
      elementName.value = element.businessObject?.name || '';
      elementBusinessObject.value = JSON.parse(JSON.stringify(element.businessObject));
      // 同步 formKey 变化到 currentFormId（含继承逻辑）
      const formKey = element.businessObject?.formKey;
      if (formKey) {
        currentFormId.value = String(formKey);
      } else if (elementType.value === 'UserTask' && startEventFormId.value) {
        currentFormId.value = startEventFormId.value;
      } else {
        currentFormId.value = null;
      }
    }
  });

  // 捕获 replace 操作：扳手切换类型后，旧元素被删除、新元素被创建
  // bpmn-js replace 会触发 selection.changed，新元素 ID 不同，上面的监听已经能处理
  // 但如果 ID 相同（某些场景），用 shape.changed 兜底
  props.bpmnModeler.on('shape.changed', ({ element }: any) => {
    if (element && element.id === elementId.value) {
      const newType = element.type.split(':')[1] || '';
      if (newType !== elementType.value) {
        // 类型变了，强制刷新整个面板
        initFormOnChanged(element);
        panelKey.value++;
      }
    }
  });
};

const initFormOnChanged = (element: any) => {
  let activatedElement = element;
  if (!activatedElement) {
    activatedElement =
      window.bpmnInstances.elementRegistry.find((el: any) => el.type === 'bpmn:Process') ??
      window.bpmnInstances.elementRegistry.find((el: any) => el.type === 'bpmn:Collaboration');
  }
  if (!activatedElement) return;

  Log.printBack(`select element changed: id: ${activatedElement.id} , type: ${activatedElement.businessObject.$type}`);
  Log.prettyInfo('businessObject', activatedElement.businessObject);

  window.bpmnInstances.bpmnElement = activatedElement;

  const newId = activatedElement.id;
  const newType = activatedElement.type.split(':')[1] || '';

  // 如果是不同元素或不同类型，强制刷新
  if (newId !== elementId.value || newType !== elementType.value) {
    panelKey.value++;
    // 切换节点时重置表单失效禁用状态，由新节点的 FormSelector 重新校验
    formSaveDisabled.value = false;
  }

  elementId.value = newId;
  elementType.value = newType;
  elementName.value = activatedElement.businessObject?.name || '';
  elementBusinessObject.value = JSON.parse(JSON.stringify(activatedElement.businessObject));

  conditionFormVisible.value = !!(
    elementType.value === 'SequenceFlow' &&
    activatedElement.source &&
    activatedElement.source.type.indexOf('StartEvent') === -1
  );
  formVisible.value = elementType.value === 'UserTask' || elementType.value === 'StartEvent';

  // 获取 processDefinitionKey（从 Process 元素的 id）
  const processElement = window.bpmnInstances.elementRegistry.find(
    (el: any) => el.type === 'bpmn:Process'
  );
  processDefinitionKey.value = processElement?.businessObject?.id || '';

  // 初始化 startEventFormId（从 StartEvent 元素读取 formKey）
  const startEvent = window.bpmnInstances.elementRegistry.find(
    (el: any) => el.type === 'bpmn:StartEvent'
  );
  const startFk = startEvent?.businessObject?.formKey;
  startEventFormId.value = startFk ? String(startFk) : '';

  // 获取当前节点的 formKey 作为 currentFormId
  // 节点无手动绑定表单时，UserTask 使用 startEventFormId 作为有效表单 ID（继承机制）
  const formKey = activatedElement.businessObject?.formKey;
  if (formKey) {
    currentFormId.value = String(formKey);
  } else if (newType === 'UserTask' && startEventFormId.value) {
    currentFormId.value = startEventFormId.value;
  } else {
    currentFormId.value = null;
  }
};

watch(elementId, () => {
  activeTab.value = 'base';
  taskType.value = false;
});

// 开始节点表单变化时，若当前选中的 UserTask 无手动绑定表单，实时更新 currentFormId（继承机制）
watch(startEventFormId, (newVal) => {
  if (elementType.value !== 'UserTask') return;
  const bpmnElement = window.bpmnInstances?.bpmnElement;
  const formKey = bpmnElement?.businessObject?.formKey;
  if (!formKey) {
    currentFormId.value = newVal || null;
  }
});

initModels();

onBeforeUnmount(() => {
  window.bpmnInstances = null;
});
</script>

<style scoped lang="scss">
.process-panel__wrapper {
  position: relative;
  display: flex;
  flex-shrink: 0;
}

.panel-toggle-btn {
  position: absolute;
  left: -20px;
  top: 50%;
  transform: translateY(-50%);
  width: 20px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--el-fill-color, #f0f2f5);
  border: 1px solid var(--el-border-color, #dcdfe6);
  border-right: none;
  border-radius: 4px 0 0 4px;
  cursor: pointer;
  z-index: 11;
  color: var(--el-text-color-regular, #606266);
  &:hover {
    background: var(--el-fill-color-dark, #e6e8eb);
    color: var(--el-color-primary, #409eff);
  }
}

.process-panel__container {
  box-sizing: border-box;
  border-left: 1px solid var(--el-border-color-lighter, #eeeeee);
  box-shadow: 0 0 8px var(--el-border-color-extra-light, #cccccc);
  max-height: 100%;
  height: 100%;
  overflow-x: hidden;
  overflow-y: auto;
  transition: width 0.3s ease;
  background: var(--el-bg-color, #fff);
}

.process-panel__container[style*="width: 0"] {
  border-left: none;
  box-shadow: none;
  overflow: hidden;
}

.panel-header {
  display: flex;
  align-items: center;
  padding: 10px 16px;
  border-bottom: 1px solid var(--el-border-color-light, #e8e8e8);
  background: var(--el-bg-color-page, #fafafa);
  position: sticky;
  top: 0;
  z-index: 10;
}
.panel-header__icon {
  font-size: 22px;
  margin-right: 8px;
  color: var(--el-color-primary, #409eff);
}
.panel-header__name {
  flex: 1;
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.panel-header__toggle {
  margin-left: 8px;
  color: var(--el-text-color-secondary, #909399);
  &:hover { color: var(--el-color-primary, #409eff); }
}

.panel-tab__subtitle {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-regular, #606266);
  padding: 0 12px 6px;
}
</style>
