/**
 * 候选用户（Candidate Users）属性
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function candidateUsersProps(element: any, translate: any) {
  return [
    {
      id: 'candidateUsers',
      element,
      component: CandidateUsersEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function CandidateUsersEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.candidateUsers || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      candidateUsers: value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('候选用户 (Candidate Users)'),
    getValue,
    setValue,
    debounce,
    description: translate('多个用户用逗号分隔，如 user1,user2 或表达式 ${userList}')
  })
}
