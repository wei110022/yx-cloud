/**
 * Flowable 属性提供器
 * 扩展用户任务的 Flowable 特有属性
 */

import { is } from 'bpmn-js/lib/util/ModelUtil'

// 用户任务属性组
import assigneeProps from './parts/AssigneeProps'
import candidateUsersProps from './parts/CandidateUsersProps'
import candidateGroupsProps from './parts/CandidateGroupsProps'
import dueDateProps from './parts/DueDateProps'
import priorityProps from './parts/PriorityProps'
import formKeyProps from './parts/FormKeyProps'

// 服务任务属性组
import javaClassProps from './parts/JavaClassProps'
import expressionProps from './parts/ExpressionProps'
import delegateExpressionProps from './parts/DelegateExpressionProps'

// 脚本任务属性组
import scriptFormatProps from './parts/ScriptFormatProps'
import scriptProps from './parts/ScriptProps'

// 监听器属性组
import executionListenersProps from './parts/ExecutionListenersProps'
import taskListenersProps from './parts/TaskListenersProps'

// 多实例属性组
import multiInstanceProps from './parts/MultiInstanceProps'

// 网关/连线属性组
import conditionExpressionProps from './parts/ConditionExpressionProps'
import defaultFlowProps from './parts/DefaultFlowProps'

const LOW_PRIORITY = 500

/**
 * Flowable 属性提供器构造函数
 * 使用 prototype 挂载 getGroups，确保 bpmn-js-properties-panel 能正确识别
 */
export default function FlowablePropertiesProvider(
  propertiesPanel: any,
  translate: any,
  injector: any
) {
  this._translate = translate
  propertiesPanel.registerProvider(LOW_PRIORITY, this)
}

FlowablePropertiesProvider.$inject = ['propertiesPanel', 'translate', 'injector']

FlowablePropertiesProvider.prototype.getGroups = function (element: any) {
  const translate = this._translate

  return function (groups: any[]) {
    // 为用户任务添加 Flowable 属性
    if (is(element, 'bpmn:UserTask')) {
      groups.push(createUserTaskFlowableGroup(element, translate))
      groups.push(createTaskListenersGroup(element, translate))
    }

    // 为服务任务添加 Flowable 属性
    if (is(element, 'bpmn:ServiceTask')) {
      groups.push(createServiceTaskFlowableGroup(element, translate))
    }

    // 为脚本任务添加 Flowable 属性
    if (is(element, 'bpmn:ScriptTask')) {
      groups.push(createScriptTaskFlowableGroup(element, translate))
    }

    // 为连线添加条件表达式
    if (is(element, 'bpmn:SequenceFlow')) {
      groups.push(createSequenceFlowGroup(element, translate))
    }

    // 为网关添加默认流
    if (supportsDefaultFlow(element)) {
      groups.push(createGatewayGroup(element, translate))
    }

    // 为支持多实例的元素添加多实例配置组
    if (supportsMultiInstance(element)) {
      groups.push(createMultiInstanceGroup(element, translate))
    }

    // 为所有支持执行监听器的元素添加执行监听器组
    if (supportsExecutionListeners(element)) {
      groups.push(createExecutionListenersGroup(element, translate))
    }

    return groups
  }
}

// ===== 属性组创建函数 =====

function createUserTaskFlowableGroup(element: any, translate: any) {
  return {
    id: 'flowable',
    label: translate('Flowable 属性'),
    entries: [
      ...assigneeProps(element, translate),
      ...candidateUsersProps(element, translate),
      ...candidateGroupsProps(element, translate),
      ...dueDateProps(element, translate),
      ...priorityProps(element, translate),
      ...formKeyProps(element, translate)
    ]
  }
}

function createServiceTaskFlowableGroup(element: any, translate: any) {
  return {
    id: 'flowable',
    label: translate('Flowable 属性'),
    entries: [
      ...javaClassProps(element, translate),
      ...expressionProps(element, translate),
      ...delegateExpressionProps(element, translate)
    ]
  }
}

function createScriptTaskFlowableGroup(element: any, translate: any) {
  return {
    id: 'flowable',
    label: translate('Flowable 属性'),
    entries: [
      ...scriptFormatProps(element, translate),
      ...scriptProps(element, translate)
    ]
  }
}

function createExecutionListenersGroup(element: any, translate: any) {
  return {
    id: 'executionListeners',
    label: translate('执行监听器'),
    entries: [executionListenersProps(element, translate)]
  }
}

function createTaskListenersGroup(element: any, translate: any) {
  return {
    id: 'taskListeners',
    label: translate('任务监听器'),
    entries: [taskListenersProps(element, translate)]
  }
}

function createMultiInstanceGroup(element: any, translate: any) {
  return {
    id: 'multiInstance',
    label: translate('多实例配置（会签）'),
    entries: multiInstanceProps(element, translate)
  }
}

function createSequenceFlowGroup(element: any, translate: any) {
  return {
    id: 'sequenceFlow',
    label: translate('连线属性'),
    entries: [
      ...conditionExpressionProps(element, translate)
    ]
  }
}

function createGatewayGroup(element: any, translate: any) {
  return {
    id: 'gateway',
    label: translate('网关属性'),
    entries: [
      ...defaultFlowProps(element, translate)
    ]
  }
}

// ===== 元素类型判断函数 =====

function supportsMultiInstance(element: any) {
  return is(element, 'bpmn:Task') ||
         is(element, 'bpmn:UserTask') ||
         is(element, 'bpmn:ServiceTask') ||
         is(element, 'bpmn:ScriptTask') ||
         is(element, 'bpmn:BusinessRuleTask') ||
         is(element, 'bpmn:ManualTask') ||
         is(element, 'bpmn:SendTask') ||
         is(element, 'bpmn:ReceiveTask') ||
         is(element, 'bpmn:CallActivity') ||
         is(element, 'bpmn:SubProcess')
}

function supportsDefaultFlow(element: any) {
  return is(element, 'bpmn:ExclusiveGateway') ||
         is(element, 'bpmn:InclusiveGateway') ||
         is(element, 'bpmn:ComplexGateway')
}

function supportsExecutionListeners(element: any) {
  return is(element, 'bpmn:Process') ||
         is(element, 'bpmn:Task') ||
         is(element, 'bpmn:UserTask') ||
         is(element, 'bpmn:ServiceTask') ||
         is(element, 'bpmn:ScriptTask') ||
         is(element, 'bpmn:BusinessRuleTask') ||
         is(element, 'bpmn:ManualTask') ||
         is(element, 'bpmn:SendTask') ||
         is(element, 'bpmn:ReceiveTask') ||
         is(element, 'bpmn:CallActivity') ||
         is(element, 'bpmn:SubProcess') ||
         is(element, 'bpmn:Gateway') ||
         is(element, 'bpmn:SequenceFlow') ||
         is(element, 'bpmn:StartEvent') ||
         is(element, 'bpmn:IntermediateCatchEvent') ||
         is(element, 'bpmn:IntermediateThrowEvent') ||
         is(element, 'bpmn:EndEvent')
}
