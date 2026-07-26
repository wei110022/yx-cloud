/**
 * 扩展元素工具函数
 */

/**
 * 获取扩展元素列表
 */
export function getExtensionElementsList(businessObject: any, type: string) {
  const extensionElements = businessObject.extensionElements
  
  if (!extensionElements) {
    return []
  }
  
  const values = extensionElements.get('values')
  
  if (!values || values.length === 0) {
    return []
  }
  
  return values.filter((e: any) => e.$type === type)
}

/**
 * 添加扩展元素
 */
export function addExtensionElement(
  businessObject: any,
  element: any,
  bpmnFactory: any
) {
  let extensionElements = businessObject.extensionElements
  
  if (!extensionElements) {
    extensionElements = bpmnFactory.create('bpmn:ExtensionElements', {
      values: []
    })
    extensionElements.$parent = businessObject
  }
  
  const values = extensionElements.get('values')
  values.push(element)
  
  return extensionElements
}

/**
 * 移除扩展元素
 */
export function removeExtensionElement(
  businessObject: any,
  element: any,
  bpmnFactory: any
) {
  const extensionElements = businessObject.extensionElements
  
  if (!extensionElements) {
    return null
  }
  
  const values = extensionElements.get('values').filter((e: any) => e !== element)
  
  if (values.length === 0) {
    return null
  }
  
  const newExtensionElements = bpmnFactory.create('bpmn:ExtensionElements', {
    values
  })
  newExtensionElements.$parent = businessObject
  
  return newExtensionElements
}
