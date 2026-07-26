/**
 * Java 类（Java Class）属性
 * 用于服务任务
 */

import { TextFieldEntry, isTextFieldEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'

export default function javaClassProps(element: any, translate: any) {
  return [
    {
      id: 'javaClass',
      element,
      component: JavaClassEntry,
      isEdited: isTextFieldEntryEdited
    }
  ]
}

function JavaClassEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')
  const debounce = useService('debounceInput')

  const getValue = () => {
    return element.businessObject.get('flowable:class') || ''
  }

  const setValue = (value: string) => {
    modeling.updateProperties(element, {
      'flowable:class': value || undefined
    })
  }

  return TextFieldEntry({
    element,
    id,
    label: translate('Java 类 (Class)'),
    getValue,
    setValue,
    debounce,
    description: translate('指定实现 JavaDelegate 接口的完全限定类名，如 com.example.MyDelegate')
  })
}
