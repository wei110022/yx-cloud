import { createWebHistory, createRouter } from 'vue-router'
/* Layout */
import Layout from '@/layout/index.vue'

/**
 * Note: 路由配置项
 *
 * hidden: true                     // 当设置 true 的时候该路由不会再侧边栏出现 如401，login等页面，或者如一些编辑页面/edit/1
 * alwaysShow: true                 // 当你一个路由下面的 children 声明的路由大于1个时，自动会变成嵌套的模式--如组件页面
 *                                  // 只有一个时，会将那个子路由当做根路由显示在侧边栏--如引导页面
 *                                  // 若你想不管路由下面的 children 声明的个数都显示你的根路由
 *                                  // 你可以设置 alwaysShow: true，这样它就会忽略之前定义的规则，一直显示根路由
 * redirect: noRedirect             // 当设置 noRedirect 的时候该路由在面包屑导航中不可被点击
 * name:'router-name'               // 设定路由的名字，一定要填写不然使用<keep-alive>时会出现各种问题
 * query: '{"id": 1, "name": "yx"}' // 访问路由的默认传递参数
 * roles: ['admin', 'common']       // 访问路由的角色权限
 * permissions: ['a:a:a', 'b:b:b']  // 访问路由的菜单权限
 * meta : {
    noCache: true                   // 如果设置为true，则不会被 <keep-alive> 缓存(默认 false)
    title: 'title'                  // 设置该路由在侧边栏和面包屑中展示的名字
    icon: 'svg-name'                // 设置该路由的图标，对应路径src/assets/icons/svg
    breadcrumb: false               // 如果设置为false，则不会在breadcrumb面包屑中显示
    activeMenu: '/system/user'      // 当路由设置了该属性，则会高亮相对应的侧边栏。
  }
 */

// 公共路由
export const constantRoutes = [
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/redirect/index.vue')
      }
    ]
  },
  {
    path: '/login',
    component: () => import('@/views/login.vue'),
    hidden: true
  },
  {
    path: '/register',
    component: () => import('@/views/register.vue'),
    hidden: true
  },
  {
    path: '/401',
    component: () => import('@/views/error/401.vue'),
    hidden: true
  },
  {
    path: '/',
    component: Layout,
    redirect: '/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/index.vue'),
        name: 'Dashboard',
        meta: { title: '首页', icon: 'dashboard', affix: true }
      }
    ]
  },
  {
    path: '/user',
    component: Layout,
    hidden: true,
    redirect: 'noredirect',
    children: [
      {
        path: 'profile/:activeTab?',
        component: () => import('@/views/system/user/profile/index.vue'),
        name: 'Profile',
        meta: { title: '个人中心', icon: 'user' }
      }
    ]
  },
  {
    path: '/form',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'index',
        component: () => import('@/views/form/index.vue'),
        name: 'FormIndex',
        meta: { title: '表单管理', icon: 'form' }
      },
      {
        path: 'designer',
        component: () => import('@/views/form/designer/index.vue'),
        name: 'FormDesigner',
        meta: { title: '表单设计', activeMenu: '/form/index' }
      },
      {
        path: 'designer/:id',
        component: () => import('@/views/form/designer/index.vue'),
        name: 'FormDesignerEdit',
        meta: { title: '编辑表单', activeMenu: '/form/index' }
      },
      {
        path: 'data/:formDefinitionId',
        component: () => import('@/views/form/data/index.vue'),
        name: 'FormData',
        meta: { title: '表单数据', activeMenu: '/form/index' }
      }
    ]
  },
  {
    path: '/approval',
    component: Layout,
    hidden: true,
    redirect: '/approval/center',
    children: [
      {
        path: 'center',
        component: () => import('@/views/approval/index.vue'),
        name: 'ApprovalCenter',
        meta: { title: '审批中心', icon: 'check', affix: false }
      },
      {
        path: 'launch',
        component: () => import('@/views/approval/launch/index.vue'),
        name: 'LaunchApplication',
        meta: { title: '发起申请', icon: 'plus', affix: false }
      }
    ]
  },
  {
    path: '/message',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'center',
        component: () => import('@/views/message/center.vue'),
        name: 'MessageCenter',
        meta: { title: '消息中心', icon: 'email', affix: false }
      }
    ]
  },
  {
    path: '/im',
    component: () => import('@/views/im/index.vue'),
    name: 'ImChat',
    hidden: true,
    meta: { title: '即时通讯' }
  },
  {
    path: '/cloud-doc',
    component: () => import('@/views/document/index.vue'),
    name: 'CloudDocument',
    hidden: true,
    meta: { title: '云文档', icon: 'cloud-doc' }
  },
  {
    path: '/cloud-doc/editor/:id',
    component: () => import('@/views/document/editor.vue'),
    name: 'CloudDocEditor',
    hidden: true,
    meta: { title: '文档编辑', icon: 'cloud-doc' }
  },
  {
    path: '/office-doc',
    component: () => import('@/views/document/office-index.vue'),
    name: 'OfficeDocument',
    hidden: true,
    meta: { title: '云文档', icon: 'cloud-doc' }
  },
  {
    path: '/office-doc/editor/:id',
    component: () => import('@/views/document/office-editor.vue'),
    name: 'OfficeDocEditor',
    hidden: true,
    meta: { title: '文档编辑', icon: 'cloud-doc' }
  }
]

// 动态路由，基于用户权限动态去加载
export const dynamicRoutes = [
  // 设计器全屏路由（新窗口打开，不带 Layout）
  {
    path: '/flowable/designer-fullscreen',
    hidden: true,
    permissions: ['flowable:model:edit'],
    children: [
      {
        path: 'bpmn-editor',
        component: () => import('@/views/flowable/designer/bpmn-editor.vue'),
        name: 'BpmnEditorFullscreen',
        meta: { title: '流程设计器', noCache: true }
      },
      {
        path: 'bpmn-editor-v2',
        component: () => import('@/views/flowable/designer/bpmn-editor-v2.vue'),
        name: 'BpmnEditorV2Fullscreen',
        meta: { title: '增强版设计器', noCache: true }
      }
    ]
  },
  // 设计器内嵌路由（保留兼容，带 Layout）
  {
    path: '/flowable/designer',
    component: Layout,
    hidden: true,
    permissions: ['flowable:model:edit'],
    children: [
      {
        path: 'bpmn-editor',
        component: () => import('@/views/flowable/designer/bpmn-editor.vue'),
        name: 'BpmnEditor',
        meta: { title: '流程设计器', noCache: true }
      },
      {
        path: 'bpmn-editor-v2',
        component: () => import('@/views/flowable/designer/bpmn-editor-v2.vue'),
        name: 'BpmnEditorV2',
        meta: { title: '增强版设计器', noCache: true }
      }
    ]
  },
  {
    path: '/system/user-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:user:edit'],
    children: [
      {
        path: 'role/:userId(\\d+)',
        component: () => import('@/views/system/user/authRole.vue'),
        name: 'AuthRole',
        meta: { title: '分配角色', activeMenu: '/system/user' }
      }
    ]
  },
  {
    path: '/system/role-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:role:edit'],
    children: [
      {
        path: 'user/:roleId(\\d+)',
        component: () => import('@/views/system/role/authUser.vue'),
        name: 'AuthUser',
        meta: { title: '分配用户', activeMenu: '/system/role' }
      }
    ]
  },
  {
    path: '/system/dict-data',
    component: Layout,
    hidden: true,
    permissions: ['system:dict:list'],
    children: [
      {
        path: 'index/:dictId(\\d+)',
        component: () => import('@/views/system/dict/data.vue'),
        name: 'Data',
        meta: { title: '字典数据', activeMenu: '/system/dict' }
      }
    ]
  },
  {
    path: '/monitor/job-log',
    component: Layout,
    hidden: true,
    permissions: ['monitor:job:list'],
    children: [
      {
        path: 'index/:jobId(\\d+)',
        component: () => import('@/views/monitor/job/log.vue'),
        name: 'JobLog',
        meta: { title: '调度日志', activeMenu: '/monitor/job' }
      }
    ]
  },
  {
    path: '/tool/gen-edit',
    component: Layout,
    hidden: true,
    permissions: ['tool:gen:edit'],
    children: [
      {
        path: 'index/:tableId(\\d+)',
        component: () => import('@/views/tool/gen/editTable.vue'),
        name: 'GenEdit',
        meta: { title: '修改生成配置', activeMenu: '/tool/gen' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes: constantRoutes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  },
})

export default router
