<template>
  <Teleport to="body">
    <Transition name="drawer-fade">
      <div v-if="visible" class="drawer-mask" @click.self="visible = false">
        <Transition name="drawer-slide">
          <div v-if="visible" class="invite-drawer">
            <!-- 头部 -->
            <div class="drawer-header">
              <h3 class="drawer-title">添加群成员</h3>
              <span class="drawer-close" @click="visible = false">✕</span>
            </div>

            <!-- 主体：左右布局 -->
            <div class="drawer-body">
              <!-- 左侧：部门树 + 搜索 -->
              <div class="dept-panel">
                <div class="panel-search">
                  <input v-model="deptSearch" class="search-input" placeholder="搜索部门" />
                </div>
                <div class="dept-tree-wrap">
                  <div v-for="dept in filteredDeptTree" :key="dept.id"
                    class="dept-node" :class="{ active: currentDeptId === dept.id }"
                    @click="onDeptClick(dept)">
                    <span class="dept-icon">📁</span>
                    <span class="dept-label">{{ dept.label }}</span>
                    <span class="dept-count">{{ dept.userCount || 0 }}</span>
                  </div>
                  <div v-if="filteredDeptTree.length === 0" class="dept-empty">无匹配部门</div>
                </div>
              </div>

              <!-- 右侧：人员列表（已在群内的成员置灰不可选） -->
              <div class="user-panel">
                <div class="panel-title">{{ currentDeptName || '请选择部门' }}</div>
                <div class="user-list">
                  <label v-for="user in userList" :key="user.userId" class="user-item"
                    :class="{ 'user-item-disabled': existingIds.has(user.userId) }">
                    <input type="checkbox" :value="user.userId" v-model="selectedIds"
                      :disabled="existingIds.has(user.userId)" class="user-checkbox" />
                    <div class="user-avatar" :style="{ background: getColor(user.userId) }">
                      {{ (user.nickName || user.userName || '?').slice(0, 1) }}
                    </div>
                    <div class="user-info">
                      <span class="user-name">{{ user.nickName || user.userName }}</span>
                      <span class="user-position">{{ existingIds.has(user.userId) ? '已在群内' : (user.postName || user.dept?.deptName || '') }}</span>
                    </div>
                  </label>
                  <div v-if="userList.length === 0 && currentDeptId" class="user-empty">该部门暂无成员</div>
                </div>
              </div>
            </div>

            <!-- 底部：已选人员 + 邀请按钮 -->
            <div class="drawer-footer">
              <div class="selected-bar" v-if="selectedUsers.length > 0">
                <div class="selected-scroll">
                  <div v-for="u in selectedUsers" :key="u.userId" class="selected-chip" @click="removeSelected(u.userId)">
                    <div class="chip-avatar" :style="{ background: getColor(u.userId) }">
                      {{ (u.nickName || u.userName || '?').slice(0, 1) }}
                    </div>
                    <span class="chip-remove">✕</span>
                  </div>
                </div>
                <span class="selected-count">已选 {{ selectedUsers.length }} 人</span>
              </div>
              <div class="footer-action">
                <button class="btn-create" :disabled="!canInvite" :class="{ disabled: !canInvite }" @click="handleInvite">
                  {{ inviting ? '添加中...' : '确定添加' }}
                </button>
              </div>
            </div>
          </div>
        </Transition>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getOrgDeptTree, getOrgUsers, addMembers, getSessionDetail } from '@/api/im/index'

const props = defineProps<{ sessionId: number | null | undefined }>()
const visible = defineModel<boolean>({ default: false })
const emit = defineEmits<{
  (e: 'invited'): void
}>()

const COLORS = ['#3370ff', '#f77234', '#7b61ff', '#00b578', '#f5317f', '#14c9c9', '#597ef7', '#faad14']
function getColor(id: number) { return COLORS[id % COLORS.length] }

const deptSearch = ref('')
const deptTreeData = ref<any[]>([])
const userList = ref<any[]>([])
const currentDeptId = ref<number | null>(null)
const currentDeptName = ref('')
const selectedIds = ref<number[]>([])
const allUsersMap = ref<Map<number, any>>(new Map())
const existingIds = ref<Set<number>>(new Set())
const inviting = ref(false)

const selectedUsers = computed(() => selectedIds.value.map(id => allUsersMap.value.get(id)).filter(Boolean))
const canInvite = computed(() => selectedUsers.value.length > 0 && !inviting.value)

const filteredDeptTree = computed(() => {
  const q = deptSearch.value.trim().toLowerCase()
  if (!q) return deptTreeData.value
  return deptTreeData.value.filter((d: any) => d.label.toLowerCase().includes(q))
})

function removeSelected(userId: number) {
  selectedIds.value = selectedIds.value.filter(id => id !== userId)
}

async function loadExistingMembers() {
  if (!props.sessionId) return
  try {
    const res: any = await getSessionDetail(props.sessionId)
    const members = res.data?.members || []
    existingIds.value = new Set(members.map((m: any) => m.memberId))
  } catch {
    existingIds.value = new Set()
  }
}

async function loadDeptTree() {
  try {
    const res: any = await getOrgDeptTree()
    const rawTree = res.data || []
    const flat: any[] = []
    function flatten(nodes: any[]) {
      for (const n of nodes) {
        flat.push({ id: n.id, label: n.label, userCount: n.userCount || 0 })
        if (n.children && n.children.length > 0) flatten(n.children)
      }
    }
    flatten(rawTree)
    deptTreeData.value = flat
  } catch {
    deptTreeData.value = []
  }
}

async function onDeptClick(dept: any) {
  currentDeptId.value = dept.id
  currentDeptName.value = dept.label
  try {
    const res: any = await getOrgUsers(dept.id)
    const rows = res.rows || res.data || []
    userList.value = rows
    for (const u of rows) {
      if (!allUsersMap.value.has(u.userId)) {
        allUsersMap.value.set(u.userId, u)
      }
    }
  } catch {
    userList.value = []
  }
}

async function handleInvite() {
  if (!canInvite.value || !props.sessionId) return
  inviting.value = true
  try {
    const members = selectedUsers.value.map((u: any) => ({
      userId: u.userId,
      userName: u.nickName || u.userName
    }))
    await addMembers(props.sessionId, { members })
    ElMessage.success('成员添加成功')
    emit('invited')
    visible.value = false
  } catch (e: any) {
    ElMessage.error(e?.msg || '添加失败')
  } finally {
    inviting.value = false
  }
}

watch(visible, (val) => {
  if (val) {
    deptSearch.value = ''
    deptTreeData.value = []
    userList.value = []
    currentDeptId.value = null
    currentDeptName.value = ''
    selectedIds.value = []
    allUsersMap.value = new Map()
    loadExistingMembers()
    loadDeptTree()
  }
})
</script>

<style scoped>
.drawer-mask {
  position: fixed; inset: 0; z-index: 2100; background: rgba(0, 0, 0, 0.3);
  display: flex; justify-content: flex-end;
}
.drawer-fade-enter-active, .drawer-fade-leave-active { transition: opacity 0.2s ease; }
.drawer-fade-enter-from, .drawer-fade-leave-to { opacity: 0; }

.invite-drawer {
  width: 480px; height: 100%; background: #fff; display: flex; flex-direction: column;
  box-shadow: -4px 0 24px rgba(0, 0, 0, 0.1);
}
.drawer-slide-enter-active, .drawer-slide-leave-active { transition: transform 0.25s cubic-bezier(0.4, 0, 0.2, 1); }
.drawer-slide-enter-from, .drawer-slide-leave-to { transform: translateX(100%); }

.drawer-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 20px 24px 16px; border-bottom: 1px solid #f2f3f5; flex-shrink: 0;
}
.drawer-title { font-size: 17px; font-weight: 600; color: #1d2129; }
.drawer-close {
  width: 30px; height: 30px; display: flex; align-items: center; justify-content: center;
  border-radius: 6px; color: #86909c; cursor: pointer; font-size: 16px; transition: all 0.15s;
}
.drawer-close:hover { background: #f2f3f5; color: #1d2129; }

.drawer-body { flex: 1; display: flex; overflow: hidden; }

.dept-panel { width: 180px; border-right: 1px solid #f2f3f5; display: flex; flex-direction: column; flex-shrink: 0; }
.panel-search { padding: 12px 12px 8px; }
.search-input {
  width: 100%; height: 32px; border: 1px solid #e5e6eb; border-radius: 6px; padding: 0 10px;
  font-size: 13px; outline: none; transition: border-color 0.2s; font-family: inherit;
}
.search-input:focus { border-color: #3370ff; }
.dept-tree-wrap { flex: 1; overflow-y: auto; padding: 4px 8px; }
.dept-tree-wrap::-webkit-scrollbar { width: 4px; }
.dept-tree-wrap::-webkit-scrollbar-thumb { background: transparent; border-radius: 2px; }
.dept-tree-wrap:hover::-webkit-scrollbar-thumb { background: #e0e0e0; }

.dept-node { display: flex; align-items: center; gap: 6px; padding: 8px 10px; border-radius: 6px; cursor: pointer; font-size: 13px; color: #4e5969; transition: all 0.12s; }
.dept-node:hover { background: #f7f8fa; }
.dept-node.active { background: #e8f3ff; color: #3370ff; font-weight: 500; }
.dept-icon { font-size: 14px; flex-shrink: 0; }
.dept-label { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.dept-count { font-size: 11px; color: #a9aeb8; flex-shrink: 0; }
.dept-empty { text-align: center; padding: 20px 0; font-size: 12px; color: #c9cdd4; }

.user-panel { flex: 1; display: flex; flex-direction: column; overflow: hidden; }
.panel-title { padding: 12px 16px 8px; font-size: 12px; color: #86909c; font-weight: 500; flex-shrink: 0; }
.user-list { flex: 1; overflow-y: auto; padding: 0 8px; }
.user-list::-webkit-scrollbar { width: 4px; }
.user-list::-webkit-scrollbar-thumb { background: transparent; border-radius: 2px; }
.user-list:hover::-webkit-scrollbar-thumb { background: #e0e0e0; }

.user-item { display: flex; align-items: center; gap: 10px; padding: 8px 10px; border-radius: 8px; cursor: pointer; transition: background 0.12s; }
.user-item:hover { background: #f7f8fa; }
.user-item-disabled { opacity: 0.5; cursor: not-allowed; }
.user-item-disabled:hover { background: transparent; }
.user-checkbox { width: 16px; height: 16px; accent-color: #3370ff; cursor: pointer; flex-shrink: 0; }
.user-avatar {
  width: 36px; height: 36px; border-radius: 8px; display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 13px; font-weight: 500; flex-shrink: 0;
}
.user-info { flex: 1; min-width: 0; }
.user-name { display: block; font-size: 14px; color: #1d2129; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.user-position { display: block; font-size: 12px; color: #a9aeb8; margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.user-empty { text-align: center; padding: 30px 0; font-size: 13px; color: #c9cdd4; }

.drawer-footer { border-top: 1px solid #f2f3f5; padding: 12px 20px 16px; flex-shrink: 0; }
.selected-bar { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.selected-scroll { display: flex; gap: 6px; overflow-x: auto; flex: 1; padding: 4px 0; }
.selected-scroll::-webkit-scrollbar { height: 3px; }
.selected-scroll::-webkit-scrollbar-thumb { background: #e0e0e0; border-radius: 2px; }
.selected-chip { position: relative; flex-shrink: 0; cursor: pointer; }
.selected-chip:hover .chip-remove { opacity: 1; }
.chip-avatar {
  width: 34px; height: 34px; border-radius: 8px; display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 12px; font-weight: 500;
}
.chip-remove {
  position: absolute; top: -4px; right: -4px; width: 14px; height: 14px; border-radius: 50%;
  background: #f53f3f; color: #fff; font-size: 9px; display: flex; align-items: center; justify-content: center;
  opacity: 0; transition: opacity 0.15s;
}
.selected-count { font-size: 12px; color: #86909c; flex-shrink: 0; white-space: nowrap; }

.footer-action { display: flex; gap: 10px; align-items: center; justify-content: flex-end; }
.btn-create {
  height: 36px; padding: 0 20px; border: none; border-radius: 8px; background: #3370ff; color: #fff;
  font-size: 14px; font-weight: 500; cursor: pointer; transition: all 0.2s; white-space: nowrap; font-family: inherit;
}
.btn-create:hover:not(.disabled) { background: #2860e1; box-shadow: 0 4px 12px rgba(51, 112, 255, 0.3); }
.btn-create.disabled { background: #94bfff; cursor: not-allowed; }
</style>
