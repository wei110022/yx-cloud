<template>
  <div class="launch-page">
    <!-- 左侧分类树 -->
    <div class="category-tree-panel">
      <div class="tree-header">
        <el-input
          v-model="treeFilterText"
          placeholder="搜索分类"
          :prefix-icon="Search"
          clearable
          size="small"
        />
      </div>
      <div class="tree-body">
        <el-tree
          ref="treeRef"
          :data="treeData"
          :props="treeProps"
          node-key="id"
          :expand-on-click-node="false"
          :highlight-current="true"
          :default-expand-all="true"
          :filter-node-method="filterTreeNode"
          @node-click="handleNodeClick"
        >
          <template #default="{ node, data }">
            <span class="tree-node-label">
              <span class="node-name">{{ node.label }}</span>
              <span class="node-count">({{ getNodeProcessCount(data) }})</span>
            </span>
          </template>
        </el-tree>
      </div>
    </div>

    <!-- 右侧流程卡片区 -->
    <div class="process-panel">
      <!-- 顶部栏 -->
      <div class="panel-header">
        <div class="header-left">
          <h3 class="panel-title">{{ currentNodeName }}</h3>
          <span class="panel-count">{{ displayProcesses.length }} 个流程</span>
        </div>
        <div class="header-right">
          <el-input
            v-model="processSearchText"
            placeholder="搜索流程名称"
            :prefix-icon="Search"
            clearable
            size="small"
            class="process-search"
          />
        </div>
      </div>

      <!-- 卡片列表 -->
      <div class="panel-body">
        <div v-if="displayProcesses.length > 0" class="process-grid">
          <div
            v-for="proc in displayProcesses"
            :key="proc.key"
            class="process-card"
            @click="handleLaunch(proc)"
          >
            <div class="card-icon" :style="{ background: getIconColor(proc.categoryId) }">
              <el-icon :size="22" color="#fff"><Document /></el-icon>
            </div>
            <div class="card-info">
              <span class="card-name" :title="proc.name">{{ proc.name }}</span>
              <span class="card-desc">{{ proc.categoryName || '未分类' }}</span>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无可用流程" :image-size="80" />
      </div>
    </div>

    <!-- 启动表单对话框 -->
    <LaunchFormDialog
      v-model="dialogVisible"
      :process="selectedProcess"
      @submit="handleSubmit"
      @save-draft="handleSaveDraft"
    />
  </div>
</template>

<script setup lang="ts">
import { Document, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { ElTree } from 'element-plus'
import { getCategoryTree } from '@/api/flowable/category'
import { listDefinition } from '@/api/flowable/definition'
import { startInstance } from '@/api/flowable/instance'
import { saveFormData } from '@/api/form/data'
import useUserStore from '@/store/modules/user'
import LaunchFormDialog from './components/LaunchFormDialog.vue'

// ---- refs ----
const treeRef = ref<InstanceType<typeof ElTree>>()
const treeFilterText = ref('')
const processSearchText = ref('')
const selectedProcess = ref<any>(null)
const dialogVisible = ref(false)
const userStore = useUserStore()

/** 当前选中的树节点（null 表示"全部"） */
const currentNode = ref<any>(null)

/** 分类树原始数据 */
const categoryTree = ref<any[]>([])
/** 已激活流程定义列表 */
const allDefinitions = ref<any[]>([])

// ---- el-tree 配置 ----
const treeProps = {
  label: 'categoryName',
  children: 'children'
}

/** 构造树数据：顶部加一个"全部"虚拟根节点 */
const treeData = computed(() => {
  return [
    { id: '__all__', categoryName: '全部', children: categoryTree.value }
  ]
})

// ---- 初始化 ----
onMounted(async () => {
  try {
    const [catRes, defRes] = await Promise.all([
      getCategoryTree(),
      listDefinition({ pageNum: 1, pageSize: 999 })
    ])
    categoryTree.value = catRes.data || []
    allDefinitions.value = (defRes.rows || []).filter((d: any) => !d.suspended)
  } catch (e) {
    console.error('加载流程分类或定义失败', e)
  }

  // 默认选中"全部"
  nextTick(() => {
    treeRef.value?.setCurrentKey('__all__')
  })
})

// ---- 树过滤 ----
watch(treeFilterText, (val) => {
  treeRef.value?.filter(val)
})

const filterTreeNode = (value: string, data: any) => {
  if (!value) return true
  return data.categoryName?.toLowerCase().includes(value.toLowerCase())
}

// ---- 树节点点击 ----
const handleNodeClick = (data: any) => {
  currentNode.value = data
}

/** 当前选中节点名称 */
const currentNodeName = computed(() => {
  return currentNode.value?.categoryName || '全部'
})

// ---- 收集节点及其所有子节点的 id 集合 ----
const collectIds = (node: any): Set<string> => {
  const ids = new Set<string>()
  if (node.id && node.id !== '__all__') {
    ids.add(String(node.id))
  }
  if (node.children && node.children.length > 0) {
    node.children.forEach((child: any) => {
      collectIds(child).forEach((id) => ids.add(id))
    })
  }
  return ids
}

/** 获取某个树节点（含子节点）下的流程数量 */
const getNodeProcessCount = (node: any): number => {
  if (!node.id || node.id === '__all__') return allDefinitions.value.length
  const ids = collectIds(node)
  return allDefinitions.value.filter((d: any) => d.categoryId && ids.has(String(d.categoryId))).length
}

/** 右侧展示的流程列表 */
const displayProcesses = computed(() => {
  let list: any[]

  if (!currentNode.value || currentNode.value.id === '__all__') {
    // "全部"
    list = allDefinitions.value
  } else {
    // 收集当前节点及子节点的所有 categoryId
    const ids = collectIds(currentNode.value)
    list = allDefinitions.value.filter((d: any) => d.categoryId && ids.has(String(d.categoryId)))
  }

  // 流程名称搜索
  if (processSearchText.value) {
    const keyword = processSearchText.value.toLowerCase()
    list = list.filter((p: any) =>
      p.name?.toLowerCase().includes(keyword) || p.key?.toLowerCase().includes(keyword)
    )
  }

  return list
})

// ---- 图标颜色 ----
const iconColors = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#00BCD4', '#9C27B0', '#FF5722', '#795548']
const getIconColor = (categoryId: any): string => {
  if (!categoryId) return '#909399'
  // 用字符串 hashCode 取模，避免 Number() 转雪花 ID 精度丢失
  const hash = String(categoryId).split('').reduce((acc, ch) => acc * 31 + ch.charCodeAt(0), 0)
  return iconColors[Math.abs(hash) % iconColors.length]
}

// ---- 发起流程 ----
const handleLaunch = (process: any) => {
  selectedProcess.value = process
  dialogVisible.value = true
}

const handleSubmit = async (payload: any) => {
  try {
    await startInstance({
      processDefinitionKey: payload.processKey || selectedProcess.value?.key,
      formDefinitionId: payload.formDefinitionId,
      formData: payload.formData,
      detailData: payload.detailData,
      submitUser: userStore.name
    })
    ElMessage.success('流程发起成功')
    dialogVisible.value = false
  } catch (e: any) {
    ElMessage.error('流程发起失败：' + (e.message || '未知错误'))
  }
}

const handleSaveDraft = async (payload: any) => {
  try {
    await saveFormData({
      processDefinitionKey: payload.processKey || selectedProcess.value?.key,
      formDefinitionId: payload.formDefinitionId,
      formData: payload.formData,
      detailData: payload.detailData,
      submitUser: userStore.name,
      deptId: userStore.deptId,
      deptName: userStore.deptName,
      status: 'draft'
    })
    ElMessage.success('草稿保存成功')
  } catch (e: any) {
    ElMessage.error('草稿保存失败：' + (e.message || '未知错误'))
  }
}
</script>

<style scoped>
.launch-page {
  display: flex;
  height: calc(100vh - 120px);
  background: var(--el-fill-color-lighter);
  gap: 12px;
  padding: 12px;
}

/* ===== 左侧分类树 ===== */
.category-tree-panel {
  width: 240px;
  flex-shrink: 0;
  background: var(--el-bg-color);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tree-header {
  padding: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.tree-body {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

/* 树节点样式 */
.tree-node-label {
  display: inline-flex;
  align-items: center;
}

.node-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
}

.node-count {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  margin-left: 4px;
}

/* 选中节点的计数样式 */
:deep(.el-tree-node.is-current > .el-tree-node__content .node-count) {
  color: var(--el-color-primary);
}

/* ===== 右侧流程卡片区 ===== */
.process-panel {
  flex: 1;
  background: var(--el-bg-color);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.panel-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.panel-count {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.process-search {
  width: 220px;
}

.panel-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
}

/* 流程卡片网格 */
.process-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px;
}

.process-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.process-card:hover {
  border-color: var(--el-color-primary);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.card-icon {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.card-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.card-name {
  font-size: 14px;
  color: var(--el-text-color-primary);
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ===== 响应式 ===== */
@media (max-width: 768px) {
  .category-tree-panel {
    display: none;
  }
  .launch-page {
    padding: 8px;
    gap: 8px;
  }
  .process-grid {
    grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  }
}

/* ===== 暗黑模式 ===== */
html.dark .process-card:hover {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.3);
}
</style>
