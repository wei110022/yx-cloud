/**
 * 审批人（Assignee）属性
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function assigneeProps(element: any, translate: any) {
  return [
    {
      id: 'assignee',
      element,
      component: AssigneeEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function AssigneeEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.assignee || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      assignee: value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('审批人 (Assignee)'),
    getValue,
    setValue,
    debounce,
    description: translate('指定任务的审批人，可以是用户 ID 或表达式，如 ${userId}')
  })
}
