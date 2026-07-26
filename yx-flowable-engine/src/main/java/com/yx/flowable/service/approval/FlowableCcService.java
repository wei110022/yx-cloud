package com.yx.flowable.service.approval;

import com.yx.flowable.domain.approval.FlowableCc;

import java.util.List;

/**
 * 审批抄送 Service
 *
 * @author YX
 */
public interface FlowableCcService
{
    /**
     * 发送抄送（审批完成时调用）
     *
     * @param processInstanceId    流程实例ID
     * @param processDefinitionKey 流程定义Key
     * @param processName          流程名称
     * @param taskId               触发抄送的任务ID
     * @param taskName             触发抄送的任务名称
     * @param senderId             抄送发起人（审批人）
     * @param initiatorId          流程发起人
     * @param title                抄送标题
     * @param userIds              被抄送人用户ID列表
     */
    void sendCc(String processInstanceId, String processDefinitionKey, String processName,
                String taskId, String taskName,
                String senderId, String initiatorId, String title, List<String> userIds);

    /**
     * 标记已读
     */
    void markAsRead(Long id, String userId);

    /**
     * 按流程实例标记已读
     */
    void markAsReadByProcessInstance(String processInstanceId, String userId);
}
