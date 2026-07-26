<template>
  <div class="app-container" style="padding: 0;">
    <iframe 
      :src="modelerUrl" 
      width="100%" 
      :height="iframeHeight" 
      frameborder="0"
      style="border: none;"
    />
  </div>
</template>

<script setup name="modeler">
import { useRoute } from 'vue-router'

const route = useRoute()

// 计算 iframe 高度
const iframeHeight = ref('calc(100vh - 84px)')

// 构建 modeler URL
const modelerUrl = computed(() => {
  const modelId = route.query.modelId
  if (modelId) {
    return `/flowable-design/modeler/#/editor/${modelId}`
  }
  return '/flowable-design/modeler/#/processes'
})
</script>
