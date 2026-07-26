<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form" :class="{ 'is-expanded': searchExpanded }">
         <el-form-item prop="operIp">
            <el-input
               v-model="queryParams.operIp"
               placeholder="请输入操作地址"
               clearable
               style="width: 240px;"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">操作地址</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="title">
            <el-input
               v-model="queryParams.title"
               placeholder="请输入系统模块"
               clearable
               style="width: 240px;"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">系统模块</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="operName" class="search-more">
            <el-input
               v-model="queryParams.operName"
               placeholder="请输入操作人员"
               clearable
               style="width: 240px;"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">操作人员</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="businessType" class="search-more">
            <el-select
               v-model="queryParams.businessType"
               placeholder="操作类型"
               clearable
               style="width: 240px"
            >
               <template #prefix><span class="search-label">类型</span></template>
               <el-option
                  v-for="dict in sys_oper_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item prop="status" class="search-more">
            <el-select
               v-model="queryParams.status"
               placeholder="操作状态"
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
               <template #prefix><span class="search-label">操作时间</span></template>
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
         <el-button plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:operlog:remove']">删除</el-button>
         <el-button plain icon="Delete" @click="handleClean" v-hasPermi="['system:operlog:remove']">清空</el-button>
         <el-button plain icon="Download" @click="handleExport" v-hasPermi="['system:operlog:export']">导出</el-button>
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

      <el-table ref="operlogRef" v-loading="loading" :data="operlogList" @selection-change="handleSelectionChange" :default-sort="defaultSort" @sort-change="handleSortChange" height="500">
         <el-table-column type="selection" width="50" align="center" fixed="left" />
         <el-table-column label="日志编号" align="right" prop="operId" v-if="columns.operId.visible" width="100" :show-overflow-tooltip="true" />
         <el-table-column label="系统模块" align="left" prop="title" v-if="columns.title.visible" width="150" :show-overflow-tooltip="true" fixed="left" />
         <el-table-column label="操作类型" align="center" prop="businessType" v-if="columns.businessType.visible" width="120">
            <template #default="scope">
               <dict-tag :options="sys_oper_type" :value="scope.row.businessType" />
            </template>
         </el-table-column>
         <el-table-column label="请求方式" align="left" prop="requestMethod" v-if="columns.requestMethod.visible" width="120" :show-overflow-tooltip="true" />
         <el-table-column label="操作人员" align="left" width="110" prop="operName" v-if="columns.operName.visible" :show-overflow-tooltip="true" sortable="custom" :sort-orders="['descending', 'ascending']" />
         <el-table-column label="操作地址" align="left" prop="operIp" v-if="columns.operIp.visible" width="130" :show-overflow-tooltip="true" />
         <el-table-column label="操作状态" align="center" prop="status" v-if="columns.status.visible" width="100">
            <template #default="scope">
               <dict-tag :options="sys_common_status" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column label="操作日期" align="center" prop="operTime" v-if="columns.operTime.visible" width="180" sortable="custom" :sort-orders="['descending', 'ascending']">
            <template #default="scope">
               <span>{{ parseTime(scope.row.operTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="消耗时间" align="right" prop="costTime" v-if="columns.costTime.visible" width="110" :show-overflow-tooltip="true" sortable="custom" :sort-orders="['descending', 'ascending']">
            <template #default="scope">
               <span>{{ scope.row.costTime }}毫秒</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" align="center" width="100" class-name="small-padding fixed-width" fixed="right">
            <template #default="scope">
               <el-button link type="primary" @click="handleView(scope.row, scope.index)" v-hasPermi="['system:operlog:query']">详细</el-button>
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

      <!-- 操作日志详细 -->
      <el-dialog title="操作日志详细" v-model="open" width="800px" append-to-body>
         <el-form :model="form" label-width="100px">
            <el-row>
               <el-col :span="12">
                  <el-form-item label="操作模块：">{{ form.title }} / {{ typeFormat(form) }}</el-form-item>
                  <el-form-item
                    label="登录信息："
                  >{{ form.operName }} / {{ form.operIp }} </el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="请求地址：">{{ form.operUrl }}</el-form-item>
                  <el-form-item label="请求方式：">{{ form.requestMethod }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="操作方法：">{{ form.method }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="请求参数：" style="word-break: break-all; white-space: pre-wrap;">{{ form.operParam }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="返回参数：">{{ form.jsonResult }}</el-form-item>
               </el-col>
               <el-col :span="8">
                  <el-form-item label="操作状态：">
                     <div v-if="form.status === 0">正常</div>
                     <div v-else-if="form.status === 1">失败</div>
                  </el-form-item>
               </el-col>
               <el-col :span="8">
                  <el-form-item label="消耗时间：">{{ form.costTime }}毫秒</el-form-item>
               </el-col>
               <el-col :span="8">
                  <el-form-item label="操作时间：">{{ parseTime(form.operTime) }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="异常信息：" v-if="form.status === 1">{{ form.errorMsg }}</el-form-item>
               </el-col>
            </el-row>
         </el-form>
         <template #footer>
            <div class="dialog-footer">
               <el-button @click="open = false">关 闭</el-button>
            </div>
         </template>
      </el-dialog>
   </div>
</template>

<script setup lang="ts" name="Operlog">
import { list, delOperlog, cleanOperlog } from "@/api/system/operlog"
import type { SysOperLog, OperlogQueryParams } from '@/types/api/system/operlog'

const { proxy } = getCurrentInstance()
const { sys_oper_type, sys_common_status } = proxy.useDict("sys_oper_type", "sys_common_status")

const operlogList = ref<SysOperLog[]>([])
const open = ref<boolean>(false)
const loading = ref<boolean>(true)
const searchExpanded = ref<boolean>(false)
const ids = ref<number[]>([])
const single = ref<boolean>(true)
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const title = ref<string>("")
const dateRange = ref<string[]>([])
const defaultSort = ref({ prop: "operTime", order: "descending" })

const columns = reactive<Record<string, { label: string; visible: boolean }>>({
  operId: { label: '日志编号', visible: true },
  title: { label: '系统模块', visible: true },
  businessType: { label: '操作类型', visible: true },
  requestMethod: { label: '请求方式', visible: true },
  operName: { label: '操作人员', visible: true },
  operIp: { label: '操作地址', visible: true },
  status: { label: '操作状态', visible: true },
  operTime: { label: '操作日期', visible: true },
  costTime: { label: '消耗时间', visible: true },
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

const data = reactive({
  form: {} as SysOperLog,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    operIp: undefined,
    title: undefined,
    operName: undefined,
    businessType: undefined,
    status: undefined
  } as OperlogQueryParams
})

const { queryParams, form } = toRefs(data)

/** 查询登录日志 */
function getList() {
  loading.value = true
  list(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
    operlogList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 操作日志类型字典翻译 */
function typeFormat(row: SysOperLog): string {
  return proxy.selectDictLabel(sys_oper_type.value, row.businessType!)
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
  proxy.$refs["operlogRef"].sort(defaultSort.value.prop, defaultSort.value.order)
}

/** 多选框选中数据 */
function handleSelectionChange(selection: SysOperLog[]) {
  ids.value = selection.map(item => item.operId!)
  multiple.value = !selection.length
}

/** 排序触发事件 */
function handleSortChange(column: any) {
  queryParams.value.orderByColumn = column.prop
  queryParams.value.isAsc = column.order
  getList()
}

/** 详细按钮操作 */
function handleView(row: SysOperLog) {
  open.value = true
  form.value = row
}

/** 删除按钮操作 */
function handleDelete(row?: SysOperLog) {
  const operIds = row?.operId || ids.value
  proxy.$modal.confirm('是否确认删除日志编号为"' + operIds + '"的数据项?').then(function () {
    return delOperlog(operIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 清空按钮操作 */
function handleClean() {
  proxy.$modal.confirm("是否确认清空所有操作日志数据项?").then(function () {
    return cleanOperlog()
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("清空成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download("system/operlog/export",{
    ...queryParams.value,
  }, `config_${new Date().getTime()}.xlsx`)
}

getList()
</script>
