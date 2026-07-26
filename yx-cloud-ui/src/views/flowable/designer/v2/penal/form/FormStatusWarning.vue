<template>
  <!-- 表单已删除或已禁用时展示警告 -->
  <el-alert
    v-if="showWarning"
    type="warning"
    :closable="false"
    show-icon
    style="margin-bottom: 8px;"
  >
    <template #title>
      表单已不可用
    </template>
    <template #default>
      <span>表单已不可用，请更换表单，之前配置的字段权限已失效</span>
    </template>
  </el-alert>
</template>

<script setup lang="ts">
/**
 * 表单状态警告组件
 * 当关联表单已删除或已禁用时，展示警告并通知父组件禁用保存按钮
 */

interface Props {
  /** 表单定义 ID */
  formDefinitionId: string | number | null
  /** 表单状态：normal-正常 / disabled-已禁用 / deleted-已删除 / null-未知 */
  formStatus: 'normal' | 'disabled' | 'deleted' | null
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'save-disabled', disabled: boolean): void
}>()

/** 是否展示警告：表单已删除或已禁用时展示 */
const showWarning = computed(() => {
  return props.formStatus === 'deleted' || props.formStatus === 'disabled'
})

/** 监听警告状态变化，通知父组件是否禁用保存按钮 */
watch(
  showWarning,
  (val) => {
    emit('save-disabled', val)
  },
  { immediate: true }
)
</script>
