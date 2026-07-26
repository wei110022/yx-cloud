<template>
  <div class="filter-panel">
    <el-popover
      v-model:visible="visible"
      placement="bottom-end"
      :width="400"
      trigger="click"
    >
      <template #reference>
        <el-button :type="hasActiveFilters ? 'primary' : 'default'">
          <el-icon><Filter /></el-icon>
          筛选
          <el-badge v-if="hasActiveFilters" :value="activeFilterCount" class="filter-badge" />
        </el-button>
      </template>
      
      <div class="filter-content">
        <el-form :model="filterForm" label-width="80px">
          <el-form-item label="状态">
            <el-select v-model="filterForm.status" placeholder="请选择状态" clearable>
              <el-option label="待处理" value="pending" />
              <el-option label="进行中" value="inProgress" />
              <el-option label="已完成" value="completed" />
              <el-option label="已拒绝" value="rejected" />
            </el-select>
          </el-form-item>
          
          <el-form-item label="发起人">
            <el-input v-model="filterForm.startUserName" placeholder="请输入发起人" clearable />
          </el-form-item>
          
          <el-form-item label="流程名称">
            <el-input v-model="filterForm.processDefinitionName" placeholder="请输入流程名称" clearable />
          </el-form-item>
          
          <el-form-item label="时间范围">
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
              @change="handleDateChange"
            />
          </el-form-item>
          
          <el-form-item>
            <el-button @click="resetFilters">重置</el-button>
            <el-button type="primary" @click="applyFilters">确定</el-button>
          </el-form-item>
        </el-form>
      </div>
    </el-popover>
  </div>
</template>

<script setup lang="ts">
import { Filter } from '@element-plus/icons-vue'
import { useApprovalStore } from '../store/approval'
import type { FilterParams, TaskStatus } from '../types/approval'

const approvalStore = useApprovalStore()
const visible = ref(false)
const dateRange = ref<[string, string] | null>(null)

const filterForm = ref<FilterParams>({
  status: undefined,
  startUserName: undefined,
  processDefinitionName: undefined,
  startTime: undefined,
  endTime: undefined
})

// 是否有激活的筛选条件
const hasActiveFilters = computed(() => {
  return !!(filterForm.value.status || 
           filterForm.value.startUserName || 
           filterForm.value.processDefinitionName ||
           filterForm.value.startTime ||
           filterForm.value.endTime)
})

// 激活的筛选条件数量（日期范围作为一个筛选条件计数）
const activeFilterCount = computed(() => {
  let count = 0
  if (filterForm.value.status) count++
  if (filterForm.value.startUserName) count++
  if (filterForm.value.processDefinitionName) count++
  if (filterForm.value.startTime && filterForm.value.endTime) count++
  return count
})

// 处理日期变化
const handleDateChange = (dates: [string, string] | null) => {
  if (dates) {
    filterForm.value.startTime = dates[0]
    filterForm.value.endTime = dates[1]
  } else {
    filterForm.value.startTime = undefined
    filterForm.value.endTime = undefined
  }
}

// 应用筛选
const applyFilters = () => {
  approvalStore.setFilterParams({ ...filterForm.value })
  visible.value = false
}

// 重置筛选
const resetFilters = () => {
  filterForm.value = {
    status: undefined,
    startUserName: undefined,
    processDefinitionName: undefined,
    startTime: undefined,
    endTime: undefined
  }
  dateRange.value = null
  approvalStore.resetFilterParams()
}
</script>

<style scoped>
.filter-panel {
  display: inline-block;
}

.filter-badge {
  margin-left: 4px;
}

.filter-content {
  padding: 8px 0;
}
</style>
