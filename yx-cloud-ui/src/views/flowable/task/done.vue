<template>
  <div class="app-container">
    <!-- 搜索区 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" class="search-form">
      <el-form-item prop="startTimeBegin">
        <el-date-picker v-model="queryParams.startTimeBegin" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width: 240px" />
      </el-form-item>
      <el-form-item prop="startTimeEnd">
        <el-date-picker v-model="queryParams.startTimeEnd" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 240px" />
      </el-form-item>
      <el-form-item style="width: 308px">
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="taskList" height="500">
      <el-table-column label="任务名称" align="left" key="name" prop="name" min-width="150" :show-overflow-tooltip="true" fixed="left" />
      <el-table-column label="流程名称" align="left" key="processDefinitionName" prop="processDefinitionName" min-width="150" :show-overflow-tooltip="true" />
      <el-table-column label="处理时间" align="center" key="endTime" prop="endTime" width="170">
        <template #default="scope">
          <span>{{ parseTime(scope.row.endTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="耗时 (毫秒)" align="center" key="duration" prop="duration" width="100" />
      <el-table-column label="操作" align="center" width="120" class-name="small-padding fixed-width" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleViewActivities(scope.row)">查看记录</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 审批记录对话框 -->
    <el-dialog title="审批记录" v-model="activitiesOpen" width="800px" append-to-body>
      <el-table :data="activitiesList" height="400">
        <el-table-column label="节点名称" align="left" prop="activityName" min-width="150" />
        <el-table-column label="节点类型" align="center" prop="activityType" width="120" />
        <el-table-column label="处理人" align="left" prop="assignee" width="120" />
        <el-table-column label="开始时间" align="center" prop="startTime" width="170">
          <template #default="scope">
            <span>{{ parseTime(scope.row.startTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="结束时间" align="center" prop="endTime" width="170">
          <template #default="scope">
            <span>{{ parseTime(scope.row.endTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="耗时 (毫秒)" align="center" prop="duration" width="100" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup name="done">
import { listDoneTask, listActivities } from '@/api/flowable/history'
import { ElMessage } from 'element-plus'
import { parseTime } from '@/utils/yx'
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()

const taskList = ref([])
const loading = ref(true)
const total = ref(0)
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  userId: userStore.name || 'admin',
  startTimeBegin: undefined,
  startTimeEnd: undefined
})

const activitiesOpen = ref(false)
const activitiesList = ref([])

/** 查询已办任务列表 */
function getList() {
  loading.value = true
  listDoneTask(queryParams.value).then(response => {
    taskList.value = response.rows
    total.value = Number(response.total) || 0
    loading.value = false
  }).catch(() => {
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
  proxy.resetForm('queryRef')
  handleQuery()
}

/** 查看审批记录 */
function handleViewActivities(row) {
  listActivities(row.processInstanceId).then(response => {
    activitiesList.value = response.rows
    activitiesOpen.value = true
  })
}

getList()
</script>
