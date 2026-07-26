/**
 * 候选用户组（Candidate Groups）属性
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function candidateGroupsProps(element: any, translate: any) {
  return [
    {
      id: 'candidateGroups',
      element,
      component: CandidateGroupsEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function CandidateGroupsEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.candidateGroups || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      candidateGroups: value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('候选用户组 (Candidate Groups)'),
    getValue,
    setValue,
    debounce,
    description: translate('多个用户组用逗号分隔，如 group1,group2 或表达式 ${groupList}')
  })
}
