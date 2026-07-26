# 监听器配置测试指南

## 测试目标

验证任务 2.5 实现的监听器配置功能：
- 执行监听器（Execution Listener）
- 任务监听器（Task Listener）

## 测试步骤

### 1. 打开设计器

1. 访问流程模型列表页：http://localhost:8080/flowable/model
2. 点击「新建模型」按钮
3. 填写流程信息：
   - 流程名称：监听器测试流程
   - 流程 Key：listener_test
   - 描述：测试执行监听器和任务监听器
4. 选择「自研设计器」
5. 点击「开始设计」

### 2. 测试执行监听器（Execution Listener）

#### 2.1 在用户任务上添加执行监听器

1. 从左侧元素面板拖拽一个「用户任务」到画布
2. 选中该用户任务
3. 在右侧属性面板中，找到「执行监听器」组
4. 点击「+」按钮添加新的执行监听器
5. 配置监听器：
   - 事件类型：start
   - 监听器类型：Java 类
   - Java 类名：com.yx.flowable.listener.TaskStartListener
6. 再添加一个监听器：
   - 事件类型：end
   - 监听器类型：表达式
   - 表达式：${taskEndHandler.handle(execution)}
7. 再添加一个监听器：
   - 事件类型：take
   - 监听器类型：委托表达式
   - 委托表达式：${taskTakeDelegate}

#### 2.2 验证执行监听器列表显示

- 检查监听器列表是否正确显示
- 每个监听器应显示为：`事件类型 - 值`
- 例如：`start - com.yx.flowable.listener.TaskStartListener`

#### 2.3 编辑执行监听器

1. 点击第一个监听器展开详情
2. 修改事件类型为 end
3. 修改监听器类型为表达式
4. 修改表达式为 ${customHandler.handle(execution)}
5. 检查列表标签是否更新

#### 2.4 删除执行监听器

1. 点击第二个监听器的删除按钮
2. 确认监听器从列表中移除

### 3. 测试任务监听器（Task Listener）

#### 3.1 在用户任务上添加任务监听器

1. 选中用户任务
2. 在右侧属性面板中，找到「任务监听器」组
3. 点击「+」按钮添加新的任务监听器
4. 配置监听器：
   - 事件类型：create
   - 监听器类型：Java 类
   - Java 类名：com.yx.flowable.listener.TaskCreateListener
5. 再添加一个监听器：
   - 事件类型：assignment
   - 监听器类型：表达式
   - 表达式：${taskAssignmentHandler.handle(task)}
6. 再添加一个监听器：
   - 事件类型：complete
   - 监听器类型：委托表达式
   - 委托表达式：${taskCompleteDelegate}
7. 再添加一个监听器：
   - 事件类型：delete
   - 监听器类型：Java 类
   - Java 类名：com.yx.flowable.listener.TaskDeleteListener

#### 3.2 验证任务监听器列表显示

- 检查监听器列表是否正确显示
- 每个监听器应显示为：`事件类型 - 值`
- 例如：`create - com.yx.flowable.listener.TaskCreateListener`

#### 3.3 编辑任务监听器

1. 点击第一个监听器展开详情
2. 修改事件类型为 assignment
3. 修改监听器类型为表达式
4. 修改表达式为 ${customTaskHandler.handle(task)}
5. 检查列表标签是否更新

#### 3.4 删除任务监听器

1. 点击第二个监听器的删除按钮
2. 确认监听器从列表中移除

### 4. 测试其他元素的执行监听器

#### 4.1 服务任务

1. 拖拽一个「服务任务」到画布
2. 选中服务任务
3. 在右侧属性面板中，找到「执行监听器」组
4. 添加执行监听器并配置
5. 验证功能正常

#### 4.2 脚本任务

1. 拖拽一个「脚本任务」到画布
2. 选中脚本任务
3. 在右侧属性面板中，找到「执行监听器」组
4. 添加执行监听器并配置
5. 验证功能正常

#### 4.3 网关

1. 拖拽一个「排他网关」到画布
2. 选中网关
3. 在右侧属性面板中，找到「执行监听器」组
4. 添加执行监听器并配置
5. 验证功能正常

#### 4.4 连线（Sequence Flow）

1. 创建两个任务之间的连线
2. 选中连线
3. 在右侧属性面板中，找到「执行监听器」组
4. 添加执行监听器（事件类型应为 take）
5. 验证功能正常

### 5. 保存并验证 XML

1. 点击工具栏的「保存」按钮
2. 点击「导出 XML」按钮
3. 打开导出的 XML 文件
4. 检查 XML 中是否包含正确的监听器配置

#### 预期 XML 结构（执行监听器）

```xml
<userTask id="userTask1" name="用户任务">
  <extensionElements>
    <flowable:executionListener event="start" class="com.yx.flowable.listener.TaskStartListener" />
    <flowable:executionListener event="end" expression="${taskEndHandler.handle(execution)}" />
    <flowable:executionListener event="take" delegateExpression="${taskTakeDelegate}" />
  </extensionElements>
</userTask>
```

#### 预期 XML 结构（任务监听器）

```xml
<userTask id="userTask1" name="用户任务">
  <extensionElements>
    <flowable:taskListener event="create" class="com.yx.flowable.listener.TaskCreateListener" />
    <flowable:taskListener event="assignment" expression="${taskAssignmentHandler.handle(task)}" />
    <flowable:taskListener event="complete" delegateExpression="${taskCompleteDelegate}" />
    <flowable:taskListener event="delete" class="com.yx.flowable.listener.TaskDeleteListener" />
  </extensionElements>
</userTask>
```

### 6. 部署并验证

1. 点击工具栏的「部署」按钮
2. 确认部署成功
3. 访问流程定义列表页，查看已部署的流程
4. 下载部署的流程定义 XML，验证监听器配置是否正确

## 验收标准

### 功能验收

- [x] 用户任务支持添加执行监听器
- [x] 用户任务支持添加任务监听器
- [x] 服务任务支持添加执行监听器
- [x] 脚本任务支持添加执行监听器
- [x] 网关支持添加执行监听器
- [x] 连线支持添加执行监听器
- [x] 监听器列表正确显示
- [x] 监听器可以编辑
- [x] 监听器可以删除
- [x] 保存的 XML 包含正确的监听器配置

### 事件类型验收

#### 执行监听器事件类型
- [x] start - 元素开始执行时触发
- [x] end - 元素执行结束时触发
- [x] take - 连线被执行时触发（仅用于 SequenceFlow）

#### 任务监听器事件类型
- [x] create - 任务创建时触发
- [x] assignment - 任务分配时触发
- [x] complete - 任务完成时触发
- [x] delete - 任务删除时触发

### 监听器类型验收

- [x] Java 类（class）- 指定 Java 类全限定名
- [x] 表达式（expression）- 使用 ${} 表达式
- [x] 委托表达式（delegateExpression）- 使用 ${} 引用 Spring Bean

## 常见问题

### 1. 监听器列表不显示

- 检查是否选中了支持监听器的元素
- 检查浏览器控制台是否有错误信息

### 2. 添加监听器后无法保存

- 检查监听器配置是否完整
- 检查浏览器控制台是否有错误信息

### 3. XML 中没有监听器配置

- 确认已保存流程
- 检查是否正确配置了监听器
- 检查 extensionElements 是否正确生成

## 注意事项

1. 任务监听器仅用于用户任务
2. 执行监听器可用于多种元素（流程、任务、网关、连线等）
3. 监听器的事件类型根据元素类型有所不同
4. 监听器类型（class/expression/delegateExpression）互斥，只能选择一种
5. 监听器配置保存在 extensionElements 中
6. 确保 Java 类名、表达式、委托表达式的格式正确

## 测试结果

- 测试日期：____________________
- 测试人员：____________________
- 测试结果：□ 通过  □ 不通过
- 问题描述：____________________
