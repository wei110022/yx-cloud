<template>
  <div>
    <svg-icon icon-class="question" @click="goto" />
  </div>
</template>

<script setup lang="ts">
const url = ref<string>('https://yx.vip/doc')

function goto(): void {
  window.open(url.value)
}
</script>