/**
 * 元素创建工具函数
 */

/**
 * 创建 BPMN 元素
 */
export function createElement(
  elementType: string,
  properties: any,
  parent: any,
  bpmnFactory: any
) {
  const element = bpmnFactory.create(elementType, properties)
  
  if (parent) {
    element.$parent = parent
  }
  
  return element
}
