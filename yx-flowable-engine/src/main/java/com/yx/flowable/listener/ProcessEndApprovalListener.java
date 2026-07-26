package com.yx.flowable.listener;

import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.ExecutionListener;
import org.flowable.engine.history.HistoricProcessInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import com.yx.flowable.service.approval.MessageNotifyHelper;

/**
 * 流程结束审批状态监听器
 * <p>
 * 在流程实例正常结束（EndEvent）时，回调 form-engine 将审批状态更新为 approved，
 * 并发送审批通过和流程结束消息给流程发起人。
 * 仅在流程正常走完所有审批节点到达结束事件时触发，
 * 撤回（deleteProcessInstance）和驳回（flowFreeJump）由各自的 Controller 处理。
 * </p>
 *
 * @author YX
 */
public class ProcessEndApprovalListener implements ExecutionListener {

    private static final long serialVersionUID = 1L;

    private static final Logger log = LoggerFactory.getLogger(ProcessEndApprovalListener.class);

    @Override
    public void notify(DelegateExecution execution) {
        try {
            ApplicationContext ctx = SpringContextHolder.getApplicationContext();
            if (ctx == null) {
                log.warn("ApplicationContext 未初始化，跳过审批状态更新");
                return;
            }

            ApprovalStatusHelper helper = ctx.getBean(ApprovalStatusHelper.class);
            if (!helper.isAvailable()) {
                return;
            }

            String processInstanceId = execution.getProcessInstanceId();
            log.info("流程正常结束，更新审批状态为 approved, processInstanceId={}", processInstanceId);

            helper.asyncUpdateApprovalStatus(processInstanceId, "approved");

            // 发送审批通过和流程结束消息给流程发起人
            try {
                MessageNotifyHelper messageNotifyHelper = ctx.getBean(MessageNotifyHelper.class);
                org.flowable.engine.HistoryService historyService = ctx.getBean(org.flowable.engine.HistoryService.class);

                HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(processInstanceId).singleResult();
                if (hpi != null && hpi.getStartUserId() != null) {
                    String startUserId = hpi.getStartUserId();
                    String processName = hpi.getProcessDefinitionName();

                    messageNotifyHelper.notifyApproved(startUserId, processInstanceId, processName);
                    messageNotifyHelper.notifyProcessEnded(startUserId, processInstanceId, processName);
                }
            } catch (Exception e) {
                log.warn("发送审批通过/流程结束消息失败, processInstanceId={}", processInstanceId, e);
            }
        } catch (Exception e) {
            // 审批状态更新失败不影响主流程
            log.error("ProcessEndApprovalListener 执行异常", e);
        }
    }
}
