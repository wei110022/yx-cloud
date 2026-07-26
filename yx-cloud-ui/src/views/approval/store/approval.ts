import { defineStore } from 'pinia'
import { CategoryType } from '@/views/approval/types/approval'
import type { TaskCardVO, TaskDetailVO, FilterParams } from '@/views/approval/types/approval'

/**
 * 审批中心状态管理
 */
export const useApprovalStore = defineStore('approval', {
  state: () => ({
    // 当前选中的分类
    currentCategory: CategoryType.TODO as CategoryType,
    
    // 当前选中的流程定义Key
    currentProcessKey: undefined as string | undefined,
    
    // 当前选中的任务
    selectedTask: undefined as TaskCardVO | undefined,
    
    // 任务详情
    taskDetail: undefined as TaskDetailVO | undefined,
    
    // 筛选条件
    filterParams: {} as FilterParams,
    
    // 右侧面板是否展开
    detailPanelVisible: true,
    
    // 刷新触发器（递增以触发卡片列表重新加载）
    refreshTrigger: 0
  }),
  
  actions: {
    /**
     * 设置当前分类
     */
    setCategory(category: CategoryType) {
      this.currentCategory = category
      this.currentProcessKey = undefined
      this.selectedTask = undefined
      this.taskDetail = undefined
    },
    
    /**
     * 设置当前流程分组
     */
    setProcessKey(processKey: string | undefined) {
      this.currentProcessKey = processKey
      this.selectedTask = undefined
      this.taskDetail = undefined
    },
    
    /**
     * 选中任务
     */
    selectTask(task: TaskCardVO) {
      this.selectedTask = task
    },
    
    /**
     * 设置任务详情
     */
    setTaskDetail(detail: TaskDetailVO) {
      this.taskDetail = detail
    },
    
    /**
     * 设置筛选条件
     */
    setFilterParams(params: FilterParams) {
      this.filterParams = params
    },
    
    /**
     * 重置筛选条件
     */
    resetFilterParams() {
      this.filterParams = {}
    },
    
    /**
     * 切换详情面板
     */
    toggleDetailPanel() {
      this.detailPanelVisible = !this.detailPanelVisible
    },
    
    /**
     * 触发卡片列表刷新
     */
    triggerRefresh() {
      this.refreshTrigger++
    }
  }
})
