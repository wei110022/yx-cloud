# 服务任务属性面板测试指南

## 测试目标

验证任务 2.3 的实现：为服务任务添加 Flowable 属性面板支持。

## 测试步骤

### 1. 启动应用

```bash
# 启动前端开发服务器
cd yx-cloud/yx-cloud-ui
npm run dev
```

### 2. 创建新流程模型

1. 登录系统
2. 导航到「流程管理」→「流程模型」
3. 点击「新建模型」按钮
4. 在弹出的对话框中：
   - 流程名称：输入「服务任务测试流程」
   - 流程 Key：输入「service_task_test」
   - 描述：输入「测试服务任务属性面板」
   - 选择「自研设计器 (bpmn-js)」
5. 点击「开始设计」

### 3. 添加服务任务

1. 在左侧元素面板中找到「服务任务」（Service Task）
2. 拖拽到画布上
3. 点击选中该服务任务

### 4. 验证属性面板

在右侧属性面板中，应该能看到以下内容：

#### 通用属性组
- Id
- Name
- Documentation

#### Flowable 属性组
应该包含以下三个字段：

1. **Java 类 (Class)**
   - 标签：Java 类 (Class)
   - 描述：指定实现 JavaDelegate 接口的完全限定类名，如 com.example.MyDelegate
   - 输入框：可以输入 Java 类的完全限定名

2. **表达式 (Expression)**
   - 标签：表达式 (Expression)
   - 描述：指定要执行的表达式，如 ${myBean.doSomething()}
   - 输入框：可以输入 Spring EL 表达式

3. **委托表达式 (Delegate Expression)**
   - 标签：委托表达式 (Delegate Expression)
   - 描述：指定解析为 JavaDelegate 实例的表达式，如 ${myDelegateBean}
   - 输入框：可以输入委托表达式

### 5. 测试属性设置

#### 测试 Java 类属性
1. 在「Java 类 (Class)」输入框中输入：`com.yx.flowable.delegate.TestDelegate`
2. 点击画布其他位置
3. 再次选中服务任务，确认值已保存

#### 测试表达式属性
1. 在「表达式 (Expression)」输入框中输入：`${testService.execute()}`
2. 点击画布其他位置
3. 再次选中服务任务，确认值已保存

#### 测试委托表达式属性
1. 在「委托表达式 (Delegate Expression)」输入框中输入：`${testDelegateBean}`
2. 点击画布其他位置
3. 再次选中服务任务，确认值已保存

### 6. 验证 XML 输出

1. 点击工具栏的「导出」按钮
2. 打开导出的 XML 文件
3. 找到服务任务的定义，应该包含类似以下内容：

```xml
<serviceTask id="serviceTask1" name="测试服务任务" 
  flowable:class="com.yx.flowable.delegate.TestDelegate"
  flowable:expression="${testService.execute()}"
  flowable:delegateExpression="${testDelegateBean}">
</serviceTask>
```

### 7. 保存和重新加载测试

1. 点击工具栏的「保存」按钮
2. 刷新页面或关闭后重新打开该模型
3. 选中服务任务
4. 确认所有属性值都正确显示

## 预期结果

✅ 服务任务的属性面板应该显示「Flowable 属性」组
✅ 「Flowable 属性」组包含三个字段：Java 类、表达式、委托表达式
✅ 所有字段都可以正常输入和保存
✅ 导出的 XML 包含正确的 flowable 命名空间属性
✅ 保存后重新加载，属性值保持不变

## 注意事项

1. **互斥性**：在实际使用中，这三个属性通常只使用其中一个：
   - 使用 Java 类时，不应设置表达式或委托表达式
   - 使用表达式时，不应设置 Java 类或委托表达式
   - 使用委托表达式时，不应设置 Java 类或表达式

2. **命名空间**：确保 XML 根元素包含 `xmlns:flowable="http://flowable.org/bpmn"` 命名空间声明

3. **与用户任务的区别**：
   - 用户任务显示：审批人、候选用户、候选用户组等属性
   - 服务任务显示：Java 类、表达式、委托表达式等属性

## 实现文件

- `FlowablePropertiesProvider.ts` - 主属性提供器，添加了服务任务支持
- `parts/JavaClassProps.ts` - Java 类属性
- `parts/ExpressionProps.ts` - 表达式属性
- `parts/DelegateExpressionProps.ts` - 委托表达式属性
