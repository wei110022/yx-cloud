/**
 * 默认流（Default Flow）属性
 * 用于网关（Gateway），当所有条件都不满足时走默认流
 */

import { SelectEntry, isSelectEntryEdited } from '@bpmn-io/properties-panel'
import { useService } from 'bpmn-js-properties-panel'
import { getBusinessObject } from 'bpmn-js/lib/util/ModelUtil'

export default function defaultFlowProps(element: any, translate: any) {
  return [
    {
      id: 'defaultFlow',
      element,
      component: DefaultFlowEntry,
      isEdited: isSelectEntryEdited
    }
  ]
}

function DefaultFlowEntry(props: any) {
  const { element, id } = props
  const modeling = useService('modeling')
  const translate = useService('translate')

  const getValue = () => {
    const businessObject = getBusinessObject(element)
    const defaultFlow = businessObject.default
    
    return defaultFlow ? defaultFlow.id : ''
  }

  const setValue = (value: string) => {
    const businessObject = getBusinessObject(element)
    
    if (value) {
      // 查找对应的连线
      const outgoing = businessObject.outgoing || []
      const targetFlow = outgoing.find((flow: any) => flow.id === value)
      
      if (targetFlow) {
        modeling.updateProperties(element, {
          default: targetFlow
        })
      }
    } else {
      // 清除默认流
      modeling.updateProperties(element, {
        default: undefined
      })
    }
  }

  const getOptions = () => {
    const businessObject = getBusinessObject(element)
    const outgoing = businessObject.outgoing || []
    
    const options = [
      { value: '', label: translate('无') }
    ]
    
    outgoing.forEach((flow: any) => {
      options.push({
        value: flow.id,
        label: flow.name || flow.id
      })
    })
    
    return options
  }

  return SelectEntry({
    element,
    id,
    label: translate('默认流 (Default Flow)'),
    getValue,
    setValue,
    getOptions,
    description: translate('当所有条件都不满足时，流程将走默认流')
  })
}
