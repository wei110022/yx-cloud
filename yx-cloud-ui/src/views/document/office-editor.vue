<template>
  <div class="office-editor-page">
    <!-- 顶部栏 -->
    <header class="editor-header">
      <div class="header-left">
        <el-button link @click="goBack" class="back-btn">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <div class="file-icon" :class="docTypeClass">{{ docTypeIcon }}</div>
        <span class="doc-title">{{ docTitle }}</span>
      </div>
      <div class="header-right">
        <span class="save-status">{{ saveStatus }}</span>
      </div>
    </header>

    <!-- OnlyOffice 编辑器容器 -->
    <div id="onlyoffice-container" class="editor-container" v-loading="loading"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import useSettingsStore from '@/store/modules/settings'
import { getDocument } from '@/api/document/index'
import request from '@/utils/request'

const route = useRoute()
const loading = ref(true)
const docTitle = ref('未命名文档')
const saveStatus = ref('就绪')
const docType = ref(1)

// OnlyOffice Document Server 地址
// 优先读环境变量 VITE_ONLYOFFICE_URL；未配置时回退到当前站点 origin（适用于反向代理同源部署）
// 开发：http://localhost；生产：填公网可访问的 OnlyOffice 地址（与主站协议一致，HTTPS 站点必须用 HTTPS）
const ONLYOFFICE_URL = (import.meta.env.VITE_ONLYOFFICE_URL as string) || window.location.origin

const docTypeClass = computed(() => {
  const map: Record<number, string> = { 1: 'word', 2: 'excel', 3: 'ppt' }
  return map[docType.value] || 'word'
})

const docTypeIcon = computed(() => {
  const map: Record<number, string> = { 1: 'W', 2: 'S', 3: 'P' }
  return map[docType.value] || 'W'
})

/** docType 对应的 OnlyOffice documentType */
function getDocumentType(type: number): string {
  const map: Record<number, string> = { 1: 'word', 2: 'cell', 3: 'slide' }
  return map[type] || 'word'
}

/** docType 对应的文件扩展名 */
function getFileExt(type: number): string {
  const map: Record<number, string> = { 1: 'docx', 2: 'xlsx', 3: 'pptx' }
  return map[type] || 'docx'
}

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

  // 初始化 OnlyOffice 编辑器
  await initOnlyOffice(id)
})

async function initOnlyOffice(docId: number) {
  loading.value = true

  // 动态加载 OnlyOffice API 脚本
  try {
    await loadScript(`${ONLYOFFICE_URL}/web-apps/apps/api/documents/api.js`)
  } catch (e) {
    ElMessage.error('OnlyOffice 服务连接失败，请确认 Document Server 已启动')
    loading.value = false
    return
  }

  // 从后端获取签名后的 OnlyOffice 配置
  try {
    const res: any = await request({
      url: `/document/document/onlyoffice-config/${docId}`,
      method: 'get'
    })
    const config = res.data || res

    // @ts-ignore
    new window.DocsAPI.DocEditor('onlyoffice-container', config)
    saveStatus.value = '编辑中'
  } catch (e) {
    console.error('OnlyOffice 初始化失败:', e)
    ElMessage.error('编辑器初始化失败')
  } finally {
    loading.value = false
  }
}

/** 动态加载外部脚本 */
function loadScript(src: string): Promise<void> {
  return new Promise((resolve, reject) => {
    // 如果已加载则直接返回
    if ((window as any).DocsAPI) {
      resolve()
      return
    }
    const script = document.createElement('script')
    script.src = src
    script.onload = () => resolve()
    script.onerror = () => reject(new Error(`Failed to load script: ${src}`))
    document.head.appendChild(script)
  })
}

function goBack() {
  window.close()
}

onBeforeUnmount(() => {
  // OnlyOffice 编辑器会自行清理
})
</script>

<style lang="scss" scoped>
.office-editor-page {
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

    .doc-title {
      font-size: 15px;
      font-weight: 500;
      color: var(--el-text-color-primary);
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
html.dark .office-editor-page {
  background: #141414;
}

html.dark .editor-header {
  border-bottom-color: #333;
}
</style>
