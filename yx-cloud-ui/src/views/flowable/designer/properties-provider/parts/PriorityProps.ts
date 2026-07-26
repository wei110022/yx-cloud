/**
 * 优先级（Priority）属性
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function priorityProps(element: any, translate: any) {
  return [
    {
      id: 'priority',
      element,
      component: PriorityEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function PriorityEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.priority || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      priority: value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('优先级 (Priority)'),
    getValue,
    setValue,
    debounce,
    description: translate('任务优先级，数字越大优先级越高，如 50 或表达式 ${priority}')
  })
}
