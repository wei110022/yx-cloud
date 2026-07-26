<template>
  <div class="panel-tab__content">
    <el-form size="small" label-width="80px" @submit.prevent>
      <el-form-item label="表单标识">
        <el-input v-model="formKey" clearable @change="updateElementFormKey" />
      </el-form-item>
      <el-form-item label="业务标识">
        <el-select v-model="businessKey" @change="updateElementBusinessKey">
          <el-option v-for="i in fieldList" :key="i.id" :value="i.id" :label="i.label" />
          <el-option label="无" value="" />
        </el-select>
      </el-form-item>
    </el-form>

    <!--字段列表-->
    <div class="element-property list-property">
      <el-divider><el-icon><Coin /></el-icon> 表单字段</el-divider>
      <el-table :data="fieldList" size="small" max-height="240" border fit>
        <el-table-column label="序号" type="index" width="50px" />
        <el-table-column label="字段名称" prop="label" min-width="80px" show-overflow-tooltip />
        <el-table-column label="字段类型" prop="type" min-width="80px" :formatter="row => fieldType[row.type] || row.type" show-overflow-tooltip />
        <el-table-column label="默认值" prop="defaultValue" min-width="80px" show-overflow-tooltip />
        <el-table-column label="操作" width="90px">
          <template #default="{ row, $index }">
            <el-button size="small" link @click="openFieldForm(row, $index)">编辑</el-button>
            <el-divider direction="vertical" />
            <el-button size="small" link style="color: #ff4d4f" @click="removeField(row, $index)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div class="element-drawer__button">
      <el-button size="small" type="primary" :icon="Plus" @click="openFieldForm(null, -1)">添加字段</el-button>
    </div>

    <!--字段配置侧边栏-->
    <el-drawer v-model="fieldModelVisible" title="字段配置" :size="`${width}px`" append-to-body destroy-on-close>
      <el-form :model="formFieldForm" label-width="90px" size="small" @submit.prevent>
        <el-form-item label="字段 ID">
          <el-input v-model="formFieldForm.id" clearable />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="formFieldForm.typeType" placeholder="请选择字段类型" clearable @change="changeFieldTypeType">
            <el-option v-for="(value, key) of fieldType" :label="value" :value="key" :key="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型名称" v-if="formFieldForm.typeType === 'custom'">
          <el-input v-model="formFieldForm.type" clearable />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="formFieldForm.label" clearable />
        </el-form-item>
        <el-form-item label="时间格式" v-if="formFieldForm.typeType === 'date'">
          <el-input v-model="formFieldForm.datePattern" clearable />
        </el-form-item>
        <el-form-item label="默认值">
          <el-input v-model="formFieldForm.defaultValue" clearable />
        </el-form-item>
      </el-form>

      <!-- 枚举值设置-->
      <template v-if="formFieldForm.type === 'enum'">
        <el-divider key="enum-divider" />
        <p class="listener-filed__title" key="enum-title">
          <span><el-icon><IconMenu /></el-icon>枚举值列表：</span>
          <el-button size="small" type="primary" @click="openFieldOptionForm(null, -1, 'enum')">添加枚举值</el-button>
        </p>
        <el-table :data="fieldEnumList" size="small" key="enum-table" max-height="240" border fit>
          <el-table-column label="序号" width="50px" type="index" />
          <el-table-column label="枚举值编号" prop="id" min-width="100px" show-overflow-tooltip />
          <el-table-column label="枚举值名称" prop="name" min-width="100px" show-overflow-tooltip />
          <el-table-column label="操作" width="90px">
            <template #default="{ row, $index }">
              <el-button size="small" link @click="openFieldOptionForm(row, $index, 'enum')">编辑</el-button>
              <el-divider direction="vertical" />
              <el-button size="small" link style="color: #ff4d4f" @click="removeFieldOptionItem(row, $index, 'enum')">移除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <!-- 校验规则 -->
      <el-divider key="validation-divider" />
      <p class="listener-filed__title" key="validation-title">
        <span><el-icon><IconMenu /></el-icon>约束条件列表</span>
        <el-button size="small" type="primary" @click="openFieldOptionForm(null, -1, 'constraint')">添加约束</el-button>
      </p>
      <el-table :data="fieldConstraintsList" size="small" key="validation-table" max-height="240" border fit>
        <el-table-column label="序号" width="50px" type="index" />
        <el-table-column label="约束名称" prop="name" min-width="100px" show-overflow-tooltip />
        <el-table-column label="约束配置" prop="config" min-width="100px" show-overflow-tooltip />
        <el-table-column label="操作" width="90px">
          <template #default="{ row, $index }">
            <el-button size="small" link @click="openFieldOptionForm(row, $index, 'constraint')">编辑</el-button>
            <el-divider direction="vertical" />
            <el-button size="small" link style="color: #ff4d4f" @click="removeFieldOptionItem(row, $index, 'constraint')">移除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 表单属性-->
      <el-divider key="property-divider" />
      <p class="listener-filed__title" key="property-title">
        <span><el-icon><IconMenu /></el-icon>字段属性列表：</span>
        <el-button size="small" type="primary" @click="openFieldOptionForm(null, -1, 'property')">添加属性</el-button>
      </p>
      <el-table :data="fieldPropertiesList" size="small" key="property-table" max-height="240" border fit>
        <el-table-column label="序号" width="50px" type="index" />
        <el-table-column label="属性编号" prop="id" min-width="100px" show-overflow-tooltip />
        <el-table-column label="属性值" prop="value" min-width="100px" show-overflow-tooltip />
        <el-table-column label="操作" width="90px">
          <template #default="{ row, $index }">
            <el-button size="small" link @click="openFieldOptionForm(row, $index, 'property')">编辑</el-button>
            <el-divider direction="vertical" />
            <el-button size="small" link style="color: #ff4d4f" @click="removeFieldOptionItem(row, $index, 'property')">移除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 底部按钮 -->
      <div class="element-drawer__button">
        <el-button size="small" @click="fieldModelVisible = false">取 消</el-button>
        <el-button size="small" type="primary" @click="saveField">保 存</el-button>
      </div>
    </el-drawer>

    <el-dialog v-model="fieldOptionModelVisible" :title="optionModelTitle" width="600px" append-to-body destroy-on-close>
      <el-form :model="fieldOptionForm" size="small" label-width="96px" @submit.prevent>
        <el-form-item label="编号/ID" v-if="fieldOptionType !== 'constraint'" key="option-id">
          <el-input v-model="fieldOptionForm.id" clearable />
        </el-form-item>
        <el-form-item label="名称" v-if="fieldOptionType !== 'property'" key="option-name">
          <el-input v-model="fieldOptionForm.name" clearable />
        </el-form-item>
        <el-form-item label="配置" v-if="fieldOptionType === 'constraint'" key="option-config">
          <el-input v-model="fieldOptionForm.config" clearable />
        </el-form-item>
        <el-form-item label="值" v-if="fieldOptionType === 'property'" key="option-value">
          <el-input v-model="fieldOptionForm.value" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="fieldOptionModelVisible = false">取 消</el-button>
        <el-button size="small" type="primary" @click="saveFieldOption">保 存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Plus, Menu as IconMenu, Coin } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const prefix = inject<string>('prefix');
const width = inject<number>('width');

interface FormField {
  id?: string;
  type?: string;
  label?: string;
  defaultValue?: string;
  datePattern?: string;
  typeType?: string;
  properties?: any;
  validation?: any;
  values?: any[];
}

const formKey = ref<string>('');
const businessKey = ref<string>('');
const optionModelTitle = ref<string>('');
const fieldList = ref<any[]>([]);
const bpmnElement = shallowRef<any>(null);
const elExtensionElements = shallowRef<any>(null);
const formData = shallowRef<any>(null);
const otherExtensions = ref<any[]>([]);

const formFieldForm = ref<FormField>({});
const fieldType = reactive({
  long: '长整型',
  string: '字符串',
  boolean: '布尔值',
  date: '日期型',
  enum: '枚举值',
  custom: '自定义类型'
});
const formFieldIndex = ref<number>(-1); // 编辑中的字段，-1 为新增
const formFieldOptionIndex = ref<number>(-1); // 编辑中的字段配置项， -1 为新增
const fieldModelVisible = ref<boolean>(false);
const fieldOptionModelVisible = ref<boolean>(false);
const fieldOptionForm = ref<any>({}); // 当前激活的字段配置项数据
const fieldOptionType = ref<string>(''); // 当前激活的字段配置项弹窗类型
const fieldEnumList = ref<any[]>([]); // 枚举值列表
const fieldConstraintsList = ref<any[]>([]); // 约束条件列表
const fieldPropertiesList = ref<any[]>([]); // 绑定属性列表
watch(
  () => props.id,
  (val) => {
    if (val && val.length) {
      nextTick(() => resetFormList());
    }
  },
  { immediate: true }
);

const resetFormList = () => {
  bpmnElement.value = (window as any).bpmnInstances.bpmnElement;
  formKey.value = bpmnElement.value.businessObject.formKey;
  // 获取元素扩展属性或者创建扩展属性
  elExtensionElements.value =
    bpmnElement.value.businessObject.get('extensionElements') || (window as any).bpmnInstances.moddle.create('bpmn:ExtensionElements', { values: [] });
  // 获取元素表单配置 或者创建新的表单配置
  formData.value =
    elExtensionElements.value.values.filter((ex: any) => ex.$type === `${prefix}:FormData`)?.[0] ||
    (window as any).bpmnInstances.moddle.create(`${prefix}:FormData`, { fields: [] });

  // 业务标识 businessKey，绑定在 formData 上
  businessKey.value = formData.value.businessKey;

  // 保留剩余扩展元素，便于后面更新该元素对应属性
  otherExtensions.value = elExtensionElements.value.values.filter((ex: any) => ex.$type !== `${prefix}:FormData`);

  // 复制原始值，填充表格
  fieldList.value = JSON.parse(JSON.stringify(formData.value.fields || []));

  // 更新元素扩展属性，避免后续报错
  updateElementExtensions();
};

const updateElementFormKey = () => {
  (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, { formKey: formKey.value });
};

const updateElementBusinessKey = () => {
  (window as any).bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, formData.value, {
    businessKey: businessKey.value
  });
};

// 根据类型调整字段 type
const changeFieldTypeType = (type: string) => {
  formFieldForm.value.type = type === 'custom' ? '' : type;
};

// 打开字段详情侧边栏
const openFieldForm = (field: any, index: number) => {
  formFieldIndex.value = index;
  if (index !== -1) {
    const FieldObject = formData.value.fields[index];
    formFieldForm.value = JSON.parse(JSON.stringify(field));
    // 设置自定义类型
    formFieldForm.value.typeType = !fieldType[field.type] ? 'custom' : field.type;
    // 初始化枚举值列表
    if (field.type === 'enum') {
      fieldEnumList.value = JSON.parse(JSON.stringify(FieldObject?.values || []));
    }
    // 初始化约束条件列表
    fieldConstraintsList.value = JSON.parse(JSON.stringify(FieldObject?.validation?.constraints || []));
    // 初始化自定义属性列表
    fieldPropertiesList.value = JSON.parse(JSON.stringify(FieldObject?.properties?.values || []));
  } else {
    formFieldForm.value = {};
    // 初始化枚举值列表
    fieldEnumList.value = [];
    // 初始化约束条件列表
    fieldConstraintsList.value = [];
    // 初始化自定义属性列表
    fieldPropertiesList.value = [];
  }
  fieldModelVisible.value = true;
};

// 打开字段 某个 配置项弹窗
const openFieldOptionForm = (option: any, index: number, type: string) => {
  fieldOptionModelVisible.value = true;
  fieldOptionType.value = type;
  formFieldOptionIndex.value = index;
  if (type === 'property') {
    fieldOptionForm.value = option ? JSON.parse(JSON.stringify(option)) : {};
    optionModelTitle.value = '属性配置';
    return;
  }
  if (type === 'enum') {
    fieldOptionForm.value = option ? JSON.parse(JSON.stringify(option)) : {};
    optionModelTitle.value = '枚举值配置';
    return;
  }
  fieldOptionForm.value = option ? JSON.parse(JSON.stringify(option)) : {};
  optionModelTitle.value = '约束条件配置';
};

// 保存字段某个配置项
const saveFieldOption = () => {
  if (formFieldOptionIndex.value === -1) {
    if (fieldOptionType.value === 'property') {
      fieldPropertiesList.value.push(fieldOptionForm.value);
    }
    if (fieldOptionType.value === 'constraint') {
      fieldConstraintsList.value.push(fieldOptionForm.value);
    }
    if (fieldOptionType.value === 'enum') {
      fieldEnumList.value.push(fieldOptionForm.value);
    }
  } else {
    if (fieldOptionType.value === 'property') {
      fieldPropertiesList.value.splice(formFieldOptionIndex.value, 1, fieldOptionForm.value);
    }
    if (fieldOptionType.value === 'constraint') {
      fieldConstraintsList.value.splice(formFieldOptionIndex.value, 1, fieldOptionForm.value);
    }
    if (fieldOptionType.value === 'enum') {
      fieldEnumList.value.splice(formFieldOptionIndex.value, 1, fieldOptionForm.value);
    }
  }
  fieldOptionModelVisible.value = false;
  fieldOptionForm.value = {};
};

// 保存字段配置
const saveField = () => {
  const { id, type, typeType, label, defaultValue, datePattern } = formFieldForm.value;
  // 验证字段 ID 和类型是否已填写
  if (!id) {
    ElMessage.warning('请填写字段 ID');
    return;
  }
  if (!typeType && !type) {
    ElMessage.warning('请选择字段类型');
    return;
  }
  const Field = (window as any).bpmnInstances.moddle.create(`${prefix}:FormField`, { id, type, label });
  if (defaultValue) Field.defaultValue = defaultValue;
  if (datePattern) Field.datePattern = datePattern;
  // 构建属性
  if (fieldPropertiesList.value && fieldPropertiesList.value.length) {
    const fieldPropertyList = fieldPropertiesList.value.map((fp: any) => {
      return (window as any).bpmnInstances.moddle.create(`${prefix}:Property`, { id: fp.id, value: fp.value });
    });
    Field.properties = (window as any).bpmnInstances.moddle.create(`${prefix}:Properties`, {
      values: fieldPropertyList
    });
  }
  // 构建校验规则
  if (fieldConstraintsList.value && fieldConstraintsList.value.length) {
    const fieldConstraintList = fieldConstraintsList.value.map((fc: any) => {
      return (window as any).bpmnInstances.moddle.create(`${prefix}:Constraint`, { name: fc.name, config: fc.config });
    });
    Field.validation = (window as any).bpmnInstances.moddle.create(`${prefix}:Validation`, {
      constraints: fieldConstraintList
    });
  }
  // 构建枚举值
  if (fieldEnumList.value && fieldEnumList.value.length) {
    Field.values = fieldEnumList.value.map((fe: any) => {
      return (window as any).bpmnInstances.moddle.create(`${prefix}:Value`, { name: fe.name, id: fe.id });
    });
  }
  // 更新数组 的表单配置实例
  if (formFieldIndex.value === -1) {
    fieldList.value.push(formFieldForm.value);
    formData.value.fields.push(Field);
  } else {
    fieldList.value.splice(formFieldIndex.value, 1, formFieldForm.value);
    formData.value.fields.splice(formFieldIndex.value, 1, Field);
  }
  updateElementExtensions();
  fieldModelVisible.value = false;
};

// 移除某个字段的配置项
const removeFieldOptionItem = (option: any, index: number, type: string) => {
  if (type === 'property') {
    fieldPropertiesList.value.splice(index, 1);
    return;
  }
  if (type === 'enum') {
    fieldEnumList.value.splice(index, 1);
    return;
  }
  fieldConstraintsList.value.splice(index, 1);
};

// 移除 字段
const removeField = (field: any, index: number) => {
  fieldList.value.splice(index, 1);
  formData.value.fields.splice(index, 1);
  updateElementExtensions();
};

const updateElementExtensions = () => {
  // 更新回扩展元素
const newElExtensionElements = (window as any).bpmnInstances.moddle.create(`bpmn:ExtensionElements`, {
    values: otherExtensions.value.concat(formData.value)
  });
  // 更新到元素上
  (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    extensionElements: newElExtensionElements
  });
};
</script>
