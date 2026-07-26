<template>
  <div class="panel-tab__content">
    <el-table :data="elementPropertyList" size="small" max-height="240" border fit>
      <el-table-column label="序号" width="50px" type="index" />
      <el-table-column label="属性名" prop="name" min-width="100px" show-overflow-tooltip />
      <el-table-column label="属性值" prop="value" min-width="100px" show-overflow-tooltip />
      <el-table-column label="操作" width="90px">
        <template #default="{ row, $index }">
          <el-button size="small" link @click="openAttributesForm(row, $index)">编辑</el-button>
          <el-divider direction="vertical" />
          <el-button size="small" link style="color: #ff4d4f" @click="removeAttributes(row, $index)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="element-drawer__button">
      <el-button size="small" type="primary" :icon="Plus" @click="openAttributesForm(null, -1)">添加属性</el-button>
    </div>

    <el-dialog v-model="propertyFormModelVisible" title="属性配置" width="600px" append-to-body destroy-on-close>
      <el-form :model="propertyForm" label-width="80px" size="small" ref="attributeFormRef" @submit.prevent>
        <el-form-item label="属性名称" prop="name">
          <el-input v-model="propertyForm.name" clearable />
        </el-form-item>
        <el-form-item label="属性值：" prop="value">
          <el-input v-model="propertyForm.value" clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="propertyFormModelVisible = false">取 消</el-button>
        <el-button size="small" type="primary" @click="saveAttribute">保 存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { Plus } from '@element-plus/icons-vue';
import { ElMessageBox } from 'element-plus';

interface Props {
  id?: string;
  type?: string;
}

const props = defineProps<Props>();

const prefix = inject<string>('prefix');
const width = inject<number>('width');

interface PropertyForm {
  name?: string;
  value?: string;
}

const elementPropertyList = ref<any[]>([]);
const propertyForm = ref<PropertyForm>({});
const editingPropertyIndex = ref<number>(-1);
const propertyFormModelVisible = ref<boolean>(false);
const bpmnElement = shallowRef<any>(null);
const otherExtensionList = ref<any[]>([]);
const bpmnElementProperties = shallowRef<any[]>([]);
const bpmnElementPropertyList = ref<any[]>([]);
const attributeFormRef = ref<any>(null);

watch(
  () => props.id,
  (val) => {
    if (val && val.length) {
      nextTick(() => resetAttributesList());
    }
  },
  { immediate: true }
);

const resetAttributesList = () => {
  bpmnElement.value = (window as any).bpmnInstances.bpmnElement;
  otherExtensionList.value = []; // 其他扩展配置
  bpmnElementProperties.value =
    bpmnElement.value.businessObject?.extensionElements?.values?.filter((ex: any) => {
      if (ex.$type !== `${prefix}:Properties`) {
        otherExtensionList.value.push(ex);
      }
      return ex.$type === `${prefix}:Properties`;
    }) ?? [];

  // 保存所有的 扩展属性字段
  bpmnElementPropertyList.value = bpmnElementProperties.value.reduce((pre, current) => pre.concat(current.values), []);
  // 复制 显示
  elementPropertyList.value = JSON.parse(JSON.stringify(bpmnElementPropertyList.value ?? []));
};

const openAttributesForm = (attr: any, index: number) => {
  editingPropertyIndex.value = index;
  propertyForm.value = index === -1 ? {} : JSON.parse(JSON.stringify(attr));
  propertyFormModelVisible.value = true;
  nextTick(() => {
    if (attributeFormRef.value) attributeFormRef.value.clearValidate();
  });
};

const removeAttributes = (attr: any, index: number) => {
  ElMessageBox.confirm('确认移除该属性吗？', '提示', {
    confirmButtonText: '确 定',
    cancelButtonText: '取 消',
    type: 'warning'
  })
    .then(() => {
      elementPropertyList.value.splice(index, 1);
      bpmnElementPropertyList.value.splice(index, 1);
      // 新建一个属性字段的保存列表
      const propertiesObject = (window as any).bpmnInstances.moddle.create(`${prefix}:Properties`, {
        values: bpmnElementPropertyList.value
      });
      updateElementExtensions(propertiesObject);
      resetAttributesList();
    })
    .catch(() => console.info('操作取消'));
};

const saveAttribute = () => {
  const { name, value } = propertyForm.value;
  if (editingPropertyIndex.value !== -1) {
    (window as any).bpmnInstances.modeling.updateModdleProperties(bpmnElement.value, bpmnElementPropertyList.value[editingPropertyIndex.value], {
      name,
      value
    });
  } else {
    // 新建属性字段
const newPropertyObject = (window as any).bpmnInstances.moddle.create(`${prefix}:Property`, { name, value });
    // 新建一个属性字段的保存列表
    const propertiesObject = (window as any).bpmnInstances.moddle.create(`${prefix}:Properties`, {
      values: bpmnElementPropertyList.value.concat([newPropertyObject])
    });
    updateElementExtensions(propertiesObject);
  }
  propertyFormModelVisible.value = false;
  resetAttributesList();
};

const updateElementExtensions = (properties: any) => {
  const extensions = (window as any).bpmnInstances.moddle.create('bpmn:ExtensionElements', {
    values: otherExtensionList.value.concat([properties])
  });
  (window as any).bpmnInstances.modeling.updateProperties(bpmnElement.value, {
    extensionElements: extensions
  });
};
</script>
