<template>
  <div style="margin-top: 16px">
    <el-alert type="info" :closable="false" show-icon title="取消事件无需额外配置，用于取消事务子流程。" />
  </div>
</template>

<script setup lang="ts">
interface Props { id?: string; type?: string; }
defineProps<Props>();
</script>
