# 多实例（会签）配置测试指南

## 功能说明

多实例配置用于实现会签功能，即一个任务需要多人审批。支持两种模式：
- **并行模式**：所有审批人同时收到任务，可以同时审批
- **串行模式**：审批人按顺序依次审批，前一个完成后下一个才能开始

## 测试步骤

### 1. 启动设计器

1. 启动后端服务 `yx-flowable-design`
2. 启动前端服务 `yx-cloud-ui`
3. 访问流程模型列表页面
4. 点击「新建模型」，选择「自研设计器」

### 2. 创建多实例任务

1. 在画布上拖拽一个「用户任务」
2. 点击任务，在右侧属性面板中找到「多实例配置（会签）」分组
3. 如果没有看到该分组，需要先为任务添加多实例标记：
   - 点击任务
   - 点击扳手图标
   - 选择「并行多实例」或「串行多实例」

### 3. 配置多实例属性

#### 3.1 串行/并行模式

- **勾选「串行执行」**：审批人按顺序依次审批
- **不勾选「串行执行」**：审批人同时审批

#### 3.2 循环基数（Loop Cardinality）

指定实例数量，可以是：
- 固定数字：`3`（表示创建 3 个实例）
- 表达式：`${userList.size()}`（根据集合大小动态确定）

#### 3.3 集合（Collection）

指定要遍历的集合变量，例如：
- `userList`：审批人列表
- `${execution.getVariable('approvers')}`：从流程变量中获取

#### 3.4 元素变量（Element Variable）

每次迭代时，当前元素存储的变量名，例如：
- `user`：当前审批人
- `approver`：当前审批者

配合集合使用，可以在任务中通过 `${user}` 访问当前审批人。

#### 3.5 完成条件（Completion Condition）

提前结束多实例的条件表达式，例如：
- `${nrOfCompletedInstances/nrOfInstances >= 0.6}`：完成 60% 即可结束
- `${nrOfCompletedInstances >= 2}`：至少 2 人完成即可结束

**内置变量：**
- `nrOfInstances`：总实例数
- `nrOfActiveInstances`：活动实例数
- `nrOfCompletedInstances`：已完成实例数

### 4. 配置示例

#### 示例 1：3 人并行会签，全部通过才能继续

```
串行执行：不勾选
循环基数：3
集合：（留空）
元素变量：（留空）
完成条件：（留空，默认全部完成）
```

#### 示例 2：根据用户列表串行审批

```
串行执行：勾选
循环基数：${userList.size()}
集合：userList
元素变量：user
完成条件：（留空）
```

在任务的「审批人」属性中配置：`${user}`

#### 示例 3：5 人并行会签，3 人通过即可

```
串行执行：不勾选
循环基数：5
集合：（留空）
元素变量：（留空）
完成条件：${nrOfCompletedInstances >= 3}
```

### 5. 保存并导出 XML

1. 点击「保存」按钮
2. 点击「导出」按钮，下载 XML 文件
3. 检查 XML 中是否包含 `<multiInstanceLoopCharacteristics>` 元素

### 6. 验证 XML 结构

导出的 XML 应包含类似以下结构：

```xml
<userTask id="userTask1" name="会签任务">
  <multiInstanceLoopCharacteristics isSequential="false">
    <loopCardinality>3</loopCardinality>
    <completionCondition>${nrOfCompletedInstances >= 2}</completionCondition>
  </multiInstanceLoopCharacteristics>
</userTask>
```

或使用 Flowable 扩展属性：

```xml
<userTask id="userTask2" name="动态会签" flowable:assignee="${user}">
  <multiInstanceLoopCharacteristics 
    isSequential="true"
    flowable:collection="userList"
    flowable:elementVariable="user">
    <loopCardinality>${userList.size()}</loopCardinality>
  </multiInstanceLoopCharacteristics>
</userTask>
```

### 7. 部署测试

1. 点击「部署」按钮，将流程部署到 Flowable 引擎
2. 在流程管理页面启动流程实例
3. 验证多实例任务是否按预期创建
4. 验证串行/并行模式是否正确
5. 验证完成条件是否生效

## 常见问题

### Q1: 看不到「多实例配置」分组？

**A:** 需要先为任务添加多实例标记：
1. 点击任务
2. 点击扳手图标（Change Type）
3. 选择「并行多实例」或「串行多实例」

### Q2: 配置后保存失败？

**A:** 检查表达式语法是否正确，确保：
- 循环基数是数字或有效表达式
- 完成条件是布尔表达式
- 集合变量名不包含特殊字符

### Q3: 部署后多实例不生效？

**A:** 检查：
1. XML 中是否包含 `<multiInstanceLoopCharacteristics>` 元素
2. 集合变量是否在流程启动时传入
3. 审批人配置是否正确（使用元素变量时）

### Q4: 串行和并行的区别？

**A:**
- **并行**：所有实例同时创建，审批人可以同时审批，适合投票场景
- **串行**：实例按顺序创建，前一个完成后才创建下一个，适合逐级审批场景

## 技术实现说明

### BPMN 2.0 标准属性

- `isSequential`：布尔值，标记串行/并行
- `loopCardinality`：FormalExpression 元素，指定循环次数
- `completionCondition`：FormalExpression 元素，提前完成条件

### Flowable 扩展属性

- `flowable:collection`：集合变量名
- `flowable:elementVariable`：元素变量名

这些属性通过 `camunda-bpmn-moddle` 支持（Flowable 与 Camunda 使用相同的扩展格式）。

## 相关文件

- 属性配置：`properties-provider/parts/MultiInstanceProps.ts`
- 属性提供器：`properties-provider/FlowablePropertiesProvider.ts`
- 设计器页面：`bpmn-editor.vue`
