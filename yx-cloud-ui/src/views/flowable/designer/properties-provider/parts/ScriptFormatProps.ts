/**
 * 脚本格式（Script Format）属性
 * 用于脚本任务
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function scriptFormatProps(element: any, translate: any) {
  return [
    {
      id: 'scriptFormat',
      element,
      component: ScriptFormatEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function ScriptFormatEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.scriptFormat || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      scriptFormat: value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('脚本格式 (Script Format)'),
    getValue,
    setValue,
    debounce,
    description: translate('指定脚本语言类型，如 javascript、groovy、juel 等')
  })
}
