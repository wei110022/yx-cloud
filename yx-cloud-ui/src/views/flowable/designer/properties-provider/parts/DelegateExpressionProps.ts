/**
 * 委托表达式（Delegate Expression）属性
 * 用于服务任务
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function delegateExpressionProps(element: any, translate: any) {
  return [
    {
      id: 'delegateExpression',
      element,
      component: DelegateExpressionEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function DelegateExpressionEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.get('flowable:delegateExpression') || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      'flowable:delegateExpression': value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('委托表达式 (Delegate Expression)'),
    getValue,
    setValue,
    debounce,
    description: translate('指定解析为 JavaDelegate 实例的表达式，如 ${myDelegateBean}')
  })
}
