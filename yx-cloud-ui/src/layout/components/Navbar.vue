<template>
  <div class="navbar" :class="'nav' + settingsStore.navType">
    <hamburger id="hamburger-container" :is-active="appStore.sidebar.opened" class="hamburger-container" @toggleClick="toggleSideBar" />
    <breadcrumb v-if="settingsStore.navType == 1" id="breadcrumb-container" class="breadcrumb-container" />
    <top-nav v-if="settingsStore.navType == 2" id="topmenu-container" class="topmenu-container" />
    <template v-if="settingsStore.navType == 3">
      <logo v-show="settingsStore.sidebarLogo" :collapse="false"></logo>
      <top-bar id="topbar-container" class="topbar-container" />
    </template>

    <div class="right-menu">
      <template v-if="appStore.device !== 'mobile'">
        <header-search id="header-search" class="right-menu-item hover-effect" />

        <el-tooltip content="源码地址" effect="dark" placement="bottom">
          <yx-git id="yx-git" class="right-menu-item hover-effect" style="display: none;" />
        </el-tooltip>

        <el-tooltip content="文档地址" effect="dark" placement="bottom">
          <yx-doc id="yx-doc" class="right-menu-item hover-effect" style="display: none;" />
        </el-tooltip>

        <screenfull id="screenfull" class="right-menu-item hover-effect" />

        <el-tooltip content="云文档" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect" @click="goCloudDoc">
            <svg-icon icon-class="cloud-doc" />
          </div>
        </el-tooltip>

        <el-tooltip content="即时通讯" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect im-chat-item" @click="goImChat">
            <el-badge :value="imUnreadCount" :hidden="imUnreadCount === 0" :max="99" class="im-badge">
              <el-icon :size="20"><ChatDotRound /></el-icon>
            </el-badge>
          </div>
        </el-tooltip>

        <el-tooltip content="主题模式" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect theme-switch-wrapper" @click="toggleTheme">
            <svg-icon v-if="settingsStore.isDark" icon-class="sunny" />
            <svg-icon v-if="!settingsStore.isDark" icon-class="moon" />
          </div>
        </el-tooltip>

        <el-tooltip content="布局大小" effect="dark" placement="bottom">
          <size-select id="size-select" class="right-menu-item hover-effect" />
        </el-tooltip>
      </template>

      <el-dropdown @command="handleCommand" class="avatar-container right-menu-item hover-effect" trigger="hover">
        <div class="avatar-wrapper">
          <img :src="userStore.avatar" class="user-avatar" />
          <span class="user-nickname"> {{ userStore.nickName }} </span>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <router-link to="/user/profile">
              <el-dropdown-item>个人中心</el-dropdown-item>
            </router-link>
            <el-dropdown-item command="setLayout" v-if="settingsStore.showSettings">
                <span>布局设置</span>
              </el-dropdown-item>
            <el-dropdown-item divided command="logout">
              <span>退出登录</span>
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import Breadcrumb from '@/components/Breadcrumb/index.vue'
import TopNav from '@/components/TopNav/index.vue'
import TopBar from './TopBar/index.vue'
import Logo from './Sidebar/Logo.vue'
import Hamburger from '@/components/Hamburger/index.vue'
import Screenfull from '@/components/Screenfull/index.vue'
import SizeSelect from '@/components/SizeSelect/index.vue'
import HeaderSearch from '@/components/HeaderSearch/index.vue'
import YxGit from '@/components/Yx/Git/index.vue'
import YxDoc from '@/components/Yx/Doc/index.vue'
import MessageBell from '@/components/MessageBell/index.vue'
import { ChatDotRound } from '@element-plus/icons-vue'
import { getSessionList } from '@/api/im/index'
import useAppStore from '@/store/modules/app'
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import { useRouter } from 'vue-router'

const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()
const settingsStore = useSettingsStore()

function goCloudDoc(): void {
  const route = router.resolve('/office-doc')
  window.open(route.href, '_blank')
}

// IM 未读数
const imUnreadCount = ref(0)
let imPollTimer: ReturnType<typeof setInterval> | null = null

async function fetchImUnread() {
  try {
    const res: any = await getSessionList()
    const data = res.data || res.rows || []
    imUnreadCount.value = data.reduce((sum: number, s: any) => sum + (s.unreadCount || 0), 0)
  } catch (e) {
    // 静默失败
  }
}

onMounted(() => {
  fetchImUnread()
  // 每 30 秒轮询一次 IM 未读数
  imPollTimer = setInterval(fetchImUnread, 30000)
})

onUnmounted(() => {
  if (imPollTimer) {
    clearInterval(imPollTimer)
    imPollTimer = null
  }
})

function goImChat(): void {
  const route = router.resolve('/im')
  window.open(route.href, '_blank')
}

function toggleSideBar(): void {
  appStore.toggleSideBar()
}

function handleCommand(command: string): void {
  switch (command) {
    case "setLayout":
      setLayout()
      break
    case "logout":
      logout()
      break
    default:
      break
  }
}

function logout(): void {
  ElMessageBox.confirm('确定注销并退出系统吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logOut().then(() => {
      location.href = '/index'
    })
  }).catch(() => { })
}

const emits = defineEmits(['setLayout'])
function setLayout(): void {
  emits('setLayout')
}

async function toggleTheme(event?: MouseEvent): Promise<void> {
  const x = event?.clientX || window.innerWidth / 2
  const y = event?.clientY || window.innerHeight / 2
  const wasDark = settingsStore.isDark

  const isReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches
  const isSupported = typeof (document as any).startViewTransition === 'function' && !isReducedMotion

  if (!isSupported) {
    settingsStore.toggleTheme()
    return
  }

  try {
    const transition = document.startViewTransition(async () => {
      await new Promise((resolve) => setTimeout(resolve, 10))
      settingsStore.toggleTheme()
      await nextTick()
    })
    await transition.ready

    const endRadius = Math.hypot(Math.max(x, window.innerWidth - x), Math.max(y, window.innerHeight - y))
    const clipPath = [`circle(0px at ${x}px ${y}px)`, `circle(${endRadius}px at ${x}px ${y}px)`]
    document.documentElement.animate(
      {
        clipPath: !wasDark ? [...clipPath].reverse() : clipPath
      }, {
        duration: 650,
        easing: "cubic-bezier(0.4, 0, 0.2, 1)",
        fill: "forwards",
        pseudoElement: !wasDark ? "::view-transition-old(root)" : "::view-transition-new(root)"
      }
    )
    await transition.finished
  } catch (error) {
    console.warn("View transition failed, falling back to immediate toggle:", error)
    settingsStore.toggleTheme()
  }
}
</script>

<style lang='scss' scoped>
.navbar.nav3 {
  .hamburger-container {
    display: none !important;
  }
}

.navbar {
  height: 56px;
  overflow: hidden;
  position: relative;
  background: #FFFFFF;
  border-bottom: 1px solid #F0F1F5;
  display: flex;
  align-items: center;
  // padding: 0 8px;
  box-sizing: border-box;

  .hamburger-container {
    line-height: 46px;
    height: 100%;
    cursor: pointer;
    transition: background 0.3s;
    -webkit-tap-highlight-color: transparent;
    display: flex;
    align-items: center;
    flex-shrink: 0;
    margin-right: 8px;

    &:hover {
      background: rgba(0, 0, 0, 0.025);
    }
  }

  .breadcrumb-container {
    flex-shrink: 0;

    :deep(.el-breadcrumb__inner) {
      color: #646A73;
    }

    :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
      color: #1F2329;
    }
  }

  .topmenu-container {
    position: absolute;
    left: 50px;
  }

  .topbar-container {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    overflow: hidden;
    margin-left: 8px;
  }

  .errLog-container {
    display: inline-block;
    vertical-align: top;
  }

  .right-menu {
    height: 100%;
    line-height: 56px;
    display: flex;
    align-items: center;
    margin-left: auto;
    padding-right: 12px;

    &:focus {
      outline: none;
    }

    .right-menu-item {
      display: inline-block;
      padding: 0 8px;
      height: 100%;
      font-size: 18px;
      color: #5a5e66;
      vertical-align: text-bottom;

      &.hover-effect {
        cursor: pointer;
        transition: background 0.3s;
        border-radius: 6px;

        &:hover {
          background: #F0F1F5;
        }
      }

      &.theme-switch-wrapper {
        display: flex;
        align-items: center;

        svg {
          transition: transform 0.3s;
          
          &:hover {
            transform: scale(1.15);
          }
        }
      }

      &.message-bell-item {
        display: flex;
        align-items: center;
        justify-content: center;
        padding: 0 4px;
        height: auto;
      }

      &.im-chat-item {
        display: flex;
        align-items: center;
        justify-content: center;
      }

      .el-icon {
        display: flex;
        align-items: center;
      }
    }

    .avatar-container {
      margin-right: 4px;
      margin-left: 12px;
      padding-right: 0px;
      border-radius: 8px;

      &:hover {
        background: #F0F1F5;
      }

      .avatar-wrapper {
        margin-top: 10px;
        right: 8px;
        position: relative;

        .user-avatar {
          cursor: pointer;
          width: 30px;
          height: 30px;
          margin-right: 8px;
          border-radius: 50%;
        }

        .user-nickname{
          position: relative;
          left: 0px;
          bottom: 10px;
          font-size: 14px;
          font-weight: bold;
        }

        i {
          cursor: pointer;
          position: absolute;
          right: -20px;
          top: 25px;
          font-size: 12px;
        }
      }
    }
  }
}

html.dark .navbar {
  background: #1A1A1A;
  border-bottom-color: #3A3A3A;

  .right-menu .right-menu-item.hover-effect:hover {
    background: #2A2A2A;
  }

  .avatar-container:hover {
    background: #2A2A2A !important;
  }

  .breadcrumb-container {
    :deep(.el-breadcrumb__inner) {
      color: #A6A6A6;
    }

    :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
      color: #E8E8E8;
    }
  }
}

.im-badge {
  :deep(.el-badge__content) {
    top: 4px;
    right: 2px;
  }
}
</style>
