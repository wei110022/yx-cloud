<template>
  <Transition name="panel-slide">
    <div v-if="visible" class="group-panel" v-loading="loading" @click="onPanelClick">
      <!-- 头部 -->
      <div class="panel-header">
        <span class="panel-header-title">群聊信息</span>
        <span class="panel-close" @click="visible = false">✕</span>
      </div>

      <!-- 成员区 -->
      <div class="panel-section">
        <div class="member-search">
          <input v-model="memberSearch" class="member-search-input" placeholder="搜索群成员" />
        </div>
        <div class="member-grid">
          <div v-for="m in displayMembers" :key="m.id" class="member-cell">
            <div class="member-avatar-wrap">
              <div class="member-avatar" :style="{ background: getColor(m.memberName) }" @click="onAvatarClick($event, m)">
                {{ (m.memberName || '?').slice(0, 1) }}
              </div>
              <span v-if="m.role === 'owner'" class="role-tag owner-tag">群主</span>
              <span v-else-if="m.role === 'admin'" class="role-tag admin-tag">管理员</span>
              <span v-if="canManage(m)" class="member-more-btn" @click.stop="openMemberMenu($event, m)">⋯</span>
            </div>
            <span class="member-label">{{ (m.memberName || '').slice(0, 5) }}</span>
          </div>
          <!-- 添加按钮 -->
          <div class="member-cell" @click="$emit('invite')">
            <div class="member-avatar add-btn">+</div>
            <span class="member-label">添加</span>
          </div>
        </div>
        <div v-if="detail.members?.length > 12 && !showAllMembers" class="member-more" @click="showAllMembers = true">
          查看更多 ∨
        </div>
      </div>

      <div class="panel-divider"></div>

      <!-- 群聊名称 -->
      <div class="panel-row" @click="editingName = true">
        <span class="row-title">群聊名称</span>
        <span class="row-value" v-if="!editingName">{{ detail.name || '未命名群' }}</span>
        <div v-else class="row-edit" @click.stop>
          <input v-model="nameInput" class="row-input" @keydown.enter="saveName" @blur="saveName" />
        </div>
      </div>

      <!-- 我的群昵称 -->
      <div class="panel-row" @click="editingNickname = true">
        <span class="row-title">我的群昵称</span>
        <span class="row-value" v-if="!editingNickname">{{ myNickname || '未设置' }}</span>
        <div v-else class="row-edit" @click.stop>
          <input v-model="nicknameInput" class="row-input" @keydown.enter="saveNickname" @blur="saveNickname" />
        </div>
      </div>

      <!-- 群公告 -->
      <div class="panel-row" @click="editingNotice = true">
        <span class="row-title">群公告</span>
        <span class="row-value" v-if="!editingNotice">{{ detail.notice || '群主未设置' }}</span>
        <div v-else class="row-edit" @click.stop>
          <textarea v-model="noticeInput" class="row-textarea" rows="3" @blur="saveNotice"></textarea>
        </div>
      </div>

      <div class="panel-divider"></div>

      <!-- 开关项（与聊天列表设置双向同步） -->
      <div class="panel-row">
        <span class="row-title">消息免打扰</span>
        <label class="switch">
          <input type="checkbox" :checked="muted" @change="onMuteChange" />
          <span class="slider"></span>
        </label>
      </div>
      <div class="panel-row">
        <span class="row-title">置顶聊天</span>
        <label class="switch">
          <input type="checkbox" :checked="pinned" @change="onPinChange" />
          <span class="slider"></span>
        </label>
      </div>

      <div class="panel-divider"></div>

      <!-- 底部操作 -->
      <div class="panel-action" @click="isOwner ? handleDissolve() : handleQuit()">
        {{ isOwner ? '解散群聊' : '退出群聊' }}
      </div>
    </div>
  </Transition>

  <!-- 成员管理浮层菜单 -->
  <Teleport to="body">
    <div v-if="memberMenu.visible" class="member-menu" :style="{ left: memberMenu.x + 'px', top: memberMenu.y + 'px' }" @click.stop>
      <div v-if="canSetAdmin(memberMenu.member)" class="member-menu-item" @click="toggleAdmin(memberMenu.member)">
        {{ memberMenu.member?.role === 'admin' ? '取消管理员' : '设为管理员' }}
      </div>
      <div v-if="canKick(memberMenu.member)" class="member-menu-item danger" @click="kickMember(memberMenu.member)">
        移出群聊
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, watch, reactive, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getSessionDetail, updateGroupName, updateGroupNotice, quitGroup, dissolveGroup,
  updateMemberRole, removeMember, updateMemberNickname
} from '@/api/im/index'
import useUserStore from '@/store/modules/user'

const props = defineProps<{ sessionId: number; muted?: boolean; pinned?: boolean }>()
const visible = defineModel<boolean>({ default: false })
const emit = defineEmits<{
  (e: 'updated'): void
  (e: 'quit'): void
  (e: 'invite'): void
  (e: 'update:muted', val: boolean): void
  (e: 'update:pinned', val: boolean): void
  (e: 'show-profile', ev: MouseEvent, memberId: number): void
}>()

const userStore = useUserStore()
const currentUserId = computed(() => Number(userStore.id))
const loading = ref(false)
const detail = ref<any>({})
const editingName = ref(false)
const editingNotice = ref(false)
const editingNickname = ref(false)
const nameInput = ref('')
const noticeInput = ref('')
const nicknameInput = ref('')
const memberSearch = ref('')
const showAllMembers = ref(false)

const memberMenu = reactive({ visible: false, x: 0, y: 0, member: null as any })

const isOwner = computed(() => detail.value.ownerId === currentUserId.value)
const myRole = computed(() => {
  const me = (detail.value.members || []).find((m: any) => m.memberId === currentUserId.value)
  return me?.role || 'member'
})
const isAdmin = computed(() => myRole.value === 'admin')
const canManageMembers = computed(() => isOwner.value || isAdmin.value)
const myNickname = computed(() => {
  const me = (detail.value.members || []).find((m: any) => m.memberId === currentUserId.value)
  return me?.memberName || userStore.nickName || userStore.name || ''
})

function canManage(m: any) {
  return canManageMembers.value && m.role !== 'owner' && m.memberId !== currentUserId.value
}
function canSetAdmin(m: any) {
  return !!m && isOwner.value && m.role !== 'owner' && m.memberId !== currentUserId.value
}
function canKick(m: any) {
  return !!m && canManageMembers.value && m.role !== 'owner' && m.memberId !== currentUserId.value
}

const displayMembers = computed(() => {
  let members = detail.value.members || []
  if (memberSearch.value) {
    const q = memberSearch.value.toLowerCase()
    members = members.filter((m: any) => (m.memberName || '').toLowerCase().includes(q))
  }
  if (!showAllMembers.value && members.length > 12) {
    return members.slice(0, 12)
  }
  return members
})

function getColor(name: string) {
  const colors = ['#3370ff', '#7c3aed', '#0891b2', '#059669', '#d97706', '#dc2626', '#f77234', '#14c9c9']
  let hash = 0
  for (let i = 0; i < (name || '').length; i++) hash = name.charCodeAt(i) + ((hash << 5) - hash)
  return colors[Math.abs(hash) % colors.length]
}

function onAvatarClick(e: MouseEvent, m: any) {
  emit('show-profile', e, m.memberId)
}

function openMemberMenu(e: MouseEvent, m: any) {
  memberMenu.member = m
  memberMenu.x = e.clientX
  memberMenu.y = e.clientY
  memberMenu.visible = true
}
function closeMemberMenu() {
  memberMenu.visible = false
}

async function toggleAdmin(m: any) {
  if (!m) return
  const newRole = m.role === 'admin' ? 'member' : 'admin'
  try {
    await updateMemberRole(props.sessionId, m.memberId, newRole)
    m.role = newRole
    ElMessage.success(newRole === 'admin' ? '已设为管理员' : '已取消管理员')
  } catch (e: any) {
    ElMessage.error(e?.msg || '操作失败')
  }
  closeMemberMenu()
}

async function kickMember(m: any) {
  if (!m) return
  closeMemberMenu()
  try {
    await ElMessageBox.confirm(`确定将 ${m.memberName} 移出群聊？`, '移出群聊', { type: 'warning' })
    await removeMember(props.sessionId, m.memberId)
    detail.value.members = (detail.value.members || []).filter((x: any) => x.memberId !== m.memberId)
    detail.value.memberCount = detail.value.members.length
    ElMessage.success('已移出群聊')
    emit('updated')
  } catch {}
}

async function loadDetail() {
  if (!props.sessionId) return
  loading.value = true
  try {
    const res: any = await getSessionDetail(props.sessionId)
    detail.value = res.data || {}
    nameInput.value = detail.value.name || ''
    noticeInput.value = detail.value.notice || ''
    // 延迟赋值确保 computed myNickname 已更新
    nicknameInput.value = myNickname.value
  } catch { detail.value = {} }
  finally { loading.value = false }
}

async function saveName() {
  if (!nameInput.value.trim()) { editingName.value = false; return }
  if (nameInput.value.trim() === detail.value.name) { editingName.value = false; return }
  try {
    await updateGroupName(props.sessionId, nameInput.value.trim())
    detail.value.name = nameInput.value.trim()
    ElMessage.success('群名修改成功')
    emit('updated')
  } catch (e: any) { ElMessage.error(e?.msg || '修改失败') }
  editingName.value = false
}

async function saveNotice() {
  if (noticeInput.value === detail.value.notice) { editingNotice.value = false; return }
  try {
    await updateGroupNotice(props.sessionId, noticeInput.value)
    detail.value.notice = noticeInput.value
    ElMessage.success('群公告已更新')
  } catch (e: any) { ElMessage.error(e?.msg || '修改失败') }
  editingNotice.value = false
}

async function saveNickname() {
  const val = nicknameInput.value.trim()
  if (!val || val === myNickname.value) { editingNickname.value = false; return }
  try {
    await updateMemberNickname(props.sessionId, val)
    const me = (detail.value.members || []).find((m: any) => m.memberId === currentUserId.value)
    if (me) me.memberName = val
    ElMessage.success('群昵称修改成功')
    emit('updated')
  } catch (e: any) { ElMessage.error(e?.msg || '修改失败') }
  editingNickname.value = false
}

function onMuteChange(e: Event) {
  emit('update:muted', (e.target as HTMLInputElement).checked)
}
function onPinChange(e: Event) {
  emit('update:pinned', (e.target as HTMLInputElement).checked)
}

async function handleDissolve() {
  try {
    await ElMessageBox.confirm('确定解散该群聊？解散后无法恢复', '解散群聊', { type: 'warning' })
    await dissolveGroup(props.sessionId)
    ElMessage.success('群聊已解散')
    visible.value = false
    emit('quit')
  } catch {}
}

async function handleQuit() {
  try {
    await ElMessageBox.confirm('确定退出该群聊？', '退出群聊', { type: 'warning' })
    await quitGroup(props.sessionId)
    ElMessage.success('已退出群聊')
    visible.value = false
    emit('quit')
  } catch {}
}

function onPanelClick(e: MouseEvent) {
  // 点击面板内部任何区域关闭成员管理菜单（菜单本身用 @click.stop 阻止穿透）
  closeMemberMenu()
  // 阻止冒泡到 .im-app 的 closePopups（避免名片被关闭）
  e.stopPropagation()
}

function onEscKey(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    if (memberMenu.visible) {
      closeMemberMenu()
    } else {
      visible.value = false
    }
  }
}

watch(visible, (val) => {
  if (val) {
    showAllMembers.value = false; memberSearch.value = ''; loadDetail()
    document.addEventListener('keydown', onEscKey)
  } else {
    closeMemberMenu()
    document.removeEventListener('keydown', onEscKey)
  }
})
watch(() => props.sessionId, () => { if (visible.value) loadDetail() })

onMounted(() => document.addEventListener('click', closeMemberMenu))
onUnmounted(() => {
  document.removeEventListener('click', closeMemberMenu)
  document.removeEventListener('keydown', onEscKey)
})
</script>

<style scoped>
.group-panel {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  width: 340px;
  background: #fff;
  border-left: 1px solid #e8e8e8;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
  flex-shrink: 0;
  z-index: 60;
  box-shadow: -4px 0 24px rgba(0, 0, 0, 0.1);
}
.group-panel::-webkit-scrollbar { width: 4px; }
.group-panel::-webkit-scrollbar-thumb { background: transparent; }
.group-panel:hover::-webkit-scrollbar-thumb { background: #ddd; border-radius: 2px; }

.panel-slide-enter-active, .panel-slide-leave-active { transition: transform 0.2s ease, opacity 0.15s ease; }
.panel-slide-enter-from, .panel-slide-leave-to { transform: translateX(100%); opacity: 0; }

/* 头部 */
.panel-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 16px; border-bottom: 1px solid #f0f0f0; flex-shrink: 0;
}
.panel-header-title { font-size: 15px; font-weight: 600; color: #1d1d1d; }
.panel-close {
  width: 26px; height: 26px; display: flex; align-items: center; justify-content: center;
  border-radius: 50%; color: #86909c; cursor: pointer; font-size: 14px; transition: all .15s;
}
.panel-close:hover { background: #f2f3f5; color: #1d2129; }

/* 成员区 */
.panel-section { padding: 16px; }
.member-search { margin-bottom: 12px; }
.member-search-input {
  width: 100%; height: 32px; border: 1px solid #e8e8e8; border-radius: 4px;
  padding: 0 10px; font-size: 13px; outline: none; background: #f7f7f7; font-family: inherit;
}
.member-search-input:focus { border-color: #07c160; background: #fff; }

.member-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px 8px; }
.member-cell { display: flex; flex-direction: column; align-items: center; gap: 4px; cursor: default; }
.member-avatar-wrap { position: relative; }
.member-avatar {
  width: 44px; height: 44px; border-radius: 6px;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 14px; font-weight: 500; cursor: pointer;
}
.member-label { font-size: 11px; color: #666; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 56px; text-align: center; }
.add-btn { background: transparent !important; border: 1px dashed #ccc; color: #999; font-size: 22px; font-weight: 300; cursor: pointer; }
.add-btn:hover { border-color: #07c160; color: #07c160; }

.role-tag {
  position: absolute; bottom: -4px; left: 50%; transform: translateX(-50%);
  font-size: 9px; padding: 0 4px; border-radius: 3px; color: #fff; white-space: nowrap; line-height: 14px;
}
.owner-tag { background: #f77234; }
.admin-tag { background: #3370ff; }
.member-more-btn {
  position: absolute; top: -4px; right: -4px; width: 16px; height: 16px; border-radius: 50%;
  background: #fff; border: 1px solid #e8e8e8; color: #86909c; font-size: 11px; line-height: 14px;
  display: flex; align-items: center; justify-content: center; cursor: pointer;
}
.member-more-btn:hover { background: #f2f3f5; color: #3370ff; }

.member-more { text-align: center; font-size: 12px; color: #576b95; cursor: pointer; margin-top: 8px; }
.member-more:hover { color: #07c160; }

/* 分隔线 */
.panel-divider { height: 8px; background: #f5f5f5; }

/* 行项 */
.panel-row {
  padding: 14px 16px; display: flex; align-items: center; justify-content: space-between;
  border-bottom: 1px solid #f0f0f0; cursor: default;
}
.panel-row.clickable { cursor: pointer; }
.panel-row.clickable:hover { background: #f7f7f7; }
.row-title { font-size: 14px; color: #1d1d1d; }
.row-value { font-size: 13px; color: #999; max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.row-value.hint { font-size: 12px; color: #bbb; }
.row-arrow { font-size: 18px; color: #ccc; }
.row-edit { flex: 1; margin-left: 12px; }
.row-input { width: 100%; border: 1px solid #07c160; border-radius: 4px; padding: 4px 8px; font-size: 13px; outline: none; }
.row-textarea { width: 100%; border: 1px solid #07c160; border-radius: 4px; padding: 6px 8px; font-size: 13px; outline: none; resize: none; font-family: inherit; }

/* 开关 */
.switch { position: relative; display: inline-block; width: 40px; height: 22px; }
.switch input { opacity: 0; width: 0; height: 0; }
.slider {
  position: absolute; cursor: pointer; inset: 0; background: #ddd; border-radius: 22px; transition: 0.2s;
}
.slider::before {
  content: ''; position: absolute; width: 18px; height: 18px; left: 2px; bottom: 2px;
  background: #fff; border-radius: 50%; transition: 0.2s;
}
.switch input:checked + .slider { background: #07c160; }
.switch input:checked + .slider::before { transform: translateX(18px); }

/* 底部操作 */
.panel-action {
  padding: 16px; text-align: center; font-size: 14px; color: #fa5151;
  cursor: pointer; border-bottom: 1px solid #f0f0f0;
}
.panel-action:hover { background: #fef0f0; }

/* 成员管理浮层菜单 */
.member-menu {
  position: fixed; z-index: 3000; background: #fff; border-radius: 8px;
  box-shadow: 0 4px 20px rgba(0,0,0,.15); padding: 4px; min-width: 120px;
}
.member-menu-item {
  padding: 8px 14px; font-size: 13px; color: #1d2129; cursor: pointer; border-radius: 6px; white-space: nowrap;
}
.member-menu-item:hover { background: #f2f3f5; }
.member-menu-item.danger { color: #f53f3f; }
</style>
