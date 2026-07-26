<template>
  <div style="margin-top: 16px">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="手工任务无需额外属性配置，仅支持基础信息和异步延续设置。"
    />
  </div>
</template>

<script setup lang="ts">

interface Props {
  id?: string
  type?: string
}

defineProps<Props>()
</script>
