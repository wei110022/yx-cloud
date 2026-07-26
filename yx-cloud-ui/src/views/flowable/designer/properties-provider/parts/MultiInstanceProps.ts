/**
 * 多实例（会签）配置属性
 * 支持串行/并行多实例任务
 */

import { 
  TextFieldEntry, 
  isTextFieldEntryEdited,
  CheckboxEntry,
  isCheckboxEntryEdited
} from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'
import { getBusinessObject } from 'bpmn-js/lib/util/ModelUtil'

export default function multiInstanceProps(element: any, translate: any) {
  const businessObject = getBusinessObject(element)
  const loopCharacteristics = businessObject.loopCharacteristics
  
  // 如果没有多实例配置，不显示这些属性
  if (!loopCharacteristics || loopCharacteristics.$type !== 'bpmn:MultiInstanceLoopCharacteristics') {
    return []
  }
  
  return [
    {
      id: 'multiInstance-isSequential',
      element,
      component: IsSequentialEntry,
      isEdited: isCheckboxEntryEdited
    },
    {
      id: 'multiInstance-loopCardinality',
      element,
      component: LoopCardinalityEntry,
      isEdited: isTextFieldEntryEdited
    },
    {
      id: 'multiInstance-collection',
      element,
      component: CollectionEntry,
      isEdited: isTextFieldEntryEdited
    },
    {
      id: 'multiInstance-elementVariable',
      element,
      component: ElementVariableEntry,
      isEdited: isTextFieldEntryEdited
    },
    {
      id: 'multiInstance-completionCondition',
      element,
      component: CompletionConditionEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

/**
 * 串行/并行配置
 */
function IsSequentialEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const bpmnFactory = useService('bpmnFactory')

  const getValue = () => {
    const businessObject = getBusinessObject(element)
    const loopCharacteristics = businessObject.loopCharacteristics
    return loopCharacteristics?.isSequential || false
  }

  const setValue = (value: boolean) => {
    const businessObject = getBusinessObject(element)
    let loopCharacteristics = businessObject.loopCharacteristics
    
    if (!loopCharacteristics) {
      loopCharacteristics = bpmnFactory.create('bpmn:MultiInstanceLoopCharacteristics')
    }
    
    modeling.updateModdleProperties(element, loopCharacteristics, {
      isSequential: value
    })
  }

  return CheckboxEntry({
    element,
    id,
    label: translate('串行执行'),
    getValue,
    setValue,
    description: translate('勾选表示串行（顺序执行），不勾选表示并行（同时执行）')
  })
}

/**
 * 循环基数配置
 */
function LoopCardinalityEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')
  const bpmnFactory = useService('bpmnFactory')

  const getValue = () => {
    const businessObject = getBusinessObject(element)
    const loopCharacteristics = businessObject.loopCharacteristics
    const loopCardinality = loopCharacteristics?.loopCardinality
    return loopCardinality?.body || ''
  }

  const setValue = (value: string) => {
    const businessObject = getBusinessObject(element)
    let loopCharacteristics = businessObject.loopCharacteristics
    
    if (!loopCharacteristics) {
      loopCharacteristics = bpmnFactory.create('bpmn:MultiInstanceLoopCharacteristics')
    }
    
    let loopCardinality = loopCharacteristics.loopCardinality
    
    if (value) {
      if (!loopCardinality) {
        loopCardinality = bpmnFactory.create('bpmn:FormalExpression', {
          body: value
        })
      } else {
        loopCardinality.body = value
      }
      
      modeling.updateModdleProperties(element, loopCharacteristics, {
        loopCardinality
      })
    } else {
      modeling.updateModdleProperties(element, loopCharacteristics, {
        loopCardinality: undefined
      })
    }
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('循环基数 (Loop Cardinality)'),
    getValue,
    setValue,
    debounce,
    description: translate('指定实例数量，可以是数字或表达式，如 3 或 ${userList.size()}')
  })
}

/**
 * 集合配置
 */
function CollectionEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')
  const bpmnFactory = useService('bpmnFactory')

  const getValue = () => {
    const businessObject = getBusinessObject(element)
    const loopCharacteristics = businessObject.loopCharacteristics
    return loopCharacteristics?.get('flowable:collection') || 
           loopCharacteristics?.get('camunda:collection') || ''
  }

  const setValue = (value: string) => {
    const businessObject = getBusinessObject(element)
    let loopCharacteristics = businessObject.loopCharacteristics
    
    if (!loopCharacteristics) {
      loopCharacteristics = bpmnFactory.create('bpmn:MultiInstanceLoopCharacteristics')
    }
    
    modeling.updateModdleProperties(element, loopCharacteristics, {
      'flowable:collection': value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('集合 (Collection)'),
    getValue,
    setValue,
    debounce,
    description: translate('指定要遍历的集合变量，如 userList')
  })
}

/**
 * 元素变量配置
 */
function ElementVariableEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')
  const bpmnFactory = useService('bpmnFactory')

  const getValue = () => {
    const businessObject = getBusinessObject(element)
    const loopCharacteristics = businessObject.loopCharacteristics
    return loopCharacteristics?.get('flowable:elementVariable') || 
           loopCharacteristics?.get('camunda:elementVariable') || ''
  }

  const setValue = (value: string) => {
    const businessObject = getBusinessObject(element)
    let loopCharacteristics = businessObject.loopCharacteristics
    
    if (!loopCharacteristics) {
      loopCharacteristics = bpmnFactory.create('bpmn:MultiInstanceLoopCharacteristics')
    }
    
    modeling.updateModdleProperties(element, loopCharacteristics, {
      'flowable:elementVariable': value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('元素变量 (Element Variable)'),
    getValue,
    setValue,
    debounce,
    description: translate('每次迭代时，当前元素存储的变量名，如 user')
  })
}

/**
 * 完成条件配置
 */
function CompletionConditionEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')
  const bpmnFactory = useService('bpmnFactory')

  const getValue = () => {
    const businessObject = getBusinessObject(element)
    const loopCharacteristics = businessObject.loopCharacteristics
    const completionCondition = loopCharacteristics?.completionCondition
    return completionCondition?.body || ''
  }

  const setValue = (value: string) => {
    const businessObject = getBusinessObject(element)
    let loopCharacteristics = businessObject.loopCharacteristics
    
    if (!loopCharacteristics) {
      loopCharacteristics = bpmnFactory.create('bpmn:MultiInstanceLoopCharacteristics')
    }
    
    let completionCondition = loopCharacteristics.completionCondition
    
    if (value) {
      if (!completionCondition) {
        completionCondition = bpmnFactory.create('bpmn:FormalExpression', {
          body: value
        })
      } else {
        completionCondition.body = value
      }
      
      modeling.updateModdleProperties(element, loopCharacteristics, {
        completionCondition
      })
    } else {
      modeling.updateModdleProperties(element, loopCharacteristics, {
        completionCondition: undefined
      })
    }
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('完成条件 (Completion Condition)'),
    getValue,
    setValue,
    debounce,
    description: translate('提前结束多实例的条件表达式，如 ${nrOfCompletedInstances/nrOfInstances >= 0.6}')
  })
}
