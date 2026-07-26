# 条件表达式和默认流实现说明

## 概述

本文档说明任务 2.7 的实现细节：扩展网关/连线条件表达式。

---

## 实现内容

### 1. 条件表达式（Condition Expression）

**用途**：用于连线（SequenceFlow），决定流程走向

**BPMN 2.0 标准**：
- 条件表达式是 `bpmn:FormalExpression` 类型
- 存储在 `sequenceFlow.conditionExpression.body` 中
- 支持 JUEL 表达式语法（如 `${approved == true}`）

**实现文件**：`ConditionExpressionProps.ts`

**关键代码**：

```typescript
// 获取条件表达式
const getValue = () => {
  const businessObject = getBusinessObject(element)
  const conditionExpression = businessObject.conditionExpression
  
  if (conditionExpression) {
    return conditionExpression.body || ''
  }
  
  return ''
}

// 设置条件表达式
const setValue = (value: string) => {
  const businessObject = getBusinessObject(element)
  
  if (value) {
    // 创建或更新条件表达式
    let conditionExpression = businessObject.conditionExpression
    
    if (!conditionExpression) {
      conditionExpression = bpmnFactory.create('bpmn:FormalExpression', {
        body: value
      })
    } else {
      conditionExpression.body = value
    }
    
    modeling.updateProperties(element, {
      conditionExpression
    })
  } else {
    // 删除条件表达式
    modeling.updateProperties(element, {
      conditionExpression: undefined
    })
  }
}
```

**XML 输出示例**：

```xml
<sequenceFlow id="Flow_1" sourceRef="Gateway_1" targetRef="Task_1">
  <conditionExpression xsi:type="bpmn:tFormalExpression">${approved == true}</conditionExpression>
</sequenceFlow>
```

---

### 2. 默认流（Default Flow）

**用途**：用于网关（Gateway），当所有条件都不满足时走默认流

**BPMN 2.0 标准**：
- 默认流是网关的 `default` 属性
- 值是目标连线的引用（ID）
- 支持的网关类型：ExclusiveGateway、InclusiveGateway、ComplexGateway

**实现文件**：`DefaultFlowProps.ts`

**关键代码**：

```typescript
// 获取默认流
const getValue = () => {
  const businessObject = getBusinessObject(element)
  const defaultFlow = businessObject.default
  
  return defaultFlow ? defaultFlow.id : ''
}

// 设置默认流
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

// 获取下拉选项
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
```

**XML 输出示例**：

```xml
<exclusiveGateway id="Gateway_1" default="Flow_default" />
<sequenceFlow id="Flow_1" sourceRef="Gateway_1" targetRef="Task_1">
  <conditionExpression xsi:type="bpmn:tFormalExpression">${approved == true}</conditionExpression>
</sequenceFlow>
<sequenceFlow id="Flow_default" sourceRef="Gateway_1" targetRef="Task_2" />
```

---

## 集成到属性提供器

在 `FlowablePropertiesProvider.ts` 中注册：

```typescript
// 导入
import conditionExpressionProps from './parts/ConditionExpressionProps'
import defaultFlowProps from './parts/DefaultFlowProps'

// 在 getGroups 方法中添加
this.getGroups = function (element: any) {
  return function (groups: any[]) {
    // ... 其他属性组
    
    // 为连线添加条件表达式
    if (is(element, 'bpmn:SequenceFlow')) {
      groups.push(createSequenceFlowGroup(element, translate))
    }
    
    // 为网关添加默认流
    if (supportsDefaultFlow(element)) {
      groups.push(createGatewayGroup(element, translate))
    }
    
    return groups
  }
}

// 创建连线属性组
function createSequenceFlowGroup(element: any, translate: any) {
  return {
    id: 'sequenceFlow',
    label: translate('连线属性'),
    entries: [
      ...conditionExpressionProps(element, translate)
    ]
  }
}

// 创建网关属性组
function createGatewayGroup(element: any, translate: any) {
  return {
    id: 'gateway',
    label: translate('网关属性'),
    entries: [
      ...defaultFlowProps(element, translate)
    ]
  }
}

// 判断元素是否支持默认流
function supportsDefaultFlow(element: any) {
  return is(element, 'bpmn:ExclusiveGateway') ||
         is(element, 'bpmn:InclusiveGateway') ||
         is(element, 'bpmn:ComplexGateway')
}
```

---

## 技术要点

### 1. bpmn-js 元素类型判断

使用 `is(element, 'bpmn:SequenceFlow')` 判断元素类型：
- `bpmn:SequenceFlow`：连线
- `bpmn:ExclusiveGateway`：排他网关
- `bpmn:InclusiveGateway`：包容网关
- `bpmn:ComplexGateway`：复杂网关

### 2. bpmnFactory 创建元素

使用 `bpmnFactory.create()` 创建 BPMN 元素：
```typescript
const conditionExpression = bpmnFactory.create('bpmn:FormalExpression', {
  body: value
})
```

### 3. modeling.updateProperties 更新属性

使用 `modeling.updateProperties()` 更新元素属性：
```typescript
modeling.updateProperties(element, {
  conditionExpression,
  default: targetFlow
})
```

### 4. getBusinessObject 获取业务对象

使用 `getBusinessObject(element)` 获取元素的业务对象：
```typescript
const businessObject = getBusinessObject(element)
const outgoing = businessObject.outgoing || []
```

---

## 与 Flowable 引擎的兼容性

### 条件表达式

Flowable 支持以下表达式语法：
- JUEL 表达式：`${approved == true}`
- Spring EL 表达式：`#{approved == true}`
- 方法调用：`${myBean.checkApproval(execution)}`

### 默认流

Flowable 引擎在执行网关时：
1. 首先评估所有出口连线的条件表达式
2. 如果有条件满足，走该连线
3. 如果所有条件都不满足，走默认流
4. 如果没有默认流且所有条件都不满足，抛出异常

---

## 测试建议

1. **单元测试**：测试条件表达式和默认流的 CRUD 操作
2. **集成测试**：测试与 bpmn-js 的集成
3. **端到端测试**：测试从设计器到 Flowable 引擎的完整流程

详细测试步骤请参考 `CONDITION_EXPRESSION_TEST.md`。

---

## 参考资料

- [BPMN 2.0 规范 - SequenceFlow](https://www.omg.org/spec/BPMN/2.0/)
- [Flowable 文档 - 条件表达式](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs#sequence-flow)
- [bpmn-js 文档 - Properties Panel](https://github.com/bpmn-io/bpmn-js-properties-panel)
