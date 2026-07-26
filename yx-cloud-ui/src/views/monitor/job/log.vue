<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form" :class="{ 'is-expanded': searchExpanded }">
         <el-form-item prop="jobName">
            <el-input
               v-model="queryParams.jobName"
               placeholder="请输入任务名称"
               clearable
               style="width: 240px"
               @keyup.enter="handleQuery"
            >
               <template #prefix><span class="search-label">任务名称</span></template>
            </el-input>
         </el-form-item>
         <el-form-item prop="jobGroup">
            <el-select
               v-model="queryParams.jobGroup"
               placeholder="请选择任务组名"
               clearable
               style="width: 240px"
            >
               <template #prefix><span class="search-label">任务组名</span></template>
               <el-option
                  v-for="dict in sys_job_group"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item prop="status" class="search-more">
            <el-select
               v-model="queryParams.status"
               placeholder="请选择执行状态"
               clearable
               style="width: 240px"
            >
               <template #prefix><span class="search-label">执行状态</span></template>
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
               value-format="YYYY-MM-DD"
               type="daterange"
               range-separator="-"
               start-placeholder="开始日期"
               end-placeholder="结束日期"
            >
               <template #prefix><span class="search-label">执行时间</span></template>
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
         <el-button plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['monitor:job:remove']">删除</el-button>
         <el-button plain icon="Delete" @click="handleClean" v-hasPermi="['monitor:job:remove']">清空</el-button>
         <el-button plain icon="Download" @click="handleExport" v-hasPermi="['monitor:job:export']">导出</el-button>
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

      <el-table v-loading="loading" :data="jobLogList" @selection-change="handleSelectionChange" height="500">
         <el-table-column type="selection" width="50" align="center" fixed="left" />
         <el-table-column label="日志编号" align="right" prop="jobLogId" v-if="columns.jobLogId.visible" width="100" :show-overflow-tooltip="true" />
         <el-table-column label="任务名称" align="left" prop="jobName" v-if="columns.jobName.visible" width="150" :show-overflow-tooltip="true" fixed="left" />
         <el-table-column label="任务组名" align="center" prop="jobGroup" v-if="columns.jobGroup.visible" width="120" :show-overflow-tooltip="true">
            <template #default="scope">
               <dict-tag :options="sys_job_group" :value="scope.row.jobGroup" />
            </template>
         </el-table-column>
         <el-table-column label="调用目标字符串" align="left" prop="invokeTarget" v-if="columns.invokeTarget.visible" width="200" :show-overflow-tooltip="true" />
         <el-table-column label="日志信息" align="left" prop="jobMessage" v-if="columns.jobMessage.visible" min-width="200" :show-overflow-tooltip="true" />
         <el-table-column label="执行状态" align="center" prop="status" v-if="columns.status.visible" width="100">
            <template #default="scope">
               <dict-tag :options="sys_common_status" :value="scope.row.status" />
            </template>
         </el-table-column>
         <el-table-column label="执行时间" align="center" prop="createTime" v-if="columns.createTime.visible" width="180">
            <template #default="scope">
               <span>{{ parseTime(scope.row.createTime) }}</span>
            </template>
         </el-table-column>
         <el-table-column label="操作" align="center" width="100" class-name="small-padding fixed-width" fixed="right">
            <template #default="scope">
               <el-button link type="primary" @click="handleView(scope.row)" v-hasPermi="['monitor:job:query']">详细</el-button>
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

      <!-- 调度日志详细 -->
      <el-dialog title="调度日志详细" v-model="open" width="700px" append-to-body>
         <el-form :model="form" label-width="100px">
            <el-row>
               <el-col :span="12">
                  <el-form-item label="日志序号：">{{ form.jobLogId }}</el-form-item>
                  <el-form-item label="任务名称：">{{ form.jobName }}</el-form-item>
               </el-col>
               <el-col :span="12">
                  <el-form-item label="任务分组：">{{ form.jobGroup }}</el-form-item>
                  <el-form-item label="执行时间：">{{ form.createTime }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="调用方法：">{{ form.invokeTarget }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="日志信息：">{{ form.jobMessage }}</el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="执行状态：">
                     <div v-if="form.status == 0">正常</div>
                     <div v-else-if="form.status == 1">失败</div>
                  </el-form-item>
               </el-col>
               <el-col :span="24">
                  <el-form-item label="异常信息：" v-if="form.status == 1">{{ form.exceptionInfo }}</el-form-item>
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

<script setup lang="ts" name="JobLog">
import { getJob } from "@/api/monitor/job"
import { listJobLog, delJobLog, cleanJobLog } from "@/api/monitor/jobLog"
import type { SysJobLog, JobLogQueryParams } from '@/types/api/monitor/jobLog'
import type { SysJob } from '@/types/api/monitor/job'

const { proxy } = getCurrentInstance()
const { sys_common_status, sys_job_group } = proxy.useDict("sys_common_status", "sys_job_group")

const jobLogList = ref<SysJobLog[]>([])
const open = ref<boolean>(false)
const loading = ref<boolean>(true)
const searchExpanded = ref<boolean>(false)
const ids = ref<number[]>([])
const multiple = ref<boolean>(true)
const total = ref<number>(0)
const dateRange = ref<string[]>([])
const route = useRoute()

const columns = reactive<Record<string, { label: string; visible: boolean }>>({
  jobLogId: { label: '日志编号', visible: true },
  jobName: { label: '任务名称', visible: true },
  jobGroup: { label: '任务组名', visible: true },
  invokeTarget: { label: '调用目标字符串', visible: true },
  jobMessage: { label: '日志信息', visible: true },
  status: { label: '执行状态', visible: true },
  createTime: { label: '执行时间', visible: true },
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
  form: {} as SysJobLog,
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    jobName: undefined,
    jobGroup: undefined,
    status: undefined
  } as JobLogQueryParams
})

const { queryParams, form } = toRefs(data)

/** 查询调度日志列表 */
function getList() {
  loading.value = true
  listJobLog(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
    jobLogList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

// 返回按钮
function handleClose() {
  const obj = { path: "/monitor/job" }
  proxy.$tab.closeOpenPage(obj)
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
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection: SysJobLog[]) {
  ids.value = selection.map(item => item.jobLogId!)
  multiple.value = !selection.length
}

/** 详细按钮操作 */
function handleView(row: SysJobLog) {
  open.value = true
  form.value = row
}

/** 删除按钮操作 */
function handleDelete() {
  proxy.$modal.confirm('是否确认删除调度日志编号为"' + ids.value + '"的数据项?').then(function () {
    return delJobLog(ids.value)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 清空按钮操作 */
function handleClean() {
  proxy.$modal.confirm("是否确认清空所有调度日志数据项?").then(function () {
    return cleanJobLog()
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("清空成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download("schedule/job/log/export", {
    ...queryParams.value,
  }, `job_log_${new Date().getTime()}.xlsx`)
}

(() => {
  const jobId = route.params && Number(route.params.jobId)
  if (jobId !== undefined && jobId != 0) {
    getJob(jobId).then(response => {
      queryParams.value.jobName = response.data!.jobName
      queryParams.value.jobGroup = response.data!.jobGroup
      getList()
    })
  } else {
    getList()
  }
})()
</script>
