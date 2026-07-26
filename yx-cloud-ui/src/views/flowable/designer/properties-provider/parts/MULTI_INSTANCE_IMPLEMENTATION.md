# 多实例（会签）配置实现说明

## 实现概述

任务 2.6 已完成，实现了 BPMN 2.0 多实例（Multi-Instance）配置功能，支持会签场景。

## 实现的功能

### 1. 串行/并行模式（isSequential）
- **类型**：布尔值（Checkbox）
- **BPMN 属性**：`isSequential`
- **说明**：
  - 勾选：串行执行（顺序审批）
  - 不勾选：并行执行（同时审批）

### 2. 循环基数（loopCardinality）
- **类型**：文本输入（TextFieldEntry）
- **BPMN 属性**：`loopCardinality`（FormalExpression）
- **说明**：指定实例数量
- **示例**：
  - 固定数字：`3`
  - 表达式：`${userList.size()}`

### 3. 集合（collection）
- **类型**：文本输入（TextFieldEntry）
- **Flowable 扩展属性**：`flowable:collection`
- **说明**：指定要遍历的集合变量
- **示例**：`userList`、`approvers`

### 4. 元素变量（elementVariable）
- **类型**：文本输入（TextFieldEntry）
- **Flowable 扩展属性**：`flowable:elementVariable`
- **说明**：每次迭代时，当前元素存储的变量名
- **示例**：`user`、`approver`

### 5. 完成条件（completionCondition）
- **类型**：文本输入（TextFieldEntry）
- **BPMN 属性**：`completionCondition`（FormalExpression）
- **说明**：提前结束多实例的条件表达式
- **示例**：
  - `${nrOfCompletedInstances/nrOfInstances >= 0.6}`（完成 60%）
  - `${nrOfCompletedInstances >= 2}`（至少 2 人完成）

## 技术实现

### 文件结构

```
properties-provider/
├── FlowablePropertiesProvider.ts    # 主提供器（已更新）
└── parts/
    └── MultiInstanceProps.ts        # 多实例属性配置（新增）
```

### 核心代码

#### 1. MultiInstanceProps.ts

实现了 5 个属性配置函数：
- `IsSequentialEntry`：串行/并行配置
- `LoopCardinalityEntry`：循环基数配置
- `CollectionEntry`：集合配置
- `ElementVariableEntry`：元素变量配置
- `CompletionConditionEntry`：完成条件配置

每个函数都使用 bpmn-js 的标准模式：
- `getValue()`：从 businessObject 读取属性值
- `setValue()`：通过 modeling 服务更新属性值
- 使用 `bpmnFactory` 创建 BPMN 元素

#### 2. FlowablePropertiesProvider.ts

新增内容：
- 导入 `multiInstanceProps`
- 添加 `createMultiInstanceGroup()` 函数
- 添加 `supportsMultiInstance()` 判断函数
- 在 `getGroups()` 中注册多实例属性组

支持多实例的元素类型：
- Task（通用任务）
- UserTask（用户任务）
- ServiceTask（服务任务）
- ScriptTask（脚本任务）
- BusinessRuleTask（业务规则任务）
- ManualTask（手动任务）
- SendTask（发送任务）
- ReceiveTask（接收任务）
- CallActivity（调用活动）
- SubProcess（子流程）

### BPMN XML 结构

生成的 XML 结构示例：

```xml
<userTask id="userTask1" name="会签任务" flowable:assignee="${user}">
  <multiInstanceLoopCharacteristics 
    isSequential="false"
    flowable:collection="userList"
    flowable:elementVariable="user">
    <loopCardinality>${userList.size()}</loopCardinality>
    <completionCondition>${nrOfCompletedInstances >= 2}</completionCondition>
  </multiInstanceLoopCharacteristics>
</userTask>
```

## 使用方式

### 前提条件

任务必须先设置为多实例类型：
1. 点击任务元素
2. 点击扳手图标（Change Type）
3. 选择「并行多实例」或「串行多实例」

### 配置步骤

1. 选中多实例任务
2. 在右侧属性面板找到「多实例配置（会签）」分组
3. 配置所需属性：
   - 勾选/不勾选「串行执行」
   - 填写循环基数（必填或与集合二选一）
   - 填写集合（可选）
   - 填写元素变量（配合集合使用）
   - 填写完成条件（可选）

### 典型场景

#### 场景 1：固定人数并行会签
```
串行执行：不勾选
循环基数：3
集合：（留空）
元素变量：（留空）
完成条件：（留空）
```

#### 场景 2：动态人数串行审批
```
串行执行：勾选
循环基数：${userList.size()}
集合：userList
元素变量：user
完成条件：（留空）
审批人：${user}
```

#### 场景 3：多数通过即可
```
串行执行：不勾选
循环基数：5
集合：（留空）
元素变量：（留空）
完成条件：${nrOfCompletedInstances >= 3}
```

## 与 BPMN 2.0 规范的兼容性

实现完全符合 BPMN 2.0 规范：
- `isSequential`：标准属性
- `loopCardinality`：标准元素（FormalExpression）
- `completionCondition`：标准元素（FormalExpression）
- `flowable:collection`：Flowable 扩展属性
- `flowable:elementVariable`：Flowable 扩展属性

Flowable 扩展属性通过 `camunda-bpmn-moddle` 支持（Flowable 与 Camunda 使用相同的扩展格式）。

## 测试建议

1. **基础功能测试**：
   - 创建多实例任务
   - 配置各项属性
   - 保存并导出 XML
   - 验证 XML 结构

2. **集成测试**：
   - 部署到 Flowable 引擎
   - 启动流程实例
   - 验证多实例任务创建
   - 验证串行/并行模式
   - 验证完成条件

3. **边界测试**：
   - 空值处理
   - 表达式语法错误
   - 无效的集合变量
   - 完成条件逻辑错误

## 已知限制

1. **TypeScript 类型声明**：
   - bpmn-js 相关库缺少 TypeScript 类型声明
   - 不影响运行时功能
   - 与其他已完成任务的情况一致

2. **属性显示条件**：
   - 只有已设置为多实例类型的任务才显示配置面板
   - 需要先通过 bpmn-js 的 Change Type 功能设置

3. **验证**：
   - 当前不包含客户端验证
   - 表达式语法错误会在引擎执行时报错

## 相关文档

- 测试指南：`MULTI_INSTANCE_TEST.md`
- BPMN 2.0 规范：https://www.omg.org/spec/BPMN/2.0/
- Flowable 文档：https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs#multi-instance

## 总结

任务 2.6 已成功实现，提供了完整的多实例（会签）配置功能，支持：
- ✅ 串行/并行模式切换
- ✅ 循环基数配置（固定数字或表达式）
- ✅ 集合遍历配置
- ✅ 元素变量配置
- ✅ 完成条件配置
- ✅ 符合 BPMN 2.0 规范
- ✅ 支持 Flowable 扩展属性
- ✅ 与已有代码风格一致

实现代码简洁、可维护，遵循了项目现有的代码模式和架构设计。
