/**
 * 条件表达式（Condition Expression）属性
 * 用于连线（SequenceFlow），决定流程走向
 */

import { TextAreaEntry, isTextAreaEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'
import { getBusinessObject } from 'bpmn-js/lib/util/ModelUtil'

export default function conditionExpressionProps(element: any, translate: any) {
  return [
    {
      id: 'conditionExpression',
      element,
      component: ConditionExpressionEntry,
      isEdited: isTextAreaEntryEdited
    }
  ]
}

function ConditionExpressionEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')
  const bpmnFactory = useService('bpmnFactory')

  const getValue = () => {
    const businessObject = getBusinessObject(element)
    const conditionExpression = businessObject.conditionExpression
    
    if (conditionExpression) {
      return conditionExpression.body || ''
    }
    
    return ''
  }

  const setValue = (value: string) => {
    const businessObject = getBusinessObject(element)
    
    if (value) {
      // 创建或更新条件表达式
      let conditionExpression = businessObject.conditionExpression
      
      if (!conditionExpression) {
        conditionExpression = bpmnFactory.create('bpmn:FormalExpression', {
          body: value
        })
      } else {
        conditionExpression.body = value
      }
      
      modeling.updateProperties(element, {
        conditionExpression
      })
    } else {
      // 删除条件表达式
      modeling.updateProperties(element, {
        conditionExpression: undefined
      })
    }
  }

  return TextAreaEntry({
    element,
    id,
    label: translate('条件表达式 (Condition Expression)'),
    getValue,
    setValue,
    debounce,
    rows: 3,
    description: translate('定义连线的条件表达式，如 ${approved == true}')
  })
}
