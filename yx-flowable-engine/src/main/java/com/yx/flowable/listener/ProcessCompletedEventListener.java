package com.yx.flowable.listener;

import org.flowable.common.engine.api.delegate.event.FlowableEngineEventType;
import org.flowable.common.engine.api.delegate.event.FlowableEvent;
import org.flowable.common.engine.api.delegate.event.FlowableEventListener;
import org.flowable.engine.HistoryService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.yx.flowable.listener.ApprovalStatusHelper;
import com.yx.flowable.service.approval.MessageNotifyHelper;

/**
 * 全局流程完成事件监听器
 * <p>
 * 监听 PROCESS_COMPLETED 事件，在流程正常结束时：
 * 1. 更新审批状态为 approved
 * 2. 发送审批通过和流程结束消息给流程发起人
 * </p>
 * <p>
 * 通过 Spring 管理并注册到 FlowableConfig，无需在 BPMN 中配置监听器。
 * </p>
 *
 * @author YX
 */
@Component
public class ProcessCompletedEventListener implements FlowableEventListener
{
    private static final Logger log = LoggerFactory.getLogger(ProcessCompletedEventListener.class);

    @Autowired
    private ApprovalStatusHelper approvalStatusHelper;

    @Autowired
    private MessageNotifyHelper messageNotifyHelper;

    @Autowired
    private HistoryService historyService;

    @Override
    public void onEvent(FlowableEvent event)
    {
        if (!(event.getType() == FlowableEngineEventType.PROCESS_COMPLETED))
        {
            return;
        }

        org.flowable.common.engine.api.delegate.event.FlowableEngineEvent engineEvent =
                (org.flowable.common.engine.api.delegate.event.FlowableEngineEvent) event;
        String processInstanceId = engineEvent.getProcessInstanceId();
        if (processInstanceId == null)
        {
            return;
        }

        try
        {
            // 更新审批状态
            if (approvalStatusHelper.isAvailable())
            {
                approvalStatusHelper.asyncUpdateApprovalStatus(processInstanceId, "approved");
            }
        }
        catch (Exception e)
        {
            log.warn("更新审批状态失败, processInstanceId={}", processInstanceId, e);
        }

        try
        {
            // 发送审批通过和流程结束消息
            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            if (hpi != null && hpi.getStartUserId() != null)
            {
                String startUserId = hpi.getStartUserId();
                String processName = hpi.getProcessDefinitionName();
                messageNotifyHelper.notifyApproved(startUserId, processInstanceId, processName);
                messageNotifyHelper.notifyProcessEnded(startUserId, processInstanceId, processName);
                log.info("审批通过/流程结束消息已发送, processInstanceId={}, startUserId={}", processInstanceId, startUserId);
            }
        }
        catch (Exception e)
        {
            log.warn("发送审批通过/流程结束消息失败, processInstanceId={}", processInstanceId, e);
        }
    }

    @Override
    public boolean isFailOnException()
    {
        // 监听器异常不影响主流程
        return false;
    }

    @Override
    public boolean isFireOnTransactionLifecycleEvent()
    {
        return false;
    }

    @Override
    public String getOnTransaction()
    {
        return null;
    }
}
