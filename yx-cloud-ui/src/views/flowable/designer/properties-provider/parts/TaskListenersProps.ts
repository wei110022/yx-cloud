/**
 * 任务监听器（Task Listeners）属性
 * 支持添加、编辑、删除任务监听器（仅用于用户任务）
 */

import { 
  TextFieldEntry, 
  SelectEntry,
  isTextFieldEntryEdited,
  isSelectEntryEdited
} from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'
import { getBusinessObject } from 'bpmn-js/lib/util/ModelUtil'
import { createElement } from '../utils/ElementUtil'
import { getExtensionElementsList } from '../utils/ExtensionElementsUtil'

export default function taskListenersProps(element: any, translate: any) {
  const listeners = getTaskListeners(element) || []

  const items = listeners.map((listener: any, index: number) => {
    const id = element.id + '-taskListener-' + index
    return {
      id,
      label: getListenerLabel(listener),
      entries: TaskListenerGroup({
        idPrefix: id,
        element,
        listener
      }),
      autoFocusEntry: id + '-event',
      remove: removeFactory({ element, listener })
    }
  })

  return {
    id: 'taskListeners',
    element,
    label: translate('任务监听器'),
    items,
    add: addFactory({ element }),
    shouldSort: false
  }
}

function TaskListenerGroup(props: any) {
  const { idPrefix, element, listener } = props

  return [
    {
      id: idPrefix + '-event',
      element,
      listener,
      component: EventEntry,
      isEdited: isSelectEntryEdited
    },
    {
      id: idPrefix + '-listenerType',
      element,
      listener,
      component: ListenerTypeEntry,
      isEdited: isSelectEntryEdited
    },
    {
      id: idPrefix + '-listenerValue',
      element,
      listener,
      component: ListenerValueEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function EventEntry(props: any) {
  const { element, listener, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')

  const getValue = () => {
    return listener.event || 'create'
  }

  const setValue = (value: string) => {
    modeling.updateModdleProperties(element, listener, {
      event: value
    })
  }

  const getOptions = () => {
    return [
      { label: 'create', value: 'create' },
      { label: 'assignment', value: 'assignment' },
      { label: 'complete', value: 'complete' },
      { label: 'delete', value: 'delete' }
    ]
  }

  return SelectEntry({
    id,
    element,
    label: translate('事件类型'),
    getValue,
    setValue,
    getOptions
  })
}

function ListenerTypeEntry(props: any) {
  const { element, listener, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')

  const getValue = () => {
    if (listener.class) return 'class'
    if (listener.expression) return 'expression'
    if (listener.delegateExpression) return 'delegateExpression'
    return 'class'
  }

  const setValue = (value: string) => {
    const props: any = {
      class: undefined,
      expression: undefined,
      delegateExpression: undefined
    }
    
    // 保留当前值或设置空字符串
    const currentValue = listener[value] || ''
    props[value] = currentValue || ''
    
    modeling.updateModdleProperties(element, listener, props)
  }

  const getOptions = () => {
    return [
      { label: 'Java 类', value: 'class' },
      { label: '表达式', value: 'expression' },
      { label: '委托表达式', value: 'delegateExpression' }
    ]
  }

  return SelectEntry({
    id,
    element,
    label: translate('监听器类型'),
    getValue,
    setValue,
    getOptions
  })
}

function ListenerValueEntry(props: any) {
  const { element, listener, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return listener.class || listener.expression || listener.delegateExpression || ''
  }

  const setValue = (value: string) => {
    const type = listener.class ? 'class' : 
                 listener.expression ? 'expression' : 
                 'delegateExpression'
    
    modeling.updateModdleProperties(element, listener, {
      [type]: value || undefined
    })
  }

  const getLabel = () => {
    if (listener.class) return translate('Java 类名')
    if (listener.expression) return translate('表达式')
    if (listener.delegateExpression) return translate('委托表达式')
    return translate('值')
  }

  return TextFieldEntry({
    id,
    element,
    label: getLabel(),
    getValue,
    setValue,
    debounce
  })
}

// 获取任务监听器列表
function getTaskListeners(element: any) {
  const bo = getBusinessObject(element)
  return getExtensionElementsList(bo, 'flowable:TaskListener')
}

// 添加监听器工厂函数
function addFactory(props: any) {
  const { element } = props

  return function (event: any) {
    const commands = []
    const businessObject = getBusinessObject(element)
    const bpmnFactory = useService('bpmnFactory')
    const commandStack = useService('commandStack')

    // 创建新的任务监听器
    const listener = createElement(
      'flowable:TaskListener',
      {
        event: 'create',
        class: ''
      },
      businessObject,
      bpmnFactory
    )

    // 获取或创建 extensionElements
    let extensionElements = businessObject.extensionElements
    if (!extensionElements) {
      extensionElements = createElement(
        'bpmn:ExtensionElements',
        { values: [] },
        businessObject,
        bpmnFactory
      )
    }

    // 添加监听器到 extensionElements
    const values = extensionElements.get('values')
    values.push(listener)

    // 更新元素
    commands.push({
      cmd: 'element.updateModdleProperties',
      context: {
        element,
        moddleElement: businessObject,
        properties: {
          extensionElements: extensionElements
        }
      }
    })

    commandStack.execute('properties-panel.multi-command-executor', commands)
  }
}

// 删除监听器工厂函数
function removeFactory(props: any) {
  const { element, listener } = props

  return function (event: any) {
    const businessObject = getBusinessObject(element)
    const extensionElements = businessObject.extensionElements
    const bpmnFactory = useService('bpmnFactory')
    const commandStack = useService('commandStack')

    if (!extensionElements) return

    const values = extensionElements.get('values').filter((e: any) => e !== listener)

    let newExtensionElements
    if (values.length > 0) {
      newExtensionElements = createElement(
        'bpmn:ExtensionElements',
        { values: values },
        businessObject,
        bpmnFactory
      )
    }

    commandStack.execute('element.updateModdleProperties', {
      element,
      moddleElement: businessObject,
      properties: {
        extensionElements: newExtensionElements
      }
    })
  }
}

// 获取监听器标签
function getListenerLabel(listener: any) {
  const event = listener.event || 'create'
  const type = listener.class ? 'class' : 
               listener.expression ? 'expression' : 
               listener.delegateExpression ? 'delegateExpression' : 'class'
  const value = listener[type] || '(未设置)'
  return `${event} - ${value}`
}
