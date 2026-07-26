package com.yx.flowable.service.approval;

import com.yx.flowable.domain.approval.TaskDetailVO;

/**
 * 审批详情 Service
 * 
 * @author YX
 */
public interface ApprovalDetailService
{
    /**
     * 获取任务详情
     * 
     * @param taskId 任务ID
     * @param userId 用户ID
     * @return 任务详情
     */
    TaskDetailVO getTaskDetail(String taskId, String userId);

    /**
     * 获取流程实例详情（用于已办、我发起的等）
     * 
     * @param processInstanceId 流程实例ID
     * @param userId 用户ID
     * @param category 分类（todo/done/mine/copy），用于控制按钮逻辑
     * @return 任务详情
     */
    TaskDetailVO getInstanceDetail(String processInstanceId, String userId, String category);

    /**
     * 检查发起人是否可以撤回流程
     */
    boolean canInitiatorWithdraw(String processInstanceId, String userId);

    /**
     * 检查审批人是否可以撤回已审批任务
     */
    boolean canApproverWithdraw(String processInstanceId, String userId, String taskDefinitionKey);
}
