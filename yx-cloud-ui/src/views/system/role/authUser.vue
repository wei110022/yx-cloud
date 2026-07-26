
<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form">
         <el-form-item prop="userName">
            <el-input
               v-model="queryParams.userName"
               placeholder="请输入用户名称"
               clearable
               style="width: 240px"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">用户名称</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="phonenumber">
            <el-input
               v-model="queryParams.phonenumber"
               placeholder="请输入手机号码"
               clearable
               style="width: 240px"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">手机号码</span></template>
            </el-input>
         </el-form-item>
         <el-form-item class="search-actions">
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         </el-form-item>
      </el-form>

      <div class="table-actions">
         <el-button type="primary" plain icon="Plus" @click="openSelectUser" v-hasPermi="['system:role:add']">添加用户</el-button>
         <el-button type="danger" plain icon="CircleClose" :disabled="multiple" @click="cancelAuthUserAll" v-hasPermi="['system:role:remove']">批量取消授权</el-button>
         <el-button plain icon="Close" @click="handleClose">关闭</el-button>
         <el-dropdown trigger="click" :hide-on-click="false" class="table-actions-right">
            <el-button plain icon="Setting">列表设置</el-button>
            <template #dropdown>
               <el-dropdown-menu>
                  <el-dropdown-item>
                     <el-checkbox :indeterminate="colIndeterminate" v-model="colCheckAll" @change="toggleColCheckAll">列展示</el-checkbox>
                  </el-dropdown-item>
                  <div style="width:90%;height:1px;background:#ccc;margin:3px auto;"></div>
                  <el-dropdown-item v-for="(item, key) in columns" :key="key">
                     <el-checkbox v-model="item.visible" :label="item.label" />
                  </el-dropdown-item>
               </el-dropdown-menu>
            </template>
         </el-dropdown>
      </div>

      <el-table v-loading="loading" :data="userList" @selection-change="handleSelectionChange" height="500">
         <el-table-column type="selection" width="50" align="center" fixed="left" />
         <el-table-column label="用户名称" prop="userName" v-if="columns.userName.visible" :show-overflow-tooltip="true" width="120" align="left" fixed="left" />
         <el-table-column label="用户昵称" prop="nickName" v-if="columns.nickName.visible" :show-overflow-tooltip="true" width="120" align="left" />
         <el-table-column label="邮箱" prop="email" v-if="columns.email.visible" :show-overflow-tooltip="true" min-width="180" align="left" />
         <el-table-column label="手机" prop="phonenumber" v-if="columns.phonenumber.visible" :show-overflow-tooltip="true" width="130" align="right" />
         <el-table-column label="状态" align="center" prop="status" v-if="columns.status.visible" width="80">
            <template #default="scope">
               <dict-tag :options="sys_normal_disable" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column label="创建时间" align="center" prop="createTime" v-if="columns.createTime.visible" width="170" :show-overflow-tooltip="true">
            <template #default="scope">
               <span>{{ parseTime(scope.row.createTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="120" fixed="right">
            <template #default="scope">
               <el-button link type="primary" @click="cancelAuthUser(scope.row)" v-hasPermi="['system:role:remove']">取消授权</el-button>
            </template>
         </el-table-column>
      </el-table>

      <pagination
         v-show="total > 0"
         :total="total"
         v-model:page="queryParams.pageNum"
         v-model:limit="queryParams.pageSize"
         @pagination="getList"
      />
      <select-user ref="selectRef" :roleId="queryParams.roleId" @ok="handleQuery" />
   </div>
</template>

<script setup lang="ts" name="AuthUser">
import selectUser from "./selectUser.vue"
import { allocatedUserList, authUserCancel, authUserCancelAll } from "@/api/system/role"
import type { SysUser, AuthUserQueryParams } from '@/types/api/system/user'

const route = useRoute()
const { proxy } = getCurrentInstance()
const { sys_normal_disable } = proxy.useDict("sys_normal_disable")

const userList = ref<SysUser[]>([])
const loading = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const userIds = ref<number[]>([])

// 列显隐信息
const columns = ref<Record<string, { label: string; visible: boolean }>>({
  userName: { label: '用户名称', visible: true },
  nickName: { label: '用户昵称', visible: true },
  email: { label: '邮箱', visible: true },
  phonenumber: { label: '手机', visible: true },
  status: { label: '状态', visible: true },
  createTime: { label: '创建时间', visible: true }
})

const queryParams = reactive<AuthUserQueryParams>({
  pageNum: 1,
  pageSize: 10,
  roleId: route.params.roleId,
  userName: undefined,
  phonenumber: undefined,
})

/** 列显隐全选/半选 */
const colCheckAll = computed({
  get: () => Object.values(columns.value).every(col => col.visible),
  set: () => {}
})
const colIndeterminate = computed(() => {
  const vals = Object.values(columns.value)
  return vals.some(col => col.visible) && !vals.every(col => col.visible)
})
function toggleColCheckAll() {
  const newVal = !colCheckAll.value
  Object.values(columns.value).forEach(col => { col.visible = newVal })
}

/** 查询授权用户列表 */
function getList() {
  loading.value = true
  allocatedUserList(queryParams).then(response => {
    userList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 返回按钮 */
function handleClose() {
  const obj = { path: "/system/role" }
  proxy.$tab.closeOpenPage(obj)
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysUser[]) {
  userIds.value = selection.map(item => item.userId!)
  multiple.value = !selection.length
}

/** 打开授权用户表弹窗 */
function openSelectUser() {
  proxy.$refs["selectRef"].show()
}

/** 取消授权按钮操作 */
function cancelAuthUser(row: SysUser) {
  proxy.$modal.confirm('确认要取消该用户"' + row.userName + '"角色吗？').then(function () {
    return authUserCancel({ userId: row.userId!, roleId: queryParams.roleId })
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("取消授权成功")
  }).catch(() => {})
}

/** 批量取消授权按钮操作 */
function cancelAuthUserAll() {
  const roleId = queryParams.roleId
  const uIds = userIds.value.join(",")
  proxy.$modal.confirm("是否取消选中用户授权数据项?").then(function () {
    return authUserCancelAll({ roleId: roleId, userIds: uIds })
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("取消授权成功")
  }).catch(() => {})
}

getList()
</script>
