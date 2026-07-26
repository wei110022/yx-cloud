<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form" :class="{ 'is-expanded': searchExpanded }">
         <el-form-item prop="ipaddr">
            <el-input
               v-model="queryParams.ipaddr"
               placeholder="请输入登录地址"
               clearable
               style="width: 240px;"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">登录地址</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="userName">
            <el-input
               v-model="queryParams.userName"
               placeholder="请输入用户名称"
               clearable
               style="width: 240px;"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">用户名称</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="status" class="search-more">
            <el-select
               v-model="queryParams.status"
               placeholder="登录状态"
               clearable
               style="width: 240px"
            >
               <template #prefix><span class="search-label">状态</span></template>
               <el-option
                  v-for="dict in sys_common_status"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item style="width: 308px" class="search-more">
            <el-date-picker
               v-model="dateRange"
               value-format="YYYY-MM-DD HH:mm:ss"
               type="daterange"
               range-separator="-"
               start-placeholder="开始日期"
               end-placeholder="结束日期"
               :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
            >
               <template #prefix><span class="search-label">登录时间</span></template>
            </el-date-picker>
         </el-form-item>
         <el-form-item class="search-actions">
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            <el-button link type="primary" class="expand-btn" @click="searchExpanded = !searchExpanded">
               {{ searchExpanded ? '收起' : '展开' }}
               <el-icon class="el-icon--right"><component :is="searchExpanded ? 'ArrowUp' : 'ArrowDown'" /></el-icon>
            </el-button>
         </el-form-item>
      </el-form>

      <div class="table-actions">
         <el-button plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:logininfor:remove']">删除</el-button>
         <el-button plain icon="Delete" @click="handleClean" v-hasPermi="['system:logininfor:remove']">清空</el-button>
         <el-button plain icon="Unlock" :disabled="single" @click="handleUnlock" v-hasPermi="['system:logininfor:unlock']">解锁</el-button>
         <el-button plain icon="Download" @click="handleExport" v-hasPermi="['system:logininfor:export']">导出</el-button>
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

      <el-table ref="logininforRef" v-loading="loading" :data="logininforList" @selection-change="handleSelectionChange" :default-sort="defaultSort" @sort-change="handleSortChange" height="500">
         <el-table-column type="selection" width="50" align="center" fixed="left" />
         <el-table-column label="访问编号" align="right" prop="infoId" v-if="columns.infoId.visible" width="100" :show-overflow-tooltip="true" />
         <el-table-column label="用户名称" align="left" prop="userName" v-if="columns.userName.visible" width="120" :show-overflow-tooltip="true" sortable="custom" :sort-orders="['descending', 'ascending']" fixed="left" />
         <el-table-column label="登录状态" align="center" prop="status" v-if="columns.status.visible" width="100">
            <template #default="scope">
               <dict-tag :options="sys_common_status" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column label="描述" align="left" prop="msg" v-if="columns.msg.visible" min-width="200" :show-overflow-tooltip="true" />
         <el-table-column label="访问时间" align="center" prop="accessTime" v-if="columns.accessTime.visible" sortable="custom" :sort-orders="['descending', 'ascending']" width="180">
            <template #default="scope">
               <span>{{ parseTime(scope.row.accessTime) }}</span>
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
   </div>
</template>

<script setup lang="ts" name="Logininfor">
import { list, delLogininfor, cleanLogininfor, unlockLogininfor } from "@/api/system/logininfor"
import type { SysLogininfor, LogininforQueryParams } from '@/types/api/system/logininfor'

const { proxy } = getCurrentInstance()
const { sys_common_status } = proxy.useDict("sys_common_status")

const logininforList = ref<SysLogininfor[]>([])
const loading = ref<boolean>(true)
const searchExpanded = ref<boolean>(false)
const ids = ref<number[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const selectName = ref<string[]>([])
const total = ref<number>(0)
const dateRange = ref<string[]>([])
const defaultSort = ref({ prop: "accessTime", order: "descending" })

const columns = reactive<Record<string, { label: string; visible: boolean }>>({
  infoId: { label: '访问编号', visible: true },
  userName: { label: '用户名称', visible: true },
  status: { label: '登录状态', visible: true },
  msg: { label: '描述', visible: true },
  accessTime: { label: '访问时间', visible: true },
})

const colCheckAll = computed({
  get() {
    return Object.values(columns).every(col => col.visible)
  },
  set(val: boolean) {
    Object.values(columns).forEach(col => col.visible = val)
  }
})

const colIndeterminate = computed(() => {
  const vals = Object.values(columns)
  const checkedCount = vals.filter(col => col.visible).length
  return checkedCount > 0 && checkedCount < vals.length
})

function toggleColCheckAll(val: boolean) {
  Object.values(columns).forEach(col => col.visible = val)
}

// 查询参数
const queryParams = ref<LogininforQueryParams>({
  pageNum: 1,
  pageSize: 10,
  ipaddr: undefined,
  userName: undefined,
  status: undefined,
  orderByColumn: undefined,
  isAsc: undefined
})

/** 查询登录日志列表 */
function getList() {
  loading.value = true
  list(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
    logininforList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = []
  proxy.resetForm("queryRef")
  queryParams.value.pageNum = 1
  proxy.$refs["logininforRef"].sort(defaultSort.value.prop, defaultSort.value.order)
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysLogininfor[]) {
  ids.value = selection.map(item => item.infoId!)
  multiple.value = !selection.length
  single.value = selection.length != 1
  selectName.value = selection.map(item => item.userName!)
}

/** 排序触发事件 */
function handleSortChange(column: any) {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 删除按钮操作 */
function handleDelete(row?: SysLogininfor) {
  const infoIds = row?.infoId || ids.value
  proxy.$modal.confirm('是否确认删除访问编号为"' + infoIds + '"的数据项?').then(function () {
    return delLogininfor(infoIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 清空按钮操作 */
function handleClean() {
  proxy.$modal.confirm("是否确认清空所有登录日志数据项?").then(function () {
    return cleanLogininfor()
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("清空成功")
  }).catch(() => {})
}

/** 解锁按钮操作 */
function handleUnlock() {
  const username = selectName.value
  proxy.$modal.confirm('是否确认解锁用户"' + username + '"数据项?').then(function () {
    return unlockLogininfor(username)
  }).then(() => {
    proxy.$modal.msgSuccess("用户" + username + "解锁成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download("system/logininfor/export", {
    ...queryParams.value,
  }, `logininfor_${new Date().getTime()}.xlsx`)
}

getList()
</script>
