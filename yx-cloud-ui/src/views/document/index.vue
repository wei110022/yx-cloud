<template>
  <div class="cloud-doc">
    <!-- 左侧导航 -->
    <aside class="doc-sidebar">
      <el-button type="primary" class="new-btn" @click="showNewDialog = true">
        <el-icon><Plus /></el-icon>
        新建
      </el-button>

      <!-- 快捷导航 -->
      <div class="nav-section">
        <div
          v-for="item in quickLinks"
          :key="item.key"
          class="nav-item"
          :class="{ active: currentView === item.key }"
          @click="switchView(item.key)"
        >
          <svg-icon :icon-class="item.icon" class="nav-icon" />
          <span>{{ item.label }}</span>
        </div>
      </div>

      <el-divider />

      <!-- 文件夹树 -->
      <div class="folder-section">
        <div
          v-for="folder in folderTree"
          :key="folder.key"
          class="folder-group"
        >
          <div class="folder-item" @click="toggleFolder(folder.key)" @contextmenu.prevent="handleFolderContextMenu($event, folder.key, folder.label)">
            <el-icon class="folder-arrow" :class="{ expanded: expandedFolders.has(folder.key) }">
              <ArrowRight />
            </el-icon>
            <svg-icon :icon-class="folder.icon" class="nav-icon" />
            <span>{{ folder.label }}</span>
          </div>
          <div v-show="expandedFolders.has(folder.key)" class="sub-items">
            <div
              v-for="child in folder.children"
              :key="child.key"
              class="sub-item"
              @click="openFolder(child)"
              @contextmenu.prevent="handleFolderContextMenu($event, child.key, child.label)"
            >
              <span class="sub-icon">{{ child.emoji }}</span>
              <span>{{ child.label }}</span>
            </div>
          </div>
        </div>
      </div>

      <el-divider />

      <!-- 回收站 -->
      <div class="nav-item" :class="{ active: currentView === 'trash' }" @click="switchView('trash')">
        <svg-icon icon-class="delete" class="nav-icon" />
        <span>回收站</span>
      </div>

      <!-- 存储信息 -->
      <div class="storage-info">
        <span class="storage-text">已用 2.3 GB / 10 GB</span>
        <el-progress :percentage="23" :show-text="false" :stroke-width="4" />
      </div>
    </aside>

    <!-- 主内容区 -->
    <main class="doc-main">
      <!-- 页面标题 -->
      <div class="page-header">
        <h2 class="page-title">{{ viewTitle }}</h2>
        <el-input
          v-model="searchKeyword"
          placeholder="搜索文档..."
          :prefix-icon="Search"
          clearable
          size="small"
          class="search-input"
          @keyup.enter="handleSearch"
          @clear="handleSearchClear"
        />
        <el-button :icon="Refresh" circle size="small" @click="handleRefresh" />
      </div>

      <!-- 类型筛选 -->
      <div class="filter-bar">
        <el-button
          v-for="filter in typeFilters"
          :key="filter.value"
          :type="currentFilter === filter.value ? 'primary' : ''"
          :plain="currentFilter !== filter.value"
          size="small"
          @click="currentFilter = filter.value"
        >
          {{ filter.label }}
        </el-button>
      </div>

      <!-- 列表头部 -->
      <div class="list-header">
        <el-checkbox
          v-model="selectAll"
          :indeterminate="isIndeterminate"
          @change="handleSelectAll"
        />
        <span class="col-name">文档名称</span>
        <span class="col-location">文件位置</span>
        <span class="col-collab">协作者</span>
        <span class="col-creator">创建者</span>
        <span class="col-time">最近修改</span>
        <span class="col-size">大小</span>
        <span class="col-action"></span>
      </div>

      <!-- 文档列表 - 按时间分组 -->
      <div class="doc-list" v-loading="loading">
        <template v-for="group in filteredGroups" :key="group.label">
          <div v-if="group.docs.length > 0" class="group-section">
            <div class="group-title">{{ group.label }}</div>
            <div
              v-for="doc in group.docs"
              :key="doc.id"
              class="doc-row"
              :class="{ selected: selectedIds.has(doc.id) }"
              @click="handleRowClick(doc)"
              @dblclick="openEditor(doc.id)"
              @contextmenu.prevent="handleContextMenu($event, doc)"
            >
              <el-checkbox
                :model-value="selectedIds.has(doc.id)"
                @change="toggleSelect(doc.id)"
                @click.stop
              />
              <div class="doc-name">
                <div class="file-icon" :class="doc.docType">
                  {{ fileIconText(doc.docType) }}
                </div>
                <span class="title-text" :title="doc.title">{{ doc.title }}</span>
              </div>
              <span class="col-location doc-location">{{ doc.location }}</span>
              <div class="col-collab collab-cell">
                <div
                  v-for="(avatar, idx) in doc.collaborators"
                  :key="idx"
                  class="mini-avatar"
                  :style="{ background: avatarColors[idx % avatarColors.length] }"
                >
                  {{ avatar }}
                </div>
              </div>
              <span class="col-creator doc-meta">{{ doc.creator }}</span>
              <span class="col-time doc-meta">{{ doc.time }}</span>
              <span class="col-size doc-meta">{{ doc.size }}</span>
              <div class="col-action action-cell">
                <el-button link @click.stop="handleShare(doc)" class="act-btn">
                  <svg-icon icon-class="share" />
                </el-button>
                <el-dropdown trigger="click" @command="(cmd: string) => handleCommand(cmd, doc)">
                  <el-button link @click.stop class="act-btn">
                    <el-icon><MoreFilled /></el-icon>
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="open">打开</el-dropdown-item>
                      <el-dropdown-item command="share">分享</el-dropdown-item>
                      <el-dropdown-item command="star">添加收藏</el-dropdown-item>
                      <el-dropdown-item divided command="rename">重命名</el-dropdown-item>
                      <el-dropdown-item command="copy">复制</el-dropdown-item>
                      <el-dropdown-item command="move">移动到...</el-dropdown-item>
                      <el-dropdown-item divided command="delete" class="danger-item">删除</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </div>
          </div>
        </template>
      </div>

      <!-- 批量操作栏 -->
      <transition name="slide-up">
        <div v-if="selectedIds.size > 0" class="batch-bar">
          <span class="batch-info">已选 {{ selectedIds.size }} 项</span>
          <el-button size="small" @click="handleBatchShare">分享</el-button>
          <el-button size="small" @click="handleBatchMove">移动</el-button>
          <el-button size="small" @click="handleBatchDownload">下载</el-button>
          <el-button size="small" type="danger" plain @click="handleBatchDelete">删除</el-button>
          <el-button link class="batch-cancel" @click="clearSelection">取消选择</el-button>
        </div>
      </transition>
    </main>

    <!-- 新建文档弹窗 -->
    <el-dialog v-model="showNewDialog" title="新建文档" width="400px" :append-to-body="true">
      <div class="new-doc-types">
        <div class="type-item" @click="createDoc('word')">
          <div class="t-icon word">W</div>
          <div class="t-info">
            <div class="t-label">文字文档</div>
            <div class="t-desc">在线富文本编辑</div>
          </div>
        </div>
        <div class="type-item" @click="createDoc('excel')">
          <div class="t-icon excel">S</div>
          <div class="t-info">
            <div class="t-label">电子表格</div>
            <div class="t-desc">在线表格、公式计算</div>
          </div>
        </div>
        <div class="type-item" @click="createDoc('ppt')">
          <div class="t-icon ppt">P</div>
          <div class="t-info">
            <div class="t-label">演示文稿</div>
            <div class="t-desc">幻灯片展示</div>
          </div>
        </div>
        <div class="type-item" @click="createDoc('folder')">
          <div class="t-icon folder">
            <el-icon><FolderAdd /></el-icon>
          </div>
          <div class="t-info">
            <div class="t-label">新建文件夹</div>
            <div class="t-desc">分类整理文档</div>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 右键菜单 -->
    <div
      v-show="contextMenu.visible"
      class="context-menu"
      :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }"
    >
      <div class="menu-item" @click="handleCommand('open', contextMenu.doc)">打开</div>
      <div class="menu-item" @click="handleCommand('share', contextMenu.doc)">分享</div>
      <div class="menu-item" @click="handleCommand('star', contextMenu.doc)">添加收藏</div>
      <div class="menu-divider"></div>
      <div class="menu-item" @click="handleCommand('rename', contextMenu.doc)">重命名</div>
      <div class="menu-item" @click="handleCommand('copy', contextMenu.doc)">复制</div>
      <div class="menu-item" @click="handleCommand('move', contextMenu.doc)">移动到...</div>
      <div class="menu-divider"></div>
      <div class="menu-item danger" @click="handleCommand('delete', contextMenu.doc)">删除</div>
    </div>

    <!-- 移动到文件夹弹窗 -->
    <el-dialog v-model="showMoveDialog" title="移动到文件夹" width="400px" :append-to-body="true">
      <el-tree
        :data="moveFolderTreeData"
        :props="{ label: 'label', children: 'children' }"
        node-key="id"
        highlight-current
        default-expand-all
        @node-click="handleMoveFolderClick"
      >
        <template #default="{ node, data }">
          <span class="move-tree-node">
            <el-icon><FolderAdd /></el-icon>
            <span>{{ data.label }}</span>
          </span>
        </template>
      </el-tree>
      <template #footer>
        <el-button @click="showMoveDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmMove">确定移动</el-button>
      </template>
    </el-dialog>

    <!-- 分享弹窗 -->
    <el-dialog v-model="showShareDialog" title="分享文档" width="680px" :append-to-body="true">
      <div class="share-dialog-body">
        <!-- 选人区域 -->
        <div class="share-picker">
          <div class="picker-left">
            <div class="picker-title">部门</div>
            <el-tree
              :data="deptTree"
              :props="{ label: 'label', children: 'children' }"
              node-key="id"
              highlight-current
              default-expand-all
              @node-click="handleDeptClick"
              class="dept-tree"
            />
          </div>
          <div class="picker-right">
            <div class="picker-title">用户</div>
            <div class="user-list" v-loading="userSearchLoading">
              <div
                v-for="user in userOptions"
                :key="user.userId"
                class="user-item"
                :class="{ selected: shareSelectedUsers.some(u => u.userId === user.userId) }"
                @click="toggleUserSelect(user)"
              >
                <div class="user-avatar">{{ (user.nickName || '').charAt(0) }}</div>
                <div class="user-info">
                  <div class="user-name">{{ user.nickName }}</div>
                  <div class="user-dept">{{ user.deptName || '' }}</div>
                </div>
                <el-icon v-if="shareSelectedUsers.some(u => u.userId === user.userId)" class="check-icon"><Check /></el-icon>
              </div>
              <div v-if="userOptions.length === 0 && !userSearchLoading" class="user-empty">暂无用户</div>
            </div>
          </div>
        </div>
        <!-- 已选用户 -->
        <div v-if="shareSelectedUsers.length > 0" class="selected-users">
          <div class="picker-title">已选（{{ shareSelectedUsers.length }}人）</div>
          <div class="selected-tags">
            <el-tag
              v-for="user in shareSelectedUsers"
              :key="user.userId"
              closable
              size="default"
              @close="removeSelectedUser(user.userId)"
            >
              {{ user.nickName }}
            </el-tag>
          </div>
        </div>
        <!-- 权限选择 -->
        <div class="share-perm-row">
          <span>权限：</span>
          <el-radio-group v-model="shareForm.permission">
            <el-radio :value="1">只读</el-radio>
            <el-radio :value="2">可编辑</el-radio>
          </el-radio-group>
        </div>
      </div>
      <el-divider />
      <!-- 已有分享列表 -->
      <div class="share-list">
        <div class="picker-title">已分享给</div>
        <div v-if="shareList.length === 0" class="share-empty">暂无分享记录</div>
        <div v-for="item in shareList" :key="item.id" class="share-item">
          <span class="share-user">{{ item.userName }}</span>
          <span class="share-perm">{{ item.permission === 1 ? '只读' : '可编辑' }}</span>
          <el-button link type="danger" size="small" @click="handleDeleteShare(item.id!)">移除</el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="showShareDialog = false">取消</el-button>
        <el-button type="primary" @click="handleAddShare" :disabled="shareSelectedUsers.length === 0">确定分享</el-button>
      </template>
    </el-dialog>

    <!-- 新建文件夹弹窗 -->
    <el-dialog v-model="showCreateFolderDialog" title="新建文件夹" width="440px" :append-to-body="true">
      <el-form label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="newFolderName" placeholder="请输入文件夹名称" maxlength="50" />
        </el-form-item>
        <el-form-item label="位置">
          <div class="create-folder-tree">
            <el-tree
              :data="createFolderTreeData"
              :props="{ label: 'label', children: 'children' }"
              node-key="id"
              highlight-current
              default-expand-all
              :current-node-key="newFolderParentId"
              @node-click="handleCreateFolderNodeClick"
            >
              <template #default="{ data }">
                <span class="move-tree-node">
                  <el-icon><FolderAdd /></el-icon>
                  <span>{{ data.label }}</span>
                </span>
              </template>
            </el-tree>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateFolderDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmCreateFolder">确定</el-button>
      </template>
    </el-dialog>

    <!-- 文件夹右键菜单 -->
    <div
      v-show="folderContextMenu.visible"
      class="context-menu"
      :style="{ left: folderContextMenu.x + 'px', top: folderContextMenu.y + 'px' }"
    >
      <template v-if="!folderContextMenu.isSystem">
        <div class="menu-item" @click="handleRenameFolder">重命名</div>
        <div class="menu-item danger" @click="handleDeleteFolder">删除</div>
      </template>
      <template v-else>
        <div class="menu-item disabled">系统文件夹不可编辑</div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch, nextTick } from 'vue'
import { Plus, ArrowRight, Refresh, MoreFilled, FolderAdd, Search, Check } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import useSettingsStore from '@/store/modules/settings'
import { getRecentDocuments, getStarredDocuments, getTrashDocuments, getSharedDocuments, listDocument, getFolderTree, addDocument, addFolder, updateFolder, deleteFolder, deleteDocument, toggleStar, updateDocument, getSharesByDocument, addShare, deleteShare, batchDownloadDocuments } from '@/api/document/index'
import type { DocDocument, DocFolder, DocShare } from '@/api/document/index'
import { listUser, deptTreeSelect } from '@/api/system/user'

// 同步暗黑模式（新窗口打开时需要手动同步）
onMounted(() => {
  const settingsStore = useSettingsStore()
  if (settingsStore.isDark) {
    document.documentElement.classList.add('dark')
  } else {
    document.documentElement.classList.remove('dark')
  }
  // 加载数据
  loadFolderTree()
  loadDocuments()
})

// ==================== 类型定义 ====================

/** 视图中使用的文档展示对象 */
interface ViewDoc {
  id: number
  title: string
  docType: 'word' | 'excel' | 'ppt'
  location: string
  collaborators: string[]
  creator: string
  time: string
  size: string
}

interface DocGroup {
  label: string
  docs: ViewDoc[]
}

// ==================== 数据转换工具 ====================

/** docType 数字转字符串 */
function docTypeToStr(type: number): 'word' | 'excel' | 'ppt' {
  const map: Record<number, 'word' | 'excel' | 'ppt'> = { 1: 'word', 2: 'excel', 3: 'ppt' }
  return map[type] || 'word'
}

/** docType 字符串转数字 */
function docTypeToNum(type: string): number {
  const map: Record<string, number> = { word: 1, excel: 2, ppt: 3 }
  return map[type] || 1
}

/** 文件大小格式化 */
function formatFileSize(bytes: number): string {
  if (bytes === 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(1024))
  return (bytes / Math.pow(1024, i)).toFixed(i > 0 ? 1 : 0) + ' ' + units[i]
}

/** 格式化时间为展示文本 */
function formatTime(dateStr: string): string {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const yesterday = new Date(today.getTime() - 86400000)
  const docDay = new Date(date.getFullYear(), date.getMonth(), date.getDate())

  if (docDay.getTime() === today.getTime()) {
    return `今天 ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
  }
  if (docDay.getTime() === yesterday.getTime()) {
    return `昨天 ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
  }
  // 本周内显示周几
  const diffDays = Math.floor((today.getTime() - docDay.getTime()) / 86400000)
  if (diffDays < 7) {
    const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
    return `${weekDays[date.getDay()]} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
  }
  // 更早
  return `${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`
}

/** 根据 updateTime 判断时间分组标签 */
function getTimeGroup(dateStr: string): string {
  if (!dateStr) return '更早'
  const date = new Date(dateStr)
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const yesterday = new Date(today.getTime() - 86400000)
  const weekAgo = new Date(today.getTime() - 6 * 86400000)
  const docDay = new Date(date.getFullYear(), date.getMonth(), date.getDate())

  if (docDay.getTime() === today.getTime()) return '今天'
  if (docDay.getTime() === yesterday.getTime()) return '昨天'
  if (docDay.getTime() >= weekAgo.getTime()) return '7天内'
  return '更早'
}

/** 将 API 返回的 DocDocument 转为视图对象 */
function toViewDoc(doc: DocDocument, folderMap: Map<number, string>): ViewDoc {
  return {
    id: doc.id,
    title: doc.title,
    docType: docTypeToStr(doc.docType),
    location: folderMap.get(doc.folderId) || '云文档',
    collaborators: [],
    creator: doc.creatorName || '',
    time: formatTime(doc.updateTime),
    size: formatFileSize(doc.fileSize || 0),
  }
}

/** 将文档列表按时间分组 */
function groupDocsByTime(docs: ViewDoc[], rawDocs: DocDocument[]): DocGroup[] {
  const groupOrder = ['今天', '昨天', '7天内', '更早']
  const groupMap = new Map<string, ViewDoc[]>()
  groupOrder.forEach(label => groupMap.set(label, []))

  rawDocs.forEach((raw, idx) => {
    const label = getTimeGroup(raw.updateTime)
    const group = groupMap.get(label)
    if (group && docs[idx]) {
      group.push(docs[idx])
    }
  })

  return groupOrder
    .map(label => ({ label, docs: groupMap.get(label) || [] }))
    .filter(g => g.docs.length > 0)
}

// ==================== 侧边栏数据 ====================

const quickLinks = [
  { key: 'recent', icon: 'time-range', label: '最近' },
  { key: 'starred', icon: 'star', label: '收藏' },
  { key: 'shared', icon: 'peoples', label: '共享' },
]

/** 文件夹树 - 从 API 加载 */
const folderTree = ref<Array<{
  key: string
  icon: string
  label: string
  children: Array<{ key: string; emoji: string; label: string }>
}>>([])

/** 文件夹 ID -> 名称 的映射 */
const folderNameMap = ref<Map<number, string>>(new Map())

/** 从扁平文件夹列表构建树结构 */
function buildFolderTree(folders: DocFolder[]) {
  const map = new Map<number, DocFolder>()
  folders.forEach(f => map.set(f.id, f))

  // 找出顶级文件夹 (parentId === 0 或无父节点)
  const roots = folders.filter(f => f.parentId === 0 || !map.has(f.parentId))
  const children = folders.filter(f => f.parentId !== 0 && map.has(f.parentId))

  // 构建名称映射
  const nameMap = new Map<number, string>()
  folders.forEach(f => nameMap.set(f.id, f.name))
  folderNameMap.value = nameMap

  const emojiPool = ['📄', '📊', '📝', '💡', '📖', '🎓', '🎯', '💻', '📢', '📅']
  const rootIcons = ['documentation', 'education', 'tree', 'dict']

  // 转换为视图结构
  folderTree.value = roots.map((root, idx) => {
    const childFolders = children.filter(c => c.parentId === root.id)
    return {
      key: `folder-${root.id}`,
      icon: rootIcons[idx % rootIcons.length],
      label: root.name,
      children: childFolders.map((child, cIdx) => ({
        key: `folder-${child.id}`,
        emoji: emojiPool[cIdx % emojiPool.length],
        label: child.name,
      }))
    }
  })
}

// ==================== 状态 ====================

const loading = ref(false)
const currentView = ref('recent')
const currentFilter = ref('all')
const searchKeyword = ref('')
const currentFolderId = ref<number | null>(null)
const currentFolderIds = ref<number[]>([])
const showNewDialog = ref(false)
const selectedIds = reactive(new Set<number>())
const expandedFolders = reactive(new Set<string>())

/** 原始 API 返回的文档列表 */
const rawDocuments = ref<DocDocument[]>([])
/** 转换后的分组文档列表 */
const docGroups = ref<DocGroup[]>([])

const typeFilters = [
  { label: '全部', value: 'all' },
  { label: '文档', value: 'word' },
  { label: '表格', value: 'excel' },
  { label: '演示', value: 'ppt' },
]

const avatarColors = ['#4e8af9', '#34a853', '#e8710a', '#af52de', '#e85d5d']

const contextMenu = reactive({
  visible: false,
  x: 0,
  y: 0,
  doc: null as ViewDoc | null,
})

// ==================== 计算属性 ====================

const viewTitle = computed(() => {
  const titles: Record<string, string> = {
    recent: '最近',
    starred: '收藏',
    shared: '共享',
    trash: '回收站',
  }
  if (currentView.value === 'folder' && currentFolderId.value) {
    return folderNameMap.value.get(currentFolderId.value) || '文件夹'
  }
  return titles[currentView.value] || '最近'
})

const filteredGroups = computed(() => {
  return docGroups.value.map(group => ({
    label: group.label,
    docs: currentFilter.value === 'all'
      ? group.docs
      : group.docs.filter(d => d.docType === currentFilter.value)
  }))
})

const allVisibleIds = computed(() => {
  const ids: number[] = []
  filteredGroups.value.forEach(g => g.docs.forEach(d => ids.push(d.id)))
  return ids
})

const selectAll = computed({
  get: () => allVisibleIds.value.length > 0 && allVisibleIds.value.every(id => selectedIds.has(id)),
  set: () => {} // handled by handleSelectAll
})

const isIndeterminate = computed(() => {
  const count = allVisibleIds.value.filter(id => selectedIds.has(id)).length
  return count > 0 && count < allVisibleIds.value.length
})

// ==================== 数据加载方法 ====================

/** 加载文件夹树 */
async function loadFolderTree() {
  try {
    const res = await getFolderTree()
    const folders: DocFolder[] = res.data || []
    buildFolderTree(folders)
    // 默认展开第一个文件夹
    if (folderTree.value.length > 0) {
      expandedFolders.add(folderTree.value[0].key)
    }
  } catch (e) {
    ElMessage.error('加载文件夹失败')
  }
}

/** 加载文档列表（根据当前视图） */
async function loadDocuments() {
  loading.value = true
  try {
    let res: any
    switch (currentView.value) {
      case 'recent':
        res = await getRecentDocuments()
        break
      case 'starred':
        res = await getStarredDocuments()
        break
      case 'shared':
        res = await getSharedDocuments()
        break
      case 'trash':
        res = await getTrashDocuments()
        break
      case 'folder':
        if (currentFolderIds.value.length === 1) {
          res = await listDocument({ folderId: currentFolderIds.value[0] })
        } else {
          // 多个子文件夹，加载全部再前端过滤
          res = await listDocument({})
          const allDocs: DocDocument[] = res.data || res.rows || []
          const folderIdSet = new Set(currentFolderIds.value)
          const filtered = allDocs.filter(d => folderIdSet.has(d.folderId))
          res = { data: filtered }
        }
        break
      default:
        res = await getRecentDocuments()
    }
    const docs: DocDocument[] = res.data || res.rows || []
    rawDocuments.value = docs
    const viewDocs = docs.map(d => toViewDoc(d, folderNameMap.value))
    docGroups.value = groupDocsByTime(viewDocs, docs)
  } catch (e) {
    ElMessage.error('加载文档列表失败')
    docGroups.value = []
  } finally {
    loading.value = false
  }
}

// 监听视图切换，重新加载数据
watch(currentView, () => {
  selectedIds.clear()
  loadDocuments()
})

// ==================== 方法 ====================

function fileIconText(type: string): string {
  const map: Record<string, string> = { word: 'W', excel: 'S', ppt: 'P' }
  return map[type] || '?'
}

function switchView(key: string) {
  currentFolderId.value = null
  currentFolderIds.value = []
  currentView.value = key
}

function toggleFolder(key: string) {
  if (expandedFolders.has(key)) {
    expandedFolders.delete(key)
  } else {
    expandedFolders.add(key)
  }
  // 点击顶层文件夹节点时，筛选该文件夹及其子文件夹下的文档
  const folderId = parseInt(key.replace('folder-', ''))
  if (!isNaN(folderId)) {
    // 收集该文件夹及所有子文件夹 ID
    const childIds: number[] = [folderId]
    const folder = folderTree.value.find(f => f.key === key)
    if (folder) {
      folder.children.forEach(child => {
        const childId = parseInt(child.key.replace('folder-', ''))
        if (!isNaN(childId)) {
          childIds.push(childId)
        }
      })
    }
    currentFolderIds.value = childIds
    currentFolderId.value = folderId
    currentView.value = 'folder'
    // 显式加载（因为 currentView 可能已经是 'folder'，watch 不会触发）
    loadDocuments()
  }
}

function openFolder(child: { key: string; label: string }) {
  // 从 key 中提取文件夹 ID
  const folderId = parseInt(child.key.replace('folder-', ''))
  currentFolderId.value = folderId
  currentFolderIds.value = [folderId]
  currentView.value = 'folder'
  loadDocuments()
}

function handleRefresh() {
  loadDocuments()
}

function handleSelectAll(val: boolean | string | number) {
  if (val) {
    allVisibleIds.value.forEach(id => selectedIds.add(id))
  } else {
    selectedIds.clear()
  }
}

function toggleSelect(id: number) {
  if (selectedIds.has(id)) {
    selectedIds.delete(id)
  } else {
    selectedIds.add(id)
  }
}

function handleRowClick(doc: ViewDoc) {
  toggleSelect(doc.id)
}

function clearSelection() {
  selectedIds.clear()
}

function handleShare(doc: ViewDoc) {
  openShareDialog(doc)
}

function handleCommand(cmd: string, doc: ViewDoc | null) {
  contextMenu.visible = false
  if (!doc) return
  switch (cmd) {
    case 'open':
      openEditor(doc.id)
      break
    case 'share':
      handleShare(doc)
      break
    case 'star':
      handleToggleStar(doc)
      break
    case 'rename':
      handleRename(doc)
      break
    case 'copy':
      handleCopy(doc)
      break
    case 'move':
      handleMove(doc)
      break
    case 'delete':
      handleDelete(doc)
      break
  }
}

/** 切换收藏 */
async function handleToggleStar(doc: ViewDoc) {
  try {
    await toggleStar(doc.id)
    ElMessage.success(`已切换收藏: ${doc.title}`)
    loadDocuments()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

/** 删除文档 */
async function handleDelete(doc: ViewDoc) {
  try {
    await deleteDocument(String(doc.id))
    ElMessage.success(`已删除: ${doc.title}`)
    selectedIds.delete(doc.id)
    loadDocuments()
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

/** 重命名文档 */
async function handleRename(doc: ViewDoc) {
  try {
    const { value } = await ElMessageBox.prompt('请输入新名称', '重命名', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: doc.title,
      inputValidator: (val: string) => {
        if (!val || !val.trim()) return '名称不能为空'
        return true
      }
    })
    if (value && value.trim()) {
      await updateDocument({ id: doc.id, title: value.trim() })
      ElMessage.success('重命名成功')
      loadDocuments()
    }
  } catch (e) {
    // 取消不提示
  }
}

/** 批量删除文档 */
async function handleBatchDelete() {
  if (selectedIds.size === 0) return
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.size} 个文档吗？`, '批量删除', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const ids = Array.from(selectedIds).join(',')
    await deleteDocument(ids)
    ElMessage.success('批量删除成功')
    selectedIds.clear()
    loadDocuments()
  } catch (e) {
    // 取消不提示
  }
}

/** 批量分享 — 打开分享弹窗，选人后对所有选中文档执行分享 */
function handleBatchShare() {
  if (selectedIds.size === 0) return
  // 复用分享弹窗，将第一个选中文档 ID 作为 target（实际批量分享时遍历所有）
  batchShareMode.value = true
  shareTargetDocId.value = 0
  shareSelectedUsers.value = []
  shareForm.permission = 1
  userOptions.value = []
  showShareDialog.value = true
  // 加载部门树
  deptTreeSelect().then(res => {
    deptTree.value = res.data || []
  })
  shareList.value = []
}

/** 批量移动 — 打开移动弹窗 */
async function handleBatchMove() {
  if (selectedIds.size === 0) return
  batchMoveMode.value = true
  moveFolderId.value = 0
  try {
    const res = await getFolderTree()
    allFolders.value = res.data || []
    moveFolderTreeData.value = buildMoveFolderTree(allFolders.value)
  } catch (e) {
    moveFolderTreeData.value = []
  }
  showMoveDialog.value = true
}

/** 批量下载 */
async function handleBatchDownload() {
  if (selectedIds.size === 0) return
  try {
    ElMessage.info('正在打包下载...')
    const ids = Array.from(selectedIds).join(',')
    const res = await batchDownloadDocuments(ids)
    // 创建 blob 下载
    const blob = new Blob([res as any], { type: 'application/zip' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'documents.zip'
    link.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('下载成功')
  } catch (e) {
    ElMessage.error('下载失败')
  }
}

/** 搜索文档 */
async function handleSearch() {
  if (!searchKeyword.value.trim()) {
    loadDocuments()
    return
  }
  loading.value = true
  try {
    const res = await listDocument({ title: searchKeyword.value.trim() })
    const docs: DocDocument[] = res.rows || res.data || []
    rawDocuments.value = docs
    const viewDocs = docs.map(d => toViewDoc(d, folderNameMap.value))
    docGroups.value = groupDocsByTime(viewDocs, docs)
  } catch (e) {
    ElMessage.error('搜索失败')
  } finally {
    loading.value = false
  }
}

/** 清除搜索 */
function handleSearchClear() {
  searchKeyword.value = ''
  loadDocuments()
}

// ==================== 移动文档到文件夹 ====================
const showMoveDialog = ref(false)
const moveFolderId = ref(0)
const moveTargetDoc = ref<ViewDoc | null>(null)
const batchMoveMode = ref(false)
const allFolders = ref<DocFolder[]>([])
const moveFolderTreeData = ref<Array<{ id: number; label: string; children?: any[] }>>([])

/** 将扁平文件夹列表构建为树形数据 */
function buildMoveFolderTree(folders: DocFolder[]): Array<{ id: number; label: string; children: any[] }> {
  const map = new Map<number, { id: number; label: string; children: any[] }>()
  folders.forEach(f => map.set(f.id, { id: f.id, label: f.name, children: [] }))
  const roots: Array<{ id: number; label: string; children: any[] }> = []
  folders.forEach(f => {
    const node = map.get(f.id)!
    if (f.parentId === 0 || !map.has(f.parentId)) {
      roots.push(node)
    } else {
      map.get(f.parentId)!.children.push(node)
    }
  })
  return roots
}

/** 树节点点击 */
function handleMoveFolderClick(data: { id: number }) {
  moveFolderId.value = data.id
}

/** 打开移动弹窗 */
async function handleMove(doc: ViewDoc) {
  batchMoveMode.value = false
  moveTargetDoc.value = doc
  moveFolderId.value = 0
  // 加载所有文件夹
  try {
    const res = await getFolderTree()
    allFolders.value = res.data || []
    moveFolderTreeData.value = buildMoveFolderTree(allFolders.value)
  } catch (e) {
    allFolders.value = []
    moveFolderTreeData.value = []
  }
  showMoveDialog.value = true
}

/** 确认移动 */
async function confirmMove() {
  if (moveFolderId.value === 0 && !batchMoveMode.value && !moveTargetDoc.value) return
  try {
    if (batchMoveMode.value) {
      // 批量移动
      for (const id of selectedIds) {
        await updateDocument({ id, folderId: moveFolderId.value })
      }
      ElMessage.success(`已移动 ${selectedIds.size} 个文档`)
      selectedIds.clear()
    } else if (moveTargetDoc.value) {
      await updateDocument({ id: moveTargetDoc.value.id, folderId: moveFolderId.value })
      ElMessage.success('移动成功')
    }
    showMoveDialog.value = false
    batchMoveMode.value = false
    loadDocuments()
  } catch (e) {
    ElMessage.error('移动失败')
  }
}

// ==================== 分享功能 ====================
const showShareDialog = ref(false)
const batchShareMode = ref(false)
const shareList = ref<DocShare[]>([])
const shareTargetDocId = ref<number>(0)
const shareForm = reactive({
  permission: 1
})
const shareSelectedUsers = ref<Array<{ userId: number; userName: string; nickName: string; deptName?: string }>>([])
const userOptions = ref<Array<{ userId: number; userName: string; nickName: string; deptName?: string }>>([])
const userSearchLoading = ref(false)
const deptTree = ref<any[]>([])

/** 点击部门节点，加载该部门下的用户 */
async function handleDeptClick(data: { id: number }) {
  userSearchLoading.value = true
  try {
    const res = await listUser({ deptId: data.id, pageNum: 1, pageSize: 100 } as any)
    userOptions.value = (res.rows || []).map((u: any) => ({
      userId: u.userId,
      userName: u.userName,
      nickName: u.nickName || u.userName,
      deptName: u.dept?.deptName || ''
    }))
  } catch (e) {
    userOptions.value = []
  } finally {
    userSearchLoading.value = false
  }
}

/** 切换选中用户 */
function toggleUserSelect(user: { userId: number; userName: string; nickName: string; deptName?: string }) {
  const idx = shareSelectedUsers.value.findIndex(u => u.userId === user.userId)
  if (idx >= 0) {
    shareSelectedUsers.value.splice(idx, 1)
  } else {
    shareSelectedUsers.value.push(user)
  }
}

/** 移除已选用户 */
function removeSelectedUser(userId: number) {
  shareSelectedUsers.value = shareSelectedUsers.value.filter(u => u.userId !== userId)
}

/** 打开分享弹窗 */
async function openShareDialog(doc: ViewDoc) {
  batchShareMode.value = false
  shareTargetDocId.value = doc.id
  shareSelectedUsers.value = []
  shareForm.permission = 1
  userOptions.value = []
  showShareDialog.value = true
  // 加载部门树
  try {
    const res = await deptTreeSelect()
    deptTree.value = res.data || []
  } catch (e) {
    deptTree.value = []
  }
  // 加载已有分享列表
  try {
    const res = await getSharesByDocument(doc.id)
    shareList.value = res.data || []
  } catch (e) {
    shareList.value = []
  }
}

/** 批量添加分享 */
async function handleAddShare() {
  if (shareSelectedUsers.value.length === 0) {
    ElMessage.warning('请选择要分享的用户')
    return
  }
  try {
    if (batchShareMode.value) {
      // 批量模式：给所有选中文档分享
      for (const docId of selectedIds) {
        for (const user of shareSelectedUsers.value) {
          await addShare({
            documentId: docId,
            userId: user.userId,
            userName: user.nickName,
            permission: shareForm.permission
          })
        }
      }
      ElMessage.success(`已将 ${selectedIds.size} 个文档分享给 ${shareSelectedUsers.value.length} 人`)
      selectedIds.clear()
    } else {
      // 单文档模式
      for (const user of shareSelectedUsers.value) {
        await addShare({
          documentId: shareTargetDocId.value,
          userId: user.userId,
          userName: user.nickName,
          permission: shareForm.permission
        })
      }
      ElMessage.success(`已分享给 ${shareSelectedUsers.value.length} 人`)
      // 刷新列表
      const res = await getSharesByDocument(shareTargetDocId.value)
      shareList.value = res.data || []
    }
    shareSelectedUsers.value = []
    showShareDialog.value = false
    batchShareMode.value = false
  } catch (e) {
    ElMessage.error('分享失败')
  }
}

/** 删除分享 */
async function handleDeleteShare(id: number) {
  try {
    await deleteShare(id)
    ElMessage.success('已移除分享')
    const res = await getSharesByDocument(shareTargetDocId.value)
    shareList.value = res.data || []
  } catch (e) {
    ElMessage.error('移除失败')
  }
}

/** 复制文档（创建副本） */
async function handleCopy(doc: ViewDoc) {
  try {
    await addDocument({
      title: `${doc.title} - 副本`,
      docType: doc.docType === 'word' ? 1 : doc.docType === 'excel' ? 2 : 3
    })
    ElMessage.success('已创建副本')
    loadDocuments()
  } catch (e) {
    ElMessage.error('复制失败')
  }
}

function handleContextMenu(e: MouseEvent, doc: ViewDoc) {
  contextMenu.visible = true
  contextMenu.x = e.clientX
  contextMenu.y = e.clientY
  contextMenu.doc = doc
}

async function createDoc(type: string) {
  showNewDialog.value = false
  const typeNames: Record<string, string> = {
    word: '文字文档',
    excel: '电子表格',
    ppt: '演示文稿',
    folder: '文件夹',
  }
  // 默认放在当前文件夹下，如果没有选中文件夹则放在"云文档"(id=1)下
  const defaultFolderId = currentFolderId.value || 1
  try {
    if (type === 'folder') {
      showCreateFolderDialog.value = true
      return
    } else {
      const res = await addDocument({ title: `未命名${typeNames[type] || '文档'}`, docType: docTypeToNum(type), folderId: defaultFolderId })
      ElMessage.success(`新建${typeNames[type] || '文档'}成功！`)
      // 新建成功后跳转到编辑器
      const docId = res.data
      if (docId) {
        openEditor(docId)
      }
      loadDocuments()
    }
  } catch (e) {
    ElMessage.error(`新建${typeNames[type] || '文档'}失败`)
  }
}

/** 打开文档编辑器（新窗口） */
function openEditor(docId: number) {
  const url = `/cloud-doc/editor/${docId}`
  window.open(url, '_blank')
}

// ==================== 新建文件夹（选择父目录） ====================
const showCreateFolderDialog = ref(false)
const newFolderName = ref('新建文件夹')
const newFolderParentId = ref<number>(1)
const createFolderTreeData = ref<Array<{ id: number; label: string; children?: any[] }>>([])

/** 打开新建文件夹弹窗 */
watch(showCreateFolderDialog, async (val) => {
  if (val) {
    newFolderName.value = '新建文件夹'
    newFolderParentId.value = currentFolderId.value || 1
    try {
      const res = await getFolderTree()
      const folders: DocFolder[] = res.data || []
      // 只展示顶级文件夹（parentId === 0），新建文件夹只能放在一级目录下（最多二级）
      const roots = folders.filter(f => f.parentId === 0)
      createFolderTreeData.value = roots.map(f => ({ id: f.id, label: f.name, children: [] }))
    } catch (e) {
      createFolderTreeData.value = []
    }
  }
})

/** 选择父目录 */
function handleCreateFolderNodeClick(data: { id: number }) {
  newFolderParentId.value = data.id
}

/** 确认新建文件夹 */
async function confirmCreateFolder() {
  const name = newFolderName.value.trim()
  if (!name) {
    ElMessage.warning('文件夹名称不能为空')
    return
  }
  try {
    await addFolder({ name, parentId: newFolderParentId.value })
    ElMessage.success('新建文件夹成功')
    showCreateFolderDialog.value = false
    loadFolderTree()
  } catch (e) {
    ElMessage.error('新建文件夹失败')
  }
}

// ==================== 文件夹管理（重命名/删除） ====================

/** 系统初始化文件夹ID，不可编辑/删除 */
const SYSTEM_FOLDER_IDS = new Set([1, 2, 3, 4, 5, 6, 7, 8, 9, 10])

/** 判断文件夹是否为系统文件夹 */
function isSystemFolder(folderKey: string): boolean {
  const id = parseInt(folderKey.replace('folder-', ''))
  return SYSTEM_FOLDER_IDS.has(id)
}

/** 文件夹右键菜单 */
const folderContextMenu = reactive({
  visible: false,
  x: 0,
  y: 0,
  folderKey: '',
  folderLabel: '',
  isSystem: false
})

function handleFolderContextMenu(e: MouseEvent, folderKey: string, folderLabel: string) {
  e.preventDefault()
  e.stopPropagation()
  folderContextMenu.visible = true
  folderContextMenu.x = e.clientX
  folderContextMenu.y = e.clientY
  folderContextMenu.folderKey = folderKey
  folderContextMenu.folderLabel = folderLabel
  folderContextMenu.isSystem = isSystemFolder(folderKey)
}

/** 重命名文件夹 */
async function handleRenameFolder() {
  folderContextMenu.visible = false
  const folderId = parseInt(folderContextMenu.folderKey.replace('folder-', ''))
  if (isNaN(folderId)) { return }
  try {
    const { value } = await ElMessageBox.prompt('请输入新名称', '重命名文件夹', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: folderContextMenu.folderLabel,
      inputValidator: (val: string) => {
        if (!val || !val.trim()) { return '名称不能为空' }
        return true
      }
    })
    if (value && value.trim()) {
      const res = await updateFolder({ id: folderId, name: value.trim() } as any)
      if (res.code === 200) {
        ElMessage.success('重命名成功')
        loadFolderTree()
      } else {
        ElMessage.error(res.msg || '重命名失败')
      }
    }
  } catch (e) {
    // 取消不提示
  }
}

/** 删除文件夹 */
async function handleDeleteFolder() {
  folderContextMenu.visible = false
  const folderId = parseInt(folderContextMenu.folderKey.replace('folder-', ''))
  if (isNaN(folderId)) { return }
  try {
    await ElMessageBox.confirm(`确定删除文件夹「${folderContextMenu.folderLabel}」吗？`, '删除文件夹', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const res = await deleteFolder(folderId)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadFolderTree()
      // 如果正在查看被删的文件夹，切回最近
      if (currentFolderId.value === folderId) {
        switchView('recent')
      }
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (e) {
    // 取消不提示
  }
}

// 点击其他位置关闭右键菜单
document.addEventListener('click', () => {
  contextMenu.visible = false
  folderContextMenu.visible = false
})
</script>

<style lang="scss" scoped>
.cloud-doc {
  display: flex;
  height: 100vh;
  background: var(--el-bg-color);
  overflow: hidden;
}

// ==================== 侧边栏 ====================
.doc-sidebar {
  width: 200px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  padding: 16px 0;
  border-right: 1px solid var(--el-border-color-lighter);
  overflow-y: auto;
  position: relative;

  .new-btn {
    margin: 0 14px 16px;
    width: calc(100% - 28px);
    font-weight: 500;
  }

  .el-divider {
    margin: 8px 14px;
    width: calc(100% - 28px);
  }
}

.nav-section {
  display: flex;
  flex-direction: column;
}

.nav-item {
  height: 38px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  margin: 2px 10px;
  cursor: pointer;
  font-size: 14px;
  color: var(--el-text-color-secondary);
  border-radius: 6px;
  transition: background 0.2s, color 0.2s;

  &:hover {
    background: var(--el-fill-color);
    color: var(--el-text-color-primary);
  }

  &.active {
    background: var(--el-color-primary-light-9);
    color: var(--el-color-primary);
  }

  .nav-icon {
    margin-right: 10px;
    font-size: 16px;
  }
}

.folder-section {
  display: flex;
  flex-direction: column;
}

.folder-group {
  .folder-item {
    height: 38px;
    display: flex;
    align-items: center;
    padding: 0 16px;
    margin: 2px 10px;
    cursor: pointer;
    font-size: 14px;
    color: var(--el-text-color-secondary);
    border-radius: 6px;
    transition: background 0.2s;

    &:hover {
      background: var(--el-fill-color);
      color: var(--el-text-color-primary);
    }

    .folder-arrow {
      font-size: 12px;
      margin-right: 4px;
      transition: transform 0.2s;
      color: var(--el-text-color-placeholder);

      &.expanded {
        transform: rotate(90deg);
      }
    }

    .nav-icon {
      margin-right: 8px;
      font-size: 16px;
    }
  }

  .sub-items {
    padding-left: 16px;

    .sub-item {
      height: 34px;
      display: flex;
      align-items: center;
      padding: 0 20px;
      margin: 1px 10px;
      cursor: pointer;
      font-size: 13px;
      color: var(--el-text-color-regular);
      border-radius: 4px;
      transition: background 0.2s;

      &:hover {
        background: var(--el-fill-color);
        color: var(--el-text-color-primary);
      }

      .sub-icon {
        margin-right: 8px;
        font-size: 14px;
      }
    }
  }
}

.storage-info {
  margin-top: auto;
  padding: 16px 14px 0;

  .storage-text {
    font-size: 12px;
    color: var(--el-text-color-placeholder);
    display: block;
    margin-bottom: 6px;
  }
}

// ==================== 主内容区 ====================
.doc-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 24px 28px;
  overflow-y: auto;
  position: relative;
}

.page-header {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
  gap: 12px;

  .page-title {
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);
    margin: 0;
  }

  .search-input {
    width: 220px;
    margin-left: auto;
  }
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
}

// ==================== 列表头 ====================
.list-header {
  display: grid;
  grid-template-columns: 32px minmax(200px, 1fr) 110px 80px 80px 100px 70px 80px;
  padding: 10px 16px;
  font-size: 13px;
  color: var(--el-text-color-placeholder);
  border-bottom: 1px solid var(--el-border-color-lighter);
  align-items: center;
}

// ==================== 文档列表 ====================
.doc-list {
  flex: 1;
  overflow-y: auto;
}

.group-section {
  .group-title {
    padding: 18px 16px 8px;
    font-size: 13px;
    color: var(--el-text-color-placeholder);
    font-weight: 500;
  }
}

.doc-row {
  display: grid;
  grid-template-columns: 32px minmax(200px, 1fr) 110px 80px 80px 100px 70px 80px;
  padding: 0 16px;
  height: 52px;
  align-items: center;
  border-radius: 4px;
  cursor: pointer;
  transition: background 0.15s;

  &:hover {
    background: var(--el-fill-color-light);
  }

  &.selected {
    background: var(--el-color-primary-light-9);
  }

  // 仅 hover 时显示操作按钮
  .action-cell .act-btn {
    opacity: 0;
    transition: opacity 0.15s;
  }

  &:hover .action-cell .act-btn {
    opacity: 1;
  }
}

.doc-name {
  display: flex;
  align-items: center;
  gap: 10px;
  overflow: hidden;

  .title-text {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    color: var(--el-text-color-primary);
    font-size: 14px;
  }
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

.doc-location {
  color: var(--el-text-color-regular);
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.doc-meta {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.collab-cell {
  display: flex;
  align-items: center;
}

.mini-avatar {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 2px solid var(--el-bg-color);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  color: #fff;
  margin-left: -5px;

  &:first-child {
    margin-left: 0;
  }
}

.action-cell {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 4px;
}

// ==================== 批量操作栏 ====================
.batch-bar {
  position: sticky;
  bottom: 0;
  left: 0;
  right: 0;
  height: 56px;
  background: var(--el-bg-color-overlay);
  border-top: 1px solid var(--el-border-color-lighter);
  display: flex;
  align-items: center;
  padding: 0 16px;
  gap: 12px;
  border-radius: 0 0 8px 0;

  .batch-info {
    font-size: 14px;
    color: var(--el-text-color-primary);
    margin-right: 12px;
  }

  .batch-cancel {
    margin-left: auto;
    color: var(--el-text-color-secondary);
  }
}

.slide-up-enter-active,
.slide-up-leave-active {
  transition: transform 0.2s, opacity 0.2s;
}

.slide-up-enter-from,
.slide-up-leave-to {
  transform: translateY(100%);
  opacity: 0;
}

// ==================== 新建弹窗 ====================
.new-doc-types {
  display: flex;
  flex-direction: column;
  gap: 4px;

  .type-item {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px 14px;
    border-radius: 8px;
    cursor: pointer;
    transition: background 0.2s;

    &:hover {
      background: var(--el-fill-color);
    }

    .t-icon {
      width: 36px;
      height: 36px;
      border-radius: 8px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 15px;
      font-weight: 700;
      color: #fff;

      &.word { background: #4b8df8; }
      &.excel { background: #34a853; }
      &.ppt { background: #e8710a; }
      &.folder { background: #fbbc04; color: #7a5c00; font-weight: 400; }
    }

    .t-info {
      .t-label {
        font-size: 14px;
        color: var(--el-text-color-primary);
      }
      .t-desc {
        font-size: 12px;
        color: var(--el-text-color-placeholder);
        margin-top: 2px;
      }
    }
  }
}

// ==================== 右键菜单 ====================
.context-menu {
  position: fixed;
  background: var(--el-bg-color-overlay);
  border-radius: 8px;
  box-shadow: var(--el-box-shadow-dark);
  padding: 6px 0;
  z-index: 3000;
  min-width: 160px;
  border: 1px solid var(--el-border-color-lighter);

  .menu-item {
    padding: 9px 16px;
    font-size: 13px;
    cursor: pointer;
    color: var(--el-text-color-regular);
    transition: background 0.15s;

    &:hover {
      background: var(--el-fill-color);
      color: var(--el-text-color-primary);
    }

    &.danger {
      color: var(--el-color-danger);

      &:hover {
        background: var(--el-color-danger-light-9);
      }
    }
  }

  .menu-divider {
    height: 1px;
    background: var(--el-border-color-lighter);
    margin: 4px 0;
  }
}

// ==================== 移动弹窗 ====================
.move-tree-node {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

// ==================== 新建文件夹弹窗 ====================
.create-folder-tree {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  max-height: 200px;
  overflow-y: auto;
  padding: 8px;
}

// ==================== 右键菜单禁用项 ====================
.context-menu .menu-item.disabled {
  color: var(--el-text-color-placeholder);
  cursor: not-allowed;

  &:hover {
    background: transparent;
    color: var(--el-text-color-placeholder);
  }
}

// ==================== 分享弹窗 ====================
.share-dialog-body {
  .share-picker {
    display: flex;
    gap: 1px;
    height: 280px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 6px;
    overflow: hidden;

    .picker-left {
      width: 180px;
      border-right: 1px solid var(--el-border-color-lighter);
      overflow-y: auto;
      padding: 8px 0;

      .dept-tree {
        --el-tree-node-hover-bg-color: var(--el-fill-color);
      }
    }

    .picker-right {
      flex: 1;
      overflow-y: auto;
      padding: 8px;
    }
  }

  .picker-title {
    font-size: 12px;
    color: var(--el-text-color-placeholder);
    padding: 4px 12px 8px;
    font-weight: 500;
  }

  .user-list {
    .user-item {
      display: flex;
      align-items: center;
      padding: 8px 10px;
      border-radius: 6px;
      cursor: pointer;
      transition: background 0.15s;

      &:hover {
        background: var(--el-fill-color);
      }

      &.selected {
        background: var(--el-color-primary-light-9);
      }

      .user-avatar {
        width: 30px;
        height: 30px;
        border-radius: 50%;
        background: var(--el-color-primary);
        color: #fff;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 13px;
        flex-shrink: 0;
      }

      .user-info {
        flex: 1;
        margin-left: 10px;
        overflow: hidden;

        .user-name {
          font-size: 13px;
          color: var(--el-text-color-primary);
        }

        .user-dept {
          font-size: 11px;
          color: var(--el-text-color-placeholder);
        }
      }

      .check-icon {
        color: var(--el-color-primary);
        font-size: 16px;
      }
    }

    .user-empty {
      text-align: center;
      color: var(--el-text-color-placeholder);
      padding: 30px 0;
      font-size: 13px;
    }
  }

  .selected-users {
    margin-top: 12px;

    .selected-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      padding: 0 12px;
    }
  }

  .share-perm-row {
    margin-top: 12px;
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 0 12px;
    font-size: 13px;
    color: var(--el-text-color-regular);
  }
}

.share-list {
  max-height: 160px;
  overflow-y: auto;

  .picker-title {
    font-size: 12px;
    color: var(--el-text-color-placeholder);
    padding: 0 0 8px;
    font-weight: 500;
  }

  .share-empty {
    text-align: center;
    color: var(--el-text-color-placeholder);
    padding: 16px 0;
    font-size: 13px;
  }

  .share-item {
    display: flex;
    align-items: center;
    padding: 8px 0;
    border-bottom: 1px solid var(--el-border-color-lighter);

    .share-user {
      flex: 1;
      font-size: 14px;
      color: var(--el-text-color-primary);
    }

    .share-perm {
      font-size: 12px;
      color: var(--el-text-color-secondary);
      margin-right: 12px;
    }
  }
}

// ==================== 响应式 ====================
@media (max-width: 1199px) {
  .list-header,
  .doc-row {
    grid-template-columns: 32px minmax(160px, 1fr) 100px 70px 80px 90px 60px 60px;
  }
}

@media (max-width: 767px) {
  .doc-sidebar {
    display: none;
  }

  .list-header,
  .doc-row {
    grid-template-columns: 32px 1fr 80px 80px;
  }

  .col-location,
  .col-collab,
  .col-size,
  .col-action {
    display: none;
  }
}

// ==================== 暗黑模式兼容 ====================
:global(html.dark) .cloud-doc {
  background: #141414;
}

:global(html.dark) .doc-sidebar {
  background: #1b1b1b;
  border-right-color: #2c2c2c;
}

:global(html.dark) .nav-item {
  color: #a0a0a0;

  &:hover {
    background: #2a2a2a;
    color: #e0e0e0;
  }

  &.active {
    background: #1a2a40;
    color: #4e8af9;
  }
}

:global(html.dark) .folder-group .folder-item {
  color: #a0a0a0;

  &:hover {
    background: #2a2a2a;
    color: #e0e0e0;
  }
}

:global(html.dark) .folder-group .sub-item {
  color: #888;

  &:hover {
    background: #2a2a2a;
    color: #e0e0e0;
  }
}

:global(html.dark) .list-header {
  border-bottom-color: #2c2c2c;
  color: #666;
}

:global(html.dark) .doc-row {
  &:hover {
    background: #1e1e1e;
  }

  &.selected {
    background: #1a2a40;
  }
}

:global(html.dark) .batch-bar {
  background: #1b1b1b;
  border-top-color: #2c2c2c;
}

:global(html.dark) .context-menu {
  background: #1b1b1b;
  border-color: #2c2c2c;

  .menu-item {
    color: #a0a0a0;

    &:hover {
      background: #2a2a2a;
      color: #e0e0e0;
    }
  }

  .menu-divider {
    background: #2c2c2c;
  }
}
</style>

<style lang="scss">
/* 暗黑模式 - 非 scoped，确保 html.dark 选择器生效 */
html.dark .cloud-doc {
  background: #141414;
}

html.dark .doc-sidebar {
  background: #1b1b1b;
  border-right-color: #2c2c2c;
}

html.dark .cloud-doc .nav-item {
  color: #a0a0a0;

  &:hover {
    background: #2a2a2a;
    color: #e0e0e0;
  }

  &.active {
    background: #1a2a40;
    color: #4e8af9;
  }
}

html.dark .cloud-doc .folder-item {
  color: #a0a0a0;

  &:hover {
    background: #2a2a2a;
    color: #e0e0e0;
  }
}

html.dark .cloud-doc .sub-item {
  color: #888;

  &:hover {
    background: #2a2a2a;
    color: #e0e0e0;
  }
}

html.dark .cloud-doc .storage-info .storage-text {
  color: #666;
}

html.dark .cloud-doc .page-title {
  color: #e0e0e0;
}

html.dark .cloud-doc .list-header {
  border-bottom-color: #2c2c2c;
  color: #666;
}

html.dark .cloud-doc .group-title {
  color: #666;
}

html.dark .cloud-doc .doc-row {
  &:hover {
    background: #1e1e1e;
  }

  &.selected {
    background: #1a2a40;
  }
}

html.dark .cloud-doc .title-text {
  color: #d0d0d0;
}

html.dark .cloud-doc .doc-location,
html.dark .cloud-doc .doc-meta {
  color: #888;
}

html.dark .cloud-doc .batch-bar {
  background: #1b1b1b;
  border-top-color: #2c2c2c;
}

html.dark .cloud-doc .context-menu {
  background: #1b1b1b;
  border-color: #2c2c2c;

  .menu-item {
    color: #a0a0a0;

    &:hover {
      background: #2a2a2a;
      color: #e0e0e0;
    }
  }

  .menu-divider {
    background: #2c2c2c;
  }
}
</style>
