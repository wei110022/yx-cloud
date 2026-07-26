<template>
  <footer v-if="visible" class="copyright">
    <span>{{ content }}</span>
    <span class="footer-divider">|</span>
    <a href="https://beian.miit.gov.cn/" target="_blank" rel="noopener noreferrer" class="beian-link">鲁ICP备2026019772号-1</a>
    <span class="footer-divider">|</span>
    <a href="https://beian.mps.gov.cn/#/query/webSearch?code=37030302001239" target="_blank" rel="noreferrer" class="beian-link">
      <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" style="vertical-align: middle; margin-right: 4px; width: 14px; height: 14px; display: inline-block;"><path fill="currentColor" d="M512 64L128 192v384c0 212 171 384 384 384s384-172 384-384V192L512 64zm0 96l320 104v288c0 176-144 320-320 320S192 728 192 552V264l320-104z"/></svg>鲁公网安备37030302001239号
    </a>
  </footer>
</template>

<script setup lang="ts">
import useSettingsStore from '@/store/modules/settings'

const settingsStore = useSettingsStore()

const visible = computed(() => settingsStore.footerVisible)
const content = computed(() => settingsStore.footerContent)
</script>

<style scoped>
.copyright {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 36px;
  padding: 10px 20px;
  text-align: right;
  background-color: var(--el-bg-color, #f8f8f8);
  color: var(--el-text-color-secondary, #909399);
  font-size: 14px;
  border-top: 1px solid var(--el-border-color-lighter, #e7e7e7);
  z-index: 999;
}

.footer-divider {
  margin: 0 8px;
  color: var(--el-text-color-placeholder, #ccc);
}

.beian-link {
  color: var(--el-text-color-secondary, #909399);
  text-decoration: none;
}

.beian-link:hover {
  color: var(--el-color-primary);
  text-decoration: underline;
}
</style>
