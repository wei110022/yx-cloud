# 脚本任务属性测试指南

## 测试目标
验证脚本任务的 Flowable 属性面板功能是否正常工作。

## 测试步骤

### 1. 启动应用
```bash
cd yx-cloud/yx-cloud-ui
npm run dev
```

### 2. 打开流程设计器
1. 登录系统
2. 导航到「流程管理」→「流程模型」
3. 点击「新建模型」
4. 选择「自研设计器 (bpmn-js)」
5. 填写流程信息并点击「开始设计」

### 3. 添加脚本任务
1. 从左侧元素面板拖拽「脚本任务」到画布
2. 点击选中脚本任务元素

### 4. 验证属性面板
在右侧属性面板中，应该能看到「Flowable 属性」组，包含以下字段：

#### 脚本格式 (Script Format)
- 字段类型：文本输入框
- 描述：指定脚本语言类型，如 javascript、groovy、juel 等
- 测试输入：`javascript`
- 验证：输入后应该保存到元素的 `scriptFormat` 属性

#### 脚本内容 (Script)
- 字段类型：多行文本框
- 描述：输入要执行的脚本代码
- 测试输入：
  ```javascript
  var sum = 1 + 1;
  execution.setVariable('result', sum);
  ```
- 验证：输入后应该保存到元素的 `script` 属性

### 5. 验证 XML 输出
1. 点击工具栏的「导出 XML」按钮
2. 检查导出的 XML 中脚本任务节点应包含：
   ```xml
   <bpmn:scriptTask id="ScriptTask_1" name="计算脚本" scriptFormat="javascript">
     <bpmn:script>var sum = 1 + 1;
   execution.setVariable('result', sum);</bpmn:script>
   </bpmn:scriptTask>
   ```

### 6. 保存和重新加载
1. 点击「保存」按钮保存流程模型
2. 关闭设计器页面
3. 重新打开该模型进行编辑
4. 验证脚本任务的属性是否正确回显

## 预期结果
- ✅ 脚本任务元素可以正常添加到画布
- ✅ 属性面板显示「Flowable 属性」组
- ✅ 脚本格式字段可以输入和保存
- ✅ 脚本内容字段可以输入和保存（支持多行）
- ✅ 导出的 XML 包含正确的 scriptFormat 和 script 属性
- ✅ 保存后重新加载，属性值正确回显

## 常见问题

### 属性面板不显示
- 确认已选中脚本任务元素
- 检查浏览器控制台是否有错误
- 确认 FlowablePropertiesProvider 已正确注册

### 属性值无法保存
- 检查 modeling 服务是否正常工作
- 确认 getValue 和 setValue 函数逻辑正确
- 查看浏览器控制台错误信息

### XML 格式不正确
- 确认使用的是 BPMN 2.0 标准属性名称
- scriptFormat 和 script 是 BPMN 标准属性，不需要 flowable: 前缀
- 检查 moddle 扩展配置是否正确

## 参考
- BPMN 2.0 规范：https://www.omg.org/spec/BPMN/2.0/
- bpmn-js 文档：https://bpmn.io/toolkit/bpmn-js/
- Flowable 文档：https://www.flowable.com/open-source/docs/
