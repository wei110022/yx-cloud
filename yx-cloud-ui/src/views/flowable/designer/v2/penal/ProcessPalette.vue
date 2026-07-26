<template>
  <div class="process-palette">
    <div class="palette-tree" v-for="group in paletteGroups" :key="group.name">
      <div class="palette-tree__header" @click="toggleGroup(group.name)">
        <el-icon :size="12" class="palette-tree__arrow" :class="{ 'is-open': openGroups.includes(group.name) }">
          <CaretRight />
        </el-icon>
        <span class="palette-tree__label">{{ group.label }}</span>
      </div>
      <div class="palette-tree__body" v-show="openGroups.includes(group.name)">
        <div
          class="palette-node"
          v-for="node in group.children"
          :key="node.type"
          :title="node.label"
          draggable="true"
          @dragstart="onDragStart($event, node.type)"
        >
          <span class="palette-node__icon" :class="node.icon"></span>
          <span class="palette-node__label">{{ node.label }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { CaretRight } from '@element-plus/icons-vue';

interface PaletteNode {
  type: string;
  label: string;
  icon: string;
}

interface PaletteGroup {
  name: string;
  label: string;
  children: PaletteNode[];
}

const paletteGroups: PaletteGroup[] = [
  {
    name: 'startEvent', label: '启动事件',
    children: [
      { type: 'StartEvent', label: '空启动事件', icon: 'bpmn-icon-start-event-none' },
      { type: 'StartEvent:TimerEventDefinition', label: '定时启动事件', icon: 'bpmn-icon-start-event-timer' },
      { type: 'StartEvent:MessageEventDefinition', label: '消息启动事件', icon: 'bpmn-icon-start-event-message' },
      { type: 'StartEvent:SignalEventDefinition', label: '信号启动事件', icon: 'bpmn-icon-start-event-signal' },
      { type: 'StartEvent:ConditionalEventDefinition', label: '条件启动事件', icon: 'bpmn-icon-start-event-condition' },
      { type: 'StartEvent:ErrorEventDefinition', label: '错误启动事件', icon: 'bpmn-icon-start-event-error' },
      { type: 'StartEvent:EscalationEventDefinition', label: '升级启动事件', icon: 'bpmn-icon-start-event-escalation' },
      { type: 'StartEvent:CompensateEventDefinition', label: '补偿启动事件', icon: 'bpmn-icon-start-event-compensation' },
    ]
  },
  {
    name: 'task', label: '任务',
    children: [
      { type: 'Task', label: '任务', icon: 'bpmn-icon-task' },
      { type: 'UserTask', label: '用户任务', icon: 'bpmn-icon-user-task' },
      { type: 'ServiceTask', label: '服务任务', icon: 'bpmn-icon-service-task' },
      { type: 'ScriptTask', label: '脚本任务', icon: 'bpmn-icon-script-task' },
      { type: 'SendTask', label: '发送任务', icon: 'bpmn-icon-send-task' },
      { type: 'ReceiveTask', label: '接收任务', icon: 'bpmn-icon-receive-task' },
      { type: 'ManualTask', label: '手工任务', icon: 'bpmn-icon-manual-task' },
      { type: 'BusinessRuleTask', label: '业务规则任务', icon: 'bpmn-icon-business-rule-task' },
      { type: 'CallActivity', label: '调用活动', icon: 'bpmn-icon-call-activity' },
    ]
  },
  {
    name: 'structure', label: '结构',
    children: [
      { type: 'SubProcess', label: '子流程', icon: 'bpmn-icon-subprocess-expanded' },
      { type: 'SubProcess:collapsed', label: '折叠子流程', icon: 'bpmn-icon-subprocess-collapsed' },
      { type: 'Transaction', label: '事务', icon: 'bpmn-icon-transaction' },
      { type: 'EventSubProcess', label: '事件子流程', icon: 'bpmn-icon-event-subprocess-expanded' },
    ]
  },
  {
    name: 'gateway', label: '网关',
    children: [
      { type: 'ExclusiveGateway', label: '排他网关', icon: 'bpmn-icon-gateway-xor' },
      { type: 'ParallelGateway', label: '并行网关', icon: 'bpmn-icon-gateway-parallel' },
      { type: 'InclusiveGateway', label: '包容网关', icon: 'bpmn-icon-gateway-or' },
      { type: 'ComplexGateway', label: '复杂网关', icon: 'bpmn-icon-gateway-complex' },
      { type: 'EventBasedGateway', label: '事件网关', icon: 'bpmn-icon-gateway-eventbased' },
    ]
  },
  {
    name: 'boundaryEvent', label: '边界事件',
    children: [
      { type: 'BoundaryEvent:TimerEventDefinition', label: '定时边界事件', icon: 'bpmn-icon-intermediate-event-catch-timer' },
      { type: 'BoundaryEvent:MessageEventDefinition', label: '消息边界事件', icon: 'bpmn-icon-intermediate-event-catch-message' },
      { type: 'BoundaryEvent:SignalEventDefinition', label: '信号边界事件', icon: 'bpmn-icon-intermediate-event-catch-signal' },
      { type: 'BoundaryEvent:ErrorEventDefinition', label: '错误边界事件', icon: 'bpmn-icon-intermediate-event-catch-error' },
      { type: 'BoundaryEvent:EscalationEventDefinition', label: '升级边界事件', icon: 'bpmn-icon-intermediate-event-catch-escalation' },
      { type: 'BoundaryEvent:ConditionalEventDefinition', label: '条件边界事件', icon: 'bpmn-icon-intermediate-event-catch-condition' },
      { type: 'BoundaryEvent:CancelEventDefinition', label: '取消边界事件', icon: 'bpmn-icon-intermediate-event-catch-cancel' },
      { type: 'BoundaryEvent:CompensateEventDefinition', label: '补偿边界事件', icon: 'bpmn-icon-intermediate-event-catch-compensation' },
    ]
  },
  {
    name: 'intermediateCatch', label: '中间捕捉事件',
    children: [
      { type: 'IntermediateCatchEvent:TimerEventDefinition', label: '定时捕捉', icon: 'bpmn-icon-intermediate-event-catch-timer' },
      { type: 'IntermediateCatchEvent:MessageEventDefinition', label: '消息捕捉', icon: 'bpmn-icon-intermediate-event-catch-message' },
      { type: 'IntermediateCatchEvent:SignalEventDefinition', label: '信号捕捉', icon: 'bpmn-icon-intermediate-event-catch-signal' },
      { type: 'IntermediateCatchEvent:ConditionalEventDefinition', label: '条件捕捉', icon: 'bpmn-icon-intermediate-event-catch-condition' },
      { type: 'IntermediateCatchEvent:LinkEventDefinition', label: '链接捕捉', icon: 'bpmn-icon-intermediate-event-catch-link' },
    ]
  },
  {
    name: 'intermediateThrow', label: '中间抛出事件',
    children: [
      { type: 'IntermediateThrowEvent', label: '空抛出事件', icon: 'bpmn-icon-intermediate-event-none' },
      { type: 'IntermediateThrowEvent:MessageEventDefinition', label: '消息抛出', icon: 'bpmn-icon-intermediate-event-throw-message' },
      { type: 'IntermediateThrowEvent:SignalEventDefinition', label: '信号抛出', icon: 'bpmn-icon-intermediate-event-throw-signal' },
      { type: 'IntermediateThrowEvent:EscalationEventDefinition', label: '升级抛出', icon: 'bpmn-icon-intermediate-event-throw-escalation' },
      { type: 'IntermediateThrowEvent:CompensateEventDefinition', label: '补偿抛出', icon: 'bpmn-icon-intermediate-event-throw-compensation' },
      { type: 'IntermediateThrowEvent:LinkEventDefinition', label: '链接抛出', icon: 'bpmn-icon-intermediate-event-throw-link' },
    ]
  },
  {
    name: 'endEvent', label: '结束事件',
    children: [
      { type: 'EndEvent', label: '空结束事件', icon: 'bpmn-icon-end-event-none' },
      { type: 'EndEvent:ErrorEventDefinition', label: '错误结束', icon: 'bpmn-icon-end-event-error' },
      { type: 'EndEvent:MessageEventDefinition', label: '消息结束', icon: 'bpmn-icon-end-event-message' },
      { type: 'EndEvent:SignalEventDefinition', label: '信号结束', icon: 'bpmn-icon-end-event-signal' },
      { type: 'EndEvent:EscalationEventDefinition', label: '升级结束', icon: 'bpmn-icon-end-event-escalation' },
      { type: 'EndEvent:CompensateEventDefinition', label: '补偿结束', icon: 'bpmn-icon-end-event-compensation' },
      { type: 'EndEvent:CancelEventDefinition', label: '取消结束', icon: 'bpmn-icon-end-event-cancel' },
      { type: 'EndEvent:TerminateEventDefinition', label: '终止结束', icon: 'bpmn-icon-end-event-terminate' },
    ]
  },
  {
    name: 'pool', label: '泳道',
    children: [
      { type: 'Participant', label: '泳道/池', icon: 'bpmn-icon-participant' },
    ]
  },
  {
    name: 'artifact', label: '工件',
    children: [
      { type: 'DataObjectReference', label: '数据对象', icon: 'bpmn-icon-data-object' },
      { type: 'DataStoreReference', label: '数据存储', icon: 'bpmn-icon-data-store' },
      { type: 'Group', label: '分组', icon: 'bpmn-icon-group' },
      { type: 'TextAnnotation', label: '文本注释', icon: 'bpmn-icon-text-annotation' },
    ]
  },
];

// 默认展开启动事件和任务
const openGroups = ref<string[]>(['startEvent', 'task']);

function toggleGroup(name: string) {
  const idx = openGroups.value.indexOf(name);
  if (idx >= 0) openGroups.value.splice(idx, 1);
  else openGroups.value.push(name);
}

function onDragStart(event: DragEvent, typeStr: string) {
  // typeStr 格式: "StartEvent" 或 "StartEvent:TimerEventDefinition"
  event.dataTransfer!.setData('bpmn/type', typeStr);
  event.dataTransfer!.effectAllowed = 'copy';
}
</script>

<style scoped lang="scss">
.process-palette {
  box-sizing: border-box;
  width: 180px;
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
  border-right: 1px solid var(--el-border-color-light, #e4e7ed);
  background: var(--el-bg-color, #fff);
  flex-shrink: 0;
  user-select: none;
  font-size: 13px;

  scrollbar-width: none;
  -ms-overflow-style: none;
  &::-webkit-scrollbar { display: none; }
}

.palette-tree + .palette-tree {
  border-top: 1px solid var(--el-border-color-lighter, #ebeef5);
}

.palette-tree__header {
  display: flex;
  align-items: center;
  padding: 8px 10px;
  cursor: pointer;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
  font-size: 13px;
  &:hover { background: var(--el-fill-color-light, #f0f2f5); }
}

.palette-tree__arrow {
  transition: transform 0.2s;
  margin-right: 6px;
  color: var(--el-text-color-secondary, #909399);
  &.is-open { transform: rotate(90deg); }
}

.palette-tree__label {
  flex: 1;
}

.palette-tree__body {
  padding: 0 0 4px;
}

.palette-node {
  display: flex;
  align-items: center;
  padding: 5px 10px 5px 28px;
  cursor: grab;
  border-radius: 4px;
  margin: 1px 6px;
  transition: background 0.15s;

  &:hover {
    background: var(--el-color-primary-light-9, #ecf5ff);
    .palette-node__label { color: var(--el-color-primary, #409eff); }
    .palette-node__icon { color: var(--el-color-primary, #409eff); }
  }
  &:active { cursor: grabbing; background: var(--el-color-primary-light-7, #d9ecff); }
}

.palette-node__icon {
  font-size: 20px;
  margin-right: 8px;
  color: var(--el-text-color-regular, #606266);
  flex-shrink: 0;
}

.palette-node__label {
  font-size: 12px;
  color: var(--el-text-color-primary, #303133);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
