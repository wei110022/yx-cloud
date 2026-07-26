<template>
  <div class="panel-tab__content">
    <div v-if="!currentEventComponent" style="padding: 8px 16px; color: #999">
      当前事件无需额外配置（普通{{ props.type === 'StartEvent' ? '开始' : props.type === 'EndEvent' ? '结束' : '' }}事件）
    </div>
    <component :is="currentEventComponent" :id="props.id" :type="props.type" :key="eventDefType" v-if="currentEventComponent" />
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const TimerEventDef = defineAsyncComponent(() => import('./event-components/TimerEventDef.vue'));
const MessageEventDef = defineAsyncComponent(() => import('./event-components/MessageEventDef.vue'));
const SignalEventDef = defineAsyncComponent(() => import('./event-components/SignalEventDef.vue'));
const ErrorEventDef = defineAsyncComponent(() => import('./event-components/ErrorEventDef.vue'));
const TerminateEventDef = defineAsyncComponent(() => import('./event-components/TerminateEventDef.vue'));
const CompensateEventDef = defineAsyncComponent(() => import('./event-components/CompensateEventDef.vue'));
const ConditionalEventDef = defineAsyncComponent(() => import('./event-components/ConditionalEventDef.vue'));
const EscalationEventDef = defineAsyncComponent(() => import('./event-components/EscalationEventDef.vue'));
const LinkEventDef = defineAsyncComponent(() => import('./event-components/LinkEventDef.vue'));
const CancelEventDef = defineAsyncComponent(() => import('./event-components/CancelEventDef.vue'));

const installedComponent: Record<string, any> = {
  'bpmn:TimerEventDefinition': TimerEventDef,
  'bpmn:MessageEventDefinition': MessageEventDef,
  'bpmn:SignalEventDefinition': SignalEventDef,
  'bpmn:ErrorEventDefinition': ErrorEventDef,
  'bpmn:TerminateEventDefinition': TerminateEventDef,
  'bpmn:CompensateEventDefinition': CompensateEventDef,
  'bpmn:ConditionalEventDefinition': ConditionalEventDef,
  'bpmn:EscalationEventDefinition': EscalationEventDef,
  'bpmn:LinkEventDefinition': LinkEventDef,
  'bpmn:CancelEventDefinition': CancelEventDef,
};

// 用一个响应式变量追踪当前事件定义类型，解决切换类型后不刷新的问题
const eventDefType = ref('');

const currentEventComponent = computed(() => {
  const t = eventDefType.value;
  return t ? (installedComponent[t] || null) : null;
});

const refreshEventDefType = () => {
  const bo = window.bpmnInstances?.bpmnElement?.businessObject;
  const defs = bo?.eventDefinitions;
  eventDefType.value = (defs && defs.length > 0) ? defs[0].$type : '';
};

watch(() => props.id, () => {
  nextTick(() => refreshEventDefType());
}, { immediate: true });

// 监听 element.changed 来捕获扳手切换类型后 eventDefinitions 的变化
let offElementChanged: (() => void) | null = null;

onMounted(() => {
  const eventBus = window.bpmnInstances?.eventBus;
  if (eventBus) {
    const handler = ({ element }: any) => {
      if (element && element.id === props.id) {
        refreshEventDefType();
      }
    };
    eventBus.on('element.changed', handler);
    offElementChanged = () => eventBus.off('element.changed', handler);
  }
});

onBeforeUnmount(() => {
  offElementChanged?.();
});
</script>

<style scoped lang="scss">
.panel-tab__content {
  padding: 16px 0;
}
</style>
