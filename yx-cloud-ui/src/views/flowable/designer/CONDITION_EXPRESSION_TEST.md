# 条件表达式和默认流测试指南

## 测试目标

验证任务 2.7 实现的条件表达式（conditionExpression）和默认流（default）功能是否正常工作。

---

## 测试前准备

1. 确保前端项目已启动：`npm run dev`
2. 确保后端服务 yx-flowable-design 已启动
3. 登录系统，进入「流程管理」→「流程模型」页面

---

## 测试场景 1：连线条件表达式

### 测试步骤

1. **创建新流程模型**
   - 点击「新建模型」按钮
   - 选择「自研设计器（bpmn-js）」
   - 填写流程名称：`条件表达式测试`
   - 填写流程 Key：`condition_test`
   - 点击「开始设计」

2. **绘制流程图**
   - 添加开始事件
   - 添加用户任务：`提交申请`
   - 添加排他网关：`审批判断`
   - 添加两个用户任务：`通过处理` 和 `拒绝处理`
   - 添加结束事件
   - 连接元素：
     - 开始事件 → 提交申请
     - 提交申请 → 审批判断
     - 审批判断 → 通过处理（连线1）
     - 审批判断 → 拒绝处理（连线2）
     - 通过处理 → 结束事件
     - 拒绝处理 → 结束事件

3. **配置条件表达式**
   - 点击「审批判断 → 通过处理」连线
   - 在右侧属性面板中，找到「连线属性」组
   - 在「条件表达式 (Condition Expression)」输入框中输入：
     ```
     ${approved == true}
     ```
   - 点击「审批判断 → 拒绝处理」连线
   - 在「条件表达式 (Condition Expression)」输入框中输入：
     ```
     ${approved == false}
     ```

4. **保存并导出 XML**
   - 点击「保存」按钮
   - 点击「导出 XML」按钮
   - 检查导出的 XML 文件

### 预期结果

导出的 XML 应包含条件表达式：

```xml
<sequenceFlow id="Flow_xxx" sourceRef="Gateway_xxx" targetRef="Task_xxx">
  <conditionExpression xsi:type="bpmn:tFormalExpression">${approved == true}</conditionExpression>
</sequenceFlow>
```

---

## 测试场景 2：网关默认流

### 测试步骤

1. **继续使用上面的流程**
   - 在「审批判断」网关后添加第三个用户任务：`其他处理`
   - 连接：审批判断 → 其他处理 → 结束事件

2. **配置默认流**
   - 点击「审批判断」网关
   - 在右侧属性面板中，找到「网关属性」组
   - 在「默认流 (Default Flow)」下拉框中选择「其他处理」连线
   - 保存

3. **验证默认流**
   - 导出 XML
   - 检查网关元素是否包含 `default` 属性

### 预期结果

导出的 XML 应包含默认流配置：

```xml
<exclusiveGateway id="Gateway_xxx" default="Flow_to_other" />
```

---

## 测试场景 3：编辑已有模型

### 测试步骤

1. **重新打开模型**
   - 返回流程模型列表
   - 点击刚才创建的模型的「编辑」按钮

2. **验证回显**
   - 点击「审批判断 → 通过处理」连线
   - 检查右侧属性面板中的「条件表达式」是否正确显示 `${approved == true}`
   - 点击「审批判断」网关
   - 检查「默认流」下拉框是否正确选中「其他处理」连线

3. **修改条件表达式**
   - 修改条件表达式为：`${approved == 1}`
   - 保存
   - 重新打开，验证修改是否生效

### 预期结果

- 条件表达式和默认流配置能正确回显
- 修改后能正确保存和回显

---

## 测试场景 4：部署到 Flowable 引擎

### 测试步骤

1. **部署流程**
   - 在设计器中点击「部署」按钮
   - 或在流程模型列表中点击「部署」按钮

2. **启动流程实例**
   - 进入「流程管理」→「流程定义」页面
   - 找到刚才部署的流程
   - 点击「启动」按钮

3. **验证条件表达式**
   - 完成「提交申请」任务，设置流程变量 `approved = true`
   - 检查流程是否走到「通过处理」任务
   - 再次启动流程，设置 `approved = false`
   - 检查流程是否走到「拒绝处理」任务
   - 再次启动流程，不设置 `approved` 变量或设置其他值
   - 检查流程是否走到「其他处理」任务（默认流）

### 预期结果

- 条件表达式能正确控制流程走向
- 当所有条件都不满足时，流程走默认流

---

## 常见问题排查

### 问题 1：属性面板中没有显示「连线属性」或「网关属性」

**原因**：可能是元素类型判断有误

**排查**：
1. 检查 FlowablePropertiesProvider.ts 中的 `is(element, 'bpmn:SequenceFlow')` 判断
2. 检查浏览器控制台是否有错误信息

### 问题 2：条件表达式保存后丢失

**原因**：可能是 bpmnFactory 创建 FormalExpression 有误

**排查**：
1. 检查 ConditionExpressionProps.ts 中的 `bpmnFactory.create('bpmn:FormalExpression')` 调用
2. 导出 XML 检查是否包含 `<conditionExpression>` 元素

### 问题 3：默认流下拉框为空

**原因**：可能是获取 outgoing 连线有误

**排查**：
1. 检查 DefaultFlowProps.ts 中的 `businessObject.outgoing` 获取
2. 在浏览器控制台打印 `businessObject.outgoing` 查看数据

### 问题 4：部署后流程不走条件表达式

**原因**：可能是表达式语法错误或变量未设置

**排查**：
1. 检查条件表达式语法是否正确（Flowable 使用 JUEL 表达式）
2. 检查流程变量是否正确设置
3. 查看 Flowable 引擎日志

---

## 验收标准

- ✅ 连线元素能显示「连线属性」组
- ✅ 条件表达式输入框能正常输入和保存
- ✅ 网关元素能显示「网关属性」组
- ✅ 默认流下拉框能正确显示所有出口连线
- ✅ 保存后重新打开，条件表达式和默认流配置能正确回显
- ✅ 导出的 XML 包含正确的 `<conditionExpression>` 和 `default` 属性
- ✅ 部署到 Flowable 引擎后，流程能按条件表达式正确执行
- ✅ 当所有条件都不满足时，流程能走默认流

---

## 相关文件

- `yx-cloud/yx-cloud-ui/src/views/flowable/designer/properties-provider/parts/ConditionExpressionProps.ts`
- `yx-cloud/yx-cloud-ui/src/views/flowable/designer/properties-provider/parts/DefaultFlowProps.ts`
- `yx-cloud/yx-cloud-ui/src/views/flowable/designer/properties-provider/FlowablePropertiesProvider.ts`
