/**
 * 到期时间（Due Date）属性
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function dueDateProps(element: any, translate: any) {
  return [
    {
      id: 'dueDate',
      element,
      component: DueDateEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function DueDateEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.dueDate || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      dueDate: value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('到期时间 (Due Date)'),
    getValue,
    setValue,
    debounce,
    description: translate('ISO 8601 格式或表达式，如 2024-12-31T23:59:59 或 ${dueDate}')
  })
}
