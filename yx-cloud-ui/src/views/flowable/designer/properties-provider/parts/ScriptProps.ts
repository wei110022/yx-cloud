/**
 * 脚本内容（Script）属性
 * 用于脚本任务
 */

import { TextAreaEntry, isTextAreaEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function scriptProps(element: any, translate: any) {
  return [
    {
      id: 'script',
      element,
      component: ScriptEntry,
      isEdited: isTextAreaEntryEdited
    }
  ]
}

function ScriptEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.script || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      script: value || undefined
    })
  }

  return TextAreaEntry({
    element,
    id,
    label: translate('脚本内容 (Script)'),
    getValue,
    setValue,
    debounce,
    description: translate('输入要执行的脚本代码')
  })
}
