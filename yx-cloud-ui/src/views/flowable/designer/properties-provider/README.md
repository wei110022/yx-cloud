# Flowable 属性提供器

## 概述

这个模块为 bpmn-js 设计器扩展了 Flowable 特有的属性面板，支持用户任务的以下属性：

## 支持的属性

### 用户任务属性

1. **审批人 (Assignee)** - `flowable:assignee`
   - 指定任务的审批人
   - 支持用户 ID 或表达式，如 `${userId}`

2. **候选用户 (Candidate Users)** - `flowable:candidateUsers`
   - 指定任务的候选用户列表
   - 多个用户用逗号分隔，如 `user1,user2`
   - 支持表达式，如 `${userList}`

3. **候选用户组 (Candidate Groups)** - `flowable:candidateGroups`
   - 指定任务的候选用户组列表
   - 多个用户组用逗号分隔，如 `group1,group2`
   - 支持表达式，如 `${groupList}`

4. **到期时间 (Due Date)** - `flowable:dueDate`
   - 指定任务的到期时间
   - 支持 ISO 8601 格式，如 `2024-12-31T23:59:59`
   - 支持表达式，如 `${dueDate}`

5. **优先级 (Priority)** - `flowable:priority`
   - 指定任务的优先级
   - 数字越大优先级越高，如 `50`
   - 支持表达式，如 `${priority}`

6. **表单 Key (Form Key)** - `flowable:formKey`
   - 指定关联的表单标识
   - 如 `leaveForm` 或表单路径

### 服务任务属性

1. **Java 类 (Java Class)** - `flowable:class`
   - 指定服务任务的 Java 类全限定名
   - 如 `com.yx.flowable.service.MyService`

2. **表达式 (Expression)** - `flowable:expression`
   - 指定服务任务的表达式
   - 如 `${myService.execute(execution)}`

3. **委托表达式 (Delegate Expression)** - `flowable:delegateExpression`
   - 指定服务任务的委托表达式
   - 如 `${myServiceDelegate}`

### 脚本任务属性

1. **脚本格式 (Script Format)** - `scriptFormat`
   - 指定脚本语言
   - 如 `groovy`、`javascript`、`juel`

2. **脚本内容 (Script)** - `script`
   - 指定脚本代码
   - 支持多行脚本

### 监听器属性

#### 执行监听器 (Execution Listener) - `flowable:executionListener`

- 支持元素：流程、任务、网关、连线、事件、子流程、调用活动
- 事件类型：
  - `start` - 元素开始执行时触发
  - `end` - 元素执行结束时触发
  - `take` - 连线被执行时触发
- 监听器类型：
  - `class` - Java 类全限定名
  - `expression` - 表达式
  - `delegateExpression` - 委托表达式

#### 任务监听器 (Task Listener) - `flowable:taskListener`

- 支持元素：仅用户任务
- 事件类型：
  - `create` - 任务创建时触发
  - `assignment` - 任务分配时触发
  - `complete` - 任务完成时触发
  - `delete` - 任务删除时触发
- 监听器类型：
  - `class` - Java 类全限定名
  - `expression` - 表达式
  - `delegateExpression` - 委托表达式


## 使用方法

属性提供器已集成到 `bpmn-editor.vue` 中，当选中用户任务时，会在右侧属性面板中显示 "Flowable 属性" 组。

## 文件结构

```
properties-provider/
├── FlowablePropertiesProvider.ts  # 主提供器
├── index.ts                       # 模块导出
├── parts/                         # 各个属性实现
│   ├── AssigneeProps.ts           # 审批人
│   ├── CandidateUsersProps.ts     # 候选用户
│   ├── CandidateGroupsProps.ts    # 候选用户组
│   ├── DueDateProps.ts            # 到期时间
│   ├── PriorityProps.ts           # 优先级
│   ├── FormKeyProps.ts            # 表单 Key
│   ├── JavaClassProps.ts          # Java 类
│   ├── ExpressionProps.ts         # 表达式
│   ├── DelegateExpressionProps.ts # 委托表达式
│   ├── ScriptFormatProps.ts       # 脚本格式
│   ├── ScriptProps.ts             # 脚本内容
│   ├── ExecutionListenersProps.ts # 执行监听器
│   └── TaskListenersProps.ts      # 任务监听器
├── utils/                         # 工具函数
│   ├── ElementUtil.ts             # 元素创建工具
│   └── ExtensionElementsUtil.ts   # 扩展元素工具
└── README.md                      # 本文档
```

## 扩展说明

如需添加更多属性，可以：

1. 在 `parts/` 目录下创建新的属性文件
2. 在 `FlowablePropertiesProvider.ts` 中导入并添加到 `createFlowableGroup` 函数中
3. 确保属性名称与 Flowable BPMN 规范一致

## 技术栈

- bpmn-js-properties-panel
- @bpmn-io/properties-panel
- camunda-bpmn-moddle (提供 Flowable 命名空间支持)
