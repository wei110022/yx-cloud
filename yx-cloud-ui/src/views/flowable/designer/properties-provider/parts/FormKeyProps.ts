/**
 * 表单 Key（Form Key）属性
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function formKeyProps(element: any, translate: any) {
  return [
    {
      id: 'formKey',
      element,
      component: FormKeyEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function FormKeyEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.formKey || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      formKey: value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('表单 Key (Form Key)'),
    getValue,
    setValue,
    debounce,
    description: translate('关联的表单标识，如 leaveForm 或表单路径')
  })
}
