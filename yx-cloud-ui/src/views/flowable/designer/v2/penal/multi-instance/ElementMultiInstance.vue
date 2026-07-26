<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="90px" @submit.prevent>
      <el-form-item label="回路特性">
        <el-select v-model="loopCharacteristics" @change="changeLoopCharacteristicsType">
          <!--bpmn:MultiInstanceLoopCharacteristics-->
          <el-option label="并行多重事件" value="ParallelMultiInstance" />
          <el-option label="时序多重事件" value="SequentialMultiInstance" />
          <!--bpmn:StandardLoopCharacteristics-->
          <el-option label="循环事件" value="StandardLoop" />
          <el-option label="无" value="Null" />
        </el-select>
      </el-form-item>
      <template v-if="loopCharacteristics === 'ParallelMultiInstance' || loopCharacteristics === 'SequentialMultiInstance'">
        <el-form-item label="循环基数" key="loopCardinality">
          <el-input v-model="loopInstanceForm.loopCardinality" clearable @change="updateLoopCardinality" />
        </el-form-item>
        <el-form-item label="集合" key="collection">
          <el-input v-model="loopInstanceForm.collection" clearable @change="updateLoopBase" />
        </el-form-item>
        <el-form-item label="元素变量" key="elementVariable">
          <el-input v-model="loopInstanceForm.elementVariable" clearable @change="updateLoopBase" />
        </el-form-item>
        <el-form-item label="完成条件" key="completionCondition">
          <el-input v-model="loopInstanceForm.completionCondition" clearable @change="updateLoopCondition" />
        </el-form-item>
        <el-form-item label="异步状态" key="async">
          <el-checkbox v-model="loopInstanceForm.asyncBefore" label="异步前" @change="updateLoopAsync('asyncBefore')" />
          <el-checkbox v-model="loopInstanceForm.asyncAfter" label="异步后" @change="updateLoopAsync('asyncAfter')" />
          <el-checkbox
            v-model="loopInstanceForm.exclusive"
            v-if="loopInstanceForm.asyncAfter || loopInstanceForm.asyncBefore"
            label="排除"
            @change="updateLoopAsync('exclusive')"
          />
        </el-form-item>
        <el-form-item label="重试周期" prop="timeCycle" v-if="loopInstanceForm.asyncAfter || loopInstanceForm.asyncBefore" key="timeCycle">
          <el-input v-model="loopInstanceForm.timeCycle" clearable @change="updateLoopTimeCycle" />
        </el-form-item>
      </template>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus';

interface Props {
  businessObject?: any;
  type?: string;
}

const props = defineProps<Props>();

const prefix = inject<string>('prefix');

interface LoopInstanceForm {
  completionCondition: string;
  loopCardinality: string;
  extensionElements: any[];
  asyncAfter: boolean;
  asyncBefore: boolean;
  exclusive: boolean;
  collection?: string;
  elementVariable?: string;
  timeCycle?: string;
}

const loopCharacteristics = ref<string>('');
const bpmnElement = shallowRef<any>(null);
const multiLoopInstance = shallowRef<any>(null);

//默认配置，用来覆盖原始不存在的选项，避免报错
const defaultLoopInstanceForm: LoopInstanceForm = reactive({
  completionCondition: '',
  loopCardinality: '',
  extensionElements: [],
  asyncAfter: false,
  asyncBefore: false,
  exclusive: false
});

const loopInstanceForm = ref<LoopInstanceForm>({ ...defaultLoopInstanceForm });

watch(
  () => props.businessObject,
  (val) => {
    if (val) {
      nextTick(() => {
        bpmnElement.value = (window as any).bpmnInstances.bpmnElement;
        getElementLoop(val);
      });
    }
  },
  { immediate: true }
);

const getElementLoop = (businessObject: any) => {
  if (!businessObject.loopCharacteristics) {
    loopCharacteristics.value = 'Null';
    loopInstanceForm.value = {};
    return;
  }
  if (businessObject.loopCharacteristics.$type === 'bpmn:StandardLoopCharacteristics') {
    loopCharacteristics.value = 'StandardLoop';
    loopInstanceForm.value = {};
    return;
  }
  if (businessObject.loopCharacteristics.isSequential) {
    loopCharacteristics.value = 'SequentialMultiInstance';
  } else {
    loopCharacteristics.value = 'ParallelMultiInstance';
  }
  // 合并配置
  loopInstanceForm.value = {
    ...defaultLoopInstanceForm,
    ...businessObject.loopCharacteristics,
    completionCondition: businessObject.loopCharacteristics?.completionCondition?.body ?? '',
    loopCardinality: businessObject.loopCharacteristics?.loopCardinality?.body ?? ''
  };
  // 保留当前元素 businessObject 上的 loopCharacteristics 实例
  multiLoopInstance.value = (window as any).bpmnInstances.bpmnElement.businessObject.loopCharacteristics;
  // 更新表单
  if (
    businessObject.loopCharacteristics.extensionElements &&
    businessObject.loopCharacteristics.extensionElements.values &&
    businessObject.loopCharacteristics.extensionElements.values.length
  ) {
    (loopInstanceForm.value as any).timeCycle = businessObject.loopCharacteristics.extensionElements.values[0].body;
  }
};

/** 从 extensionElements 读取 usertype */
const readUserType = (): string => {
  const bo = bpmnElement.value?.businessObject;
  if (!bo?.extensionElements?.values) return 'idm';
  for (const item of bo.extensionElements.values) {
    const key = item.$type?.split(':')[1];
    if (key === 'usertype') return item.body ?? item.$body ?? item.text ?? 'idm';
  }
  return 'idm';
};

/** 写入扩展属性 */
const saveExtAttr = (key: string, value: any) => {
  if (!bpmnElement.value) return;
  const bo = bpmnElement.value.businessObject;
  let ext = bo.get('extensionElements');
  if (!ext) {
    ext = (window as any).bpmnInstances.moddle.create('bpmn:ExtensionElements', { values: [] });
  }
  if (!ext.values) ext.values = [];
  ext.values = ext.values.filter((item: any) => item.$type?.split(':')[1] !== key);
  if (value != null && value !== '') {
    try {
      const el = (window as any).bpmnInstances.moddle.createAny(`flowable:${key}`, 'http://flowable.org/bpmn', { $body: String(value) });
      el.body = String(value);
      ext.values.push(el);
    } catch (e) { /* ignore */ }
  }
  (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, { extensionElements: ext });
};

/** 清空身份存储的人员数据并切到固定值 */
const clearIdmAndSwitchToStatic = () => {
  (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    assignee: null, candidateUsers: null, candidateGroups: null
  });
  saveExtAttr('usertype', 'static');
  saveExtAttr('userDistribution', undefined);
};

/** 实际执行多实例类型变更 */
const applyLoopType = (type: string) => {
  if (type === 'Null') {
    (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, { loopCharacteristics: null });
    return;
  }
  if (type === 'StandardLoop') {
    const loopCharacteristicsObject = (window as any).bpmnInstances.moddle.create('bpmn:StandardLoopCharacteristics');
    (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, {
      loopCharacteristics: loopCharacteristicsObject
    });
    multiLoopInstance.value = null;
    return;
  }
  if (type === 'SequentialMultiInstance') {
    multiLoopInstance.value = (window as any).bpmnInstances.moddle.create('bpmn:MultiInstanceLoopCharacteristics', {
      isSequential: true
    });
  } else {
    multiLoopInstance.value = (window as any).bpmnInstances.moddle.create('bpmn:MultiInstanceLoopCharacteristics');
  }
  (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    loopCharacteristics: multiLoopInstance.value
  });
};

const changeLoopCharacteristicsType = async (type: string) => {
  // 选择"无"时直接执行
  if (type === 'Null') {
    applyLoopType(type);
    return;
  }

  // 仅 UserTask 需要检查
  const isUserTask = props.type === 'UserTask';
  if (isUserTask && readUserType() === 'idm') {
    try {
      await ElMessageBox.confirm(
        '开启多实例后，人员分配仅支持"固定值"方式，当前"身份存储"中已设置的内容将被清空，是否继续？',
        '提示',
        { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
      );
      clearIdmAndSwitchToStatic();
      applyLoopType(type);
    } catch {
      // 用户取消，恢复下拉框
      loopCharacteristics.value = 'Null';
    }
    return;
  }

  applyLoopType(type);
};

// 循环基数
const updateLoopCardinality = (cardinality: string) => {
  let loopCardinality = null;
  if (cardinality && cardinality.length) {
    loopCardinality = (window as any).bpmnInstances.moddle.create('bpmn:FormalExpression', { body: cardinality });
  }
  (window as any).bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, multiLoopInstance.value, {
    loopCardinality
  });
};

// 完成条件
const updateLoopCondition = (condition: string) => {
  let completionCondition = null;
  if (condition && condition.length) {
    completionCondition = (window as any).bpmnInstances.moddle.create('bpmn:FormalExpression', { body: condition });
  }
  (window as any).bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, multiLoopInstance.value, {
    completionCondition
  });
};

// 重试周期
const updateLoopTimeCycle = (timeCycle: string) => {
  const extensionElements = (window as any).bpmnInstances.moddle.create('bpmn:ExtensionElements', {
    values: [
      (window as any).bpmnInstances.moddle.create(`${prefix}:FailedJobRetryTimeCycle`, {
        body: timeCycle
      })
    ]
  });
  (window as any).bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, multiLoopInstance.value, {
    extensionElements
  });
};

// 直接更新的基础信息
const updateLoopBase = () => {
  (window as any).bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, multiLoopInstance.value, {
    collection: loopInstanceForm.value.collection || null,
    elementVariable: loopInstanceForm.value.elementVariable || null
  });
};

// 各异步状态
const updateLoopAsync = (key: string) => {
  const { asyncBefore, asyncAfter } = loopInstanceForm.value;
  let asyncAttr: any = Object.create(null);
  if (!asyncBefore && !asyncAfter) {
    (loopInstanceForm.value as any).exclusive = false;
    asyncAttr = { asyncBefore: false, asyncAfter: false, exclusive: false, extensionElements: null };
  } else {
    (asyncAttr as any)[key] = (loopInstanceForm.value as any)[key];
  }
  (window as any).bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, multiLoopInstance.value, asyncAttr);
};

onBeforeUnmount(() => {
  multiLoopInstance.value = null;
  bpmnElement.value = null;
});
</script>
