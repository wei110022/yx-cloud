/**
 * 表达式（Expression）属性
 * 用于服务任务
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function expressionProps(element: any, translate: any) {
  return [
    {
      id: 'expression',
      element,
      component: ExpressionEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function ExpressionEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.get('flowable:expression') || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      'flowable:expression': value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('表达式 (Expression)'),
    getValue,
    setValue,
    debounce,
    description: translate('指定要执行的表达式，如 ${myBean.doSomething()}')
  })
}
