/**
 * bpmn-js 相关第三方库的类型声明
 * 这些库没有自带 TypeScript 类型定义
 */

declare module 'bpmn-js/lib/Modeler' {
  const BpmnModeler: any
  export default BpmnModeler
}

declare module 'bpmn-js/lib/util/ModelUtil' {
  export function is(element: any, type: string): boolean
  export function getBusinessObject(element: any): any
}

declare module '@bpmn-io/properties-panel' {
  export const TextFieldEntry: any
  export const TextAreaEntry: any
  export const SelectEntry: any
  export const CheckboxEntry: any
  export const isTextFieldEntryEdited: any
  export const isTextAreaEntryEdited: any
  export const isSelectEntryEdited: any
  export const isCheckboxEntryEdited: any
}

declare module 'bpmn-js-properties-panel' {
  export const BpmnPropertiesPanelModule: any
  export const BpmnPropertiesProviderModule: any
  export function useService(name: string): any
}

declare module 'camunda-bpmn-moddle/resources/camunda.json' {
  const descriptor: any
  export default descriptor
}

declare module 'bpmn-js-token-simulation' {
  const tokenSimulation: any
  export default tokenSimulation
}

declare module 'x2js' {
  export default class X2JS {
    constructor(config?: any)
    xml2js<T = any>(xml: string): T
    js2xml(json: any): string
  }
}
