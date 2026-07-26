# Flowable 扩展属性集成验证

## 任务 2.1 完成内容

已成功集成 Flowable 扩展属性定义：

1. ✅ 引入 `camunda-bpmn-moddle` 扩展描述符
2. ✅ 在 BpmnModeler 中注册 Flowable 命名空间

## 技术实现

### 导入 moddle 扩展
```typescript
import camundaModdleDescriptor from 'camunda-bpmn-moddle/resources/camunda.json'
```

### 注册命名空间
```typescript
modeler = new BpmnModeler({
  container: canvasRef.value,
  keyboard: { bindTo: document },
  moddleExtensions: {
    flowable: camundaModdleDescriptor
  }
})
```

## 验证方法

### 方法 1：检查生成的 XML

1. 启动前端项目：`npm run dev`
2. 访问流程模型页面，点击「新建模型」
3. 选择「自研设计器」
4. 在画布上添加一个用户任务
5. 点击「导出 XML」按钮
6. 检查导出的 XML 是否包含 Flowable 命名空间声明：
   ```xml
   xmlns:flowable="http://flowable.org/bpmn"
   ```

### 方法 2：浏览器控制台验证

在浏览器控制台中执行：
```javascript
// 获取 modeler 实例（需要在 bpmn-editor.vue 中暴露）
const modeler = window.__bpmnModeler

// 检查 moddle 扩展
const moddle = modeler.get('moddle')
console.log('Flowable 扩展已注册:', moddle.getPackage('flowable'))
```

### 方法 3：属性面板验证（迭代 2 完成后）

当属性面板集成完成后，可以：
1. 选中一个用户任务
2. 在属性面板中设置 Flowable 特有属性（如 assignee、candidateUsers 等）
3. 导出 XML，验证属性是否正确保存为 `flowable:` 前缀

## 预期结果

- ✅ XML 中包含 `xmlns:flowable="http://flowable.org/bpmn"` 命名空间声明
- ✅ moddle 可以识别和解析 Flowable 扩展属性
- ✅ 为后续任务（2.2-2.7）的属性面板扩展奠定基础

## 注意事项

- Flowable 和 Camunda 使用相同的扩展属性格式，因此可以使用 `camunda-bpmn-moddle`
- 命名空间映射为 `flowable`，确保生成的 XML 与 Flowable 引擎兼容
- 当前仅完成扩展注册，具体属性的编辑功能将在迭代 2 的后续任务中实现
