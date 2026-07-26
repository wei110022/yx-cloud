<template>
  <div class="doc-editor-page">
    <!-- 顶部栏 -->
    <header class="editor-header">
      <div class="header-left">
        <el-button link @click="goBack" class="back-btn">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <div class="file-icon" :class="docTypeClass">{{ docTypeIcon }}</div>
        <el-input
          v-model="docTitle"
          class="title-input"
          placeholder="未命名文档"
          @blur="saveTitle"
          @keyup.enter="($event.target as HTMLInputElement)?.blur()"
        />
      </div>
      <div class="header-right">
        <span class="save-status">{{ saveStatus }}</span>
        <el-button size="small" @click="handleSave">保存</el-button>
      </div>
    </header>

    <!-- Univer 编辑器容器 -->
    <div id="univer-container" class="editor-container" v-loading="loading"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import useSettingsStore from '@/store/modules/settings'
import { getDocument, updateDocument, saveDocContent, getDocContent } from '@/api/document/index'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const docTitle = ref('未命名文档')
const saveStatus = ref('已保存')
const docType = ref(1)

let univerAPI: any = null
let autoSaveTimer: ReturnType<typeof setInterval> | null = null

const docTypeClass = computed(() => {
  const map: Record<number, string> = { 1: 'word', 2: 'excel', 3: 'ppt' }
  return map[docType.value] || 'word'
})

const docTypeIcon = computed(() => {
  const map: Record<number, string> = { 1: 'W', 2: 'S', 3: 'P' }
  return map[docType.value] || 'W'
})

// 同步暗黑模式
onMounted(async () => {
  const settingsStore = useSettingsStore()
  if (settingsStore.isDark) {
    document.documentElement.classList.add('dark')
  }

  const id = Number(route.params.id)
  if (!id) {
    ElMessage.error('文档ID无效')
    return
  }

  // 加载文档信息
  try {
    const res = await getDocument(id)
    const doc = res.data
    if (doc) {
      docTitle.value = doc.title || '未命名文档'
      docType.value = doc.docType || 1
    }
  } catch (e) {
    ElMessage.error('加载文档信息失败')
  }

  // 初始化 Univer 编辑器
  await initUniver()
})

async function initUniver() {
  loading.value = true
  const id = Number(route.params.id)
  
  // 先加载已保存的内容
  let savedContent: any = null
  try {
    const contentRes = await getDocContent(id)
    if (contentRes.msg && contentRes.msg !== 'null' && contentRes.msg !== '') {
      savedContent = JSON.parse(contentRes.msg)
    }
  } catch (e) {
    // 无已保存内容，正常
  }

  try {
    if (docType.value === 3) {
      // PPT - Univer 开源版暂不支持演示文稿，使用文档编辑器替代
      ElMessage.warning('演示文稿编辑器开发中，当前以文档模式打开')
    }

    if (docType.value === 2) {
      // 表格
      const { UniverSheetsCorePreset } = await import('@univerjs/preset-sheets-core')
      const { UniverSheetsDrawingPreset } = await import('@univerjs/preset-sheets-drawing')
      const UniverPresetSheetsCoreZhCN = (await import('@univerjs/preset-sheets-core/locales/zh-CN')).default
      const UniverPresetSheetsDrawingZhCN = (await import('@univerjs/preset-sheets-drawing/locales/zh-CN')).default
      const { createUniver, LocaleType, mergeLocales } = await import('@univerjs/presets')
      await import('@univerjs/preset-sheets-core/lib/index.css')
      await import('@univerjs/preset-sheets-drawing/lib/index.css')

      const { univerAPI: api } = createUniver({
        locale: LocaleType.ZH_CN,
        locales: {
          [LocaleType.ZH_CN]: mergeLocales(UniverPresetSheetsCoreZhCN, UniverPresetSheetsDrawingZhCN),
        },
        presets: [
          UniverSheetsCorePreset({ container: 'univer-container' }),
          UniverSheetsDrawingPreset(),
        ],
      })
      univerAPI = api
      univerAPI.createUniverSheet(savedContent || {})
    } else {
      // 文档
      const { UniverDocsCorePreset } = await import('@univerjs/preset-docs-core')
      const { UniverDocsDrawingPreset } = await import('@univerjs/preset-docs-drawing')
      const UniverPresetDocsCoreZhCN = (await import('@univerjs/preset-docs-core/locales/zh-CN')).default
      const UniverPresetDocsDrawingZhCN = (await import('@univerjs/preset-docs-drawing/locales/zh-CN')).default
      const { createUniver, LocaleType, mergeLocales } = await import('@univerjs/presets')
      await import('@univerjs/preset-docs-core/lib/index.css')
      await import('@univerjs/preset-docs-drawing/lib/index.css')

      const { univerAPI: api } = createUniver({
        locale: LocaleType.ZH_CN,
        locales: {
          [LocaleType.ZH_CN]: mergeLocales(UniverPresetDocsCoreZhCN, UniverPresetDocsDrawingZhCN),
        },
        presets: [
          UniverDocsCorePreset({ container: 'univer-container' }),
          UniverDocsDrawingPreset(),
        ],
      })
      univerAPI = api
      univerAPI.createUniverDoc(savedContent || {})
    }
  } catch (e) {
    console.error('Univer 初始化失败:', e)
    ElMessage.error('编辑器加载失败')
  } finally {
    loading.value = false
  }

  // 启动 30 秒自动保存
  autoSaveTimer = setInterval(() => {
    autoSave()
  }, 30000)
}

function goBack() {
  // 返回云文档列表
  window.close()
}

async function saveTitle() {
  const id = Number(route.params.id)
  if (!id || !docTitle.value) return
  try {
    await updateDocument({ id, title: docTitle.value })
    saveStatus.value = '已保存'
  } catch (e) {
    ElMessage.error('保存标题失败')
  }
}

async function handleSave() {
  saveStatus.value = '保存中...'
  const id = Number(route.params.id)
  try {
    // 获取 Univer 文档快照 JSON
    let snapshot: any = null
    if (docType.value === 2) {
      // 表格：获取活跃工作簿的快照
      const workbook = univerAPI.getActiveWorkbook()
      if (workbook) {
        snapshot = workbook.getSnapshot()
      }
    } else {
      // 文档：获取活跃文档的快照
      const doc = univerAPI.getActiveDocument()
      if (doc) {
        snapshot = doc.getSnapshot()
      }
    }

    if (snapshot) {
      const contentJson = JSON.stringify(snapshot)
      await saveDocContent(id, contentJson)
    }
    await updateDocument({ id, title: docTitle.value })
    saveStatus.value = '已保存'
    ElMessage.success('保存成功')
  } catch (e) {
    saveStatus.value = '保存失败'
    ElMessage.error('保存失败')
    console.error('保存错误:', e)
  }
}

/** 自动保存（静默，不弹消息） */
async function autoSave() {
  if (!univerAPI) return
  const id = Number(route.params.id)
  if (!id) return
  try {
    let snapshot: any = null
    if (docType.value === 2) {
      const workbook = univerAPI.getActiveWorkbook()
      if (workbook) {
        snapshot = workbook.getSnapshot()
      }
    } else {
      const doc = univerAPI.getActiveDocument()
      if (doc) {
        snapshot = doc.getSnapshot()
      }
    }
    if (snapshot) {
      saveStatus.value = '自动保存中...'
      const contentJson = JSON.stringify(snapshot)
      await saveDocContent(id, contentJson)
      saveStatus.value = '已自动保存'
    }
  } catch (e) {
    saveStatus.value = '自动保存失败'
    console.error('自动保存错误:', e)
  }
}

onBeforeUnmount(() => {
  // 清除自动保存定时器
  if (autoSaveTimer) {
    clearInterval(autoSaveTimer)
    autoSaveTimer = null
  }
  // Univer 会自行清理
  univerAPI = null
})
</script>

<style lang="scss" scoped>
.doc-editor-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #fff;
}

.editor-header {
  height: 52px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  border-bottom: 1px solid #e8e9eb;
  flex-shrink: 0;

  .header-left {
    display: flex;
    align-items: center;
    gap: 10px;

    .back-btn {
      font-size: 18px;
      color: #666;
    }

    .file-icon {
      width: 28px;
      height: 28px;
      border-radius: 5px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 13px;
      font-weight: 700;
      color: #fff;
      flex-shrink: 0;

      &.word { background: #4b8df8; }
      &.excel { background: #34a853; }
      &.ppt { background: #e8710a; }
    }

    .title-input {
      width: 300px;

      :deep(.el-input__wrapper) {
        box-shadow: none;
        padding: 0 8px;
      }

      :deep(.el-input__inner) {
        font-size: 15px;
        font-weight: 500;
      }

      &:hover :deep(.el-input__wrapper) {
        box-shadow: 0 0 0 1px var(--el-border-color) inset;
      }
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 12px;

    .save-status {
      font-size: 12px;
      color: #999;
    }
  }
}

.editor-container {
  flex: 1;
  overflow: hidden;
}
</style>

<style lang="scss">
/* 暗黑模式 */
html.dark .doc-editor-page {
  background: #141414;
}

html.dark .editor-header {
  border-bottom-color: #333;
}
</style>
