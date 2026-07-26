<template>
  <el-dialog
    :title="`${processName} - 流程实例`"
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    width="900px"
    append-to-body
    destroy-on-close
  >
    <el-tabs v-model="activeTab">
      <!-- 运行中 Tab -->
      <el-tab-pane label="运行中" name="running">
        <el-table v-loading="runningLoading" :data="runningList">
          <el-table-column label="实例 ID" prop="id" width="180" :show-overflow-tooltip="true" />
          <el-table-column label="流程名称" prop="processDefinitionName" min-width="150" :show-overflow-tooltip="true" />
          <el-table-column label="发起时间" prop="startTime" width="170" align="center">
            <template #default="scope">
              <span>{{ parseTime(scope.row.startTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="80" align="center">
            <template #default="scope">
              <el-tag :type="scope.row.suspended ? 'danger' : 'success'">
                {{ scope.row.suspended ? '已挂起' : '运行中' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100" align="center">
            <template #default="scope">
              <el-button link type="primary" @click="handleViewDetail(scope.row)">查看详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="runningTotal > 0"
          :total="runningTotal"
          v-model:page="runningQuery.pageNum"
          v-model:limit="runningQuery.pageSize"
          @pagination="loadRunning"
        />
      </el-tab-pane>

      <!-- 已结束 Tab -->
      <el-tab-pane label="已结束" name="finished">
        <el-table v-loading="finishedLoading" :data="finishedList">
          <el-table-column label="实例 ID" prop="id" width="180" :show-overflow-tooltip="true" />
          <el-table-column label="流程名称" prop="processDefinitionName" min-width="150" :show-overflow-tooltip="true" />
          <el-table-column label="开始时间" prop="startTime" width="170" align="center">
            <template #default="scope">
              <span>{{ parseTime(scope.row.startTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="结束时间" prop="endTime" width="170" align="center">
            <template #default="scope">
              <span>{{ parseTime(scope.row.endTime) }}</span>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="finishedTotal > 0"
          :total="finishedTotal"
          v-model:page="finishedQuery.pageNum"
          v-model:limit="finishedQuery.pageSize"
          @pagination="loadFinished"
        />
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listInstance } from '@/api/flowable/instance'
import { listFinishedInstance } from '@/api/flowable/history'
import { parseTime } from '@/utils/yx'

const props = defineProps<{
  visible: boolean
  processDefinitionKey: string
  processName: string
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
}>()

const router = useRouter()

const activeTab = ref('running')

// 运行中数据
const runningList = ref([])
const runningTotal = ref(0)
const runningLoading = ref(false)
const runningQuery = ref({ pageNum: 1, pageSize: 10 })

// 已结束数据
const finishedList = ref([])
const finishedTotal = ref(0)
const finishedLoading = ref(false)
const finishedQuery = ref({ pageNum: 1, pageSize: 10 })

/** 加载运行中实例 */
function loadRunning() {
  runningLoading.value = true
  listInstance({
    processDefinitionKey: props.processDefinitionKey,
    pageNum: runningQuery.value.pageNum,
    pageSize: runningQuery.value.pageSize
  }).then(response => {
    runningList.value = response.rows
    runningTotal.value = response.total
  }).catch(() => {
    ElMessage.error('获取运行中实例列表失败')
  }).finally(() => {
    runningLoading.value = false
  })
}

/** 加载已结束实例 */
function loadFinished() {
  finishedLoading.value = true
  listFinishedInstance({
    processDefinitionKey: props.processDefinitionKey,
    pageNum: finishedQuery.value.pageNum,
    pageSize: finishedQuery.value.pageSize
  }).then(response => {
    finishedList.value = response.rows
    finishedTotal.value = response.total
  }).catch(() => {
    ElMessage.error('获取已结束实例列表失败')
  }).finally(() => {
    finishedLoading.value = false
  })
}

/** 查看详情 - 跳转到实例页面 */
function handleViewDetail(row: any) {
  emit('update:visible', false)
  router.push({ path: '/flowable/instance', query: { processDefinitionKey: props.processDefinitionKey } })
}

// 弹窗打开时加载运行中实例
watch(() => props.visible, (val) => {
  if (val) {
    activeTab.value = 'running'
    runningQuery.value.pageNum = 1
    finishedQuery.value.pageNum = 1
    loadRunning()
  }
})

// Tab 切换时加载对应数据
watch(activeTab, (val) => {
  if (val === 'running') {
    loadRunning()
  } else if (val === 'finished') {
    loadFinished()
  }
})
</script>
