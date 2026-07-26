<template>
  <el-col :span="element.span" :class="className" @click.stop="activeItem(element)">
    <el-form-item :label="element.label" :label-width="element.labelWidth ? element.labelWidth + 'px' : null"
      :required="element.required" v-if="element.layout === 'colFormItem'">
      <render :key="element.tag" :conf="element" v-model="element.defaultValue" />
    </el-form-item>
    <!-- 明细表容器 -->
    <el-row :gutter="element.gutter" :class="element.class" @click.stop="activeItem(element)"
      v-else-if="element.layout === 'rowFormItem' && element.type === 'detail'">
      <div class="detail-table-header">
        <span class="detail-table-label">{{ element.label || '明细表' }}</span>
        <span class="detail-key-wrapper">
          <span class="detail-key-label">detailKey:</span>
          <el-input v-model="element.detailKey" size="small" placeholder="请输入明细标识"
            class="detail-key-input" @click.stop />
        </span>
        <el-button type="danger" size="small" class="detail-delete-btn"
          @click.stop="deleteItem(index)">
          <el-icon><Delete /></el-icon> 删除明细表
        </el-button>
      </div>
      <span class="component-name">{{ element.detailKey || '明细表' }}</span>
      <draggable group="componentsGroup" :animation="340" :list="element.children" class="drag-wrapper detail-drag-wrapper"
        item-key="label" ref="draggableItemRef" :component-data="getComponentData()">
        <template #item="scoped">
          <draggable-item :key="scoped.element.renderKey" :drawing-list="element.children" :element="scoped.element"
            :index="index" :active-id="activeId" :form-conf="formConf" @activeItem="activeItem(scoped.element)"
            @copyItem="copyItem(scoped.element, element.children)"
            @deleteItem="deleteItem(scoped.index, element.children)" />
        </template>
      </draggable>
      <div v-if="element.children.length === 0" class="detail-empty-hint">
        拖拽组件到此处作为明细表列
      </div>
      <div class="detail-add-row-hint">
        <el-icon><Plus /></el-icon> 新增行（运行时可用）
      </div>
    </el-row>
    <!-- 普通行容器 -->
    <el-row :gutter="element.gutter" :class="element.class" @click.stop="activeItem(element)" v-else>
      <span class="component-name"> {{ element.componentName }} </span>
      <draggable group="componentsGroup" :animation="340" :list="element.children" class="drag-wrapper" item-key="label"
        ref="draggableItemRef" :component-data="getComponentData()">
        <template #item="scoped">
          <draggable-item :key="scoped.element.renderKey" :drawing-list="element.children" :element="scoped.element"
            :index="index" :active-id="activeId" :form-conf="formConf" @activeItem="activeItem(scoped.element)"
            @copyItem="copyItem(scoped.element, element.children)"
            @deleteItem="deleteItem(scoped.index, element.children)" />
        </template>
      </draggable>
    </el-row>
    <span class="drawing-item-copy" title="复制" @click.stop="copyItem(element)"
      v-if="!(element.layout === 'rowFormItem' && element.type === 'detail')">
      <el-icon><CopyDocument /></el-icon>
    </span>
    <span class="drawing-item-delete" title="删除" @click.stop="deleteItem(index)"
      v-if="!(element.layout === 'rowFormItem' && element.type === 'detail')">
      <el-icon><Delete /></el-icon>
    </span>
  </el-col>
</template>
<script setup lang="ts" name="DraggableItem">
import draggable from "vuedraggable/dist/vuedraggable.common"
import render from '@/components/FormEngine/render'

const props = defineProps({
  element: Object,
  index: Number,
  drawingList: Array,
  activeId: {
    type: [String, Number]
  },
  formConf: Object
})
const className = ref('')
const draggableItemRef = ref(null)
const emits = defineEmits(['activeItem', 'copyItem', 'deleteItem'])

function activeItem(item: Element): void {
  emits('activeItem', item)
}
function copyItem(item: Element, parent?: Element[]): void {
  emits('copyItem', item, parent ?? props.drawingList)
}
function deleteItem(item: number | Element, parent?: Element[]): void {
  emits('deleteItem', item, parent ?? props.drawingList)
}

function getComponentData(): Record<string, any> {
  return {
    gutter: props.element.gutter,
    justify: props.element.justify,
    align: props.element.align
  }
}

watch(() => props.activeId, (val: string) => {
  className.value = (props.element.layout === 'rowFormItem' ? 'drawing-row-item' : 'drawing-item') + (val === props.element.formId ? ' active-from-item' : '')
  if (props.formConf.unFocusedComponentBorder) {
    className.value += ' unfocus-bordered'
  }
}, { immediate: true })
</script>

<style scoped>
.detail-table-header {
  display: flex;
  align-items: center;
  width: 100%;
  padding: 8px 12px;
  background: #f0f7ff;
  border-bottom: 1px solid #d4e5ff;
  gap: 12px;
}
.detail-table-label {
  font-weight: bold;
  font-size: 14px;
  color: #303133;
  white-space: nowrap;
}
.detail-key-wrapper {
  display: flex;
  align-items: center;
  gap: 4px;
}
.detail-key-label {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
}
.detail-key-input {
  width: 140px;
}
.detail-delete-btn {
  margin-left: auto;
}
.detail-drag-wrapper {
  min-height: 50px;
}
.detail-empty-hint {
  width: 100%;
  text-align: center;
  padding: 16px 0;
  color: #c0c4cc;
  font-size: 13px;
  border: 1px dashed #dcdfe6;
  margin: 4px 12px;
  border-radius: 4px;
}
.detail-add-row-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  width: 100%;
  padding: 8px 0;
  color: #909399;
  font-size: 12px;
  border-top: 1px dashed #dcdfe6;
  cursor: default;
}
</style>