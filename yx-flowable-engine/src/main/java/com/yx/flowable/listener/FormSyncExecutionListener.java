package com.yx.flowable.listener;

import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.ExecutionListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import com.yx.flowable.domain.form.BizFieldSyncReq;

/**
 * 流程结束 ExecutionListener
 * <p>
 * 在流程实例结束时，更新业务表 status 为 "completed"，
 * 清空 current_assignee 和 current_task_name。
 * </p>
 *
 * @author YX
 */
public class FormSyncExecutionListener implements ExecutionListener {

    private static final long serialVersionUID = 1L;

    private static final Logger log = LoggerFactory.getLogger(FormSyncExecutionListener.class);

    @Override
    public void notify(DelegateExecution execution) {
        try {
            ApplicationContext ctx = SpringContextHolder.getApplicationContext();
            if (ctx == null) {
                log.warn("ApplicationContext 未初始化，跳过表单同步");
                return;
            }

            FormSyncHelper helper = ctx.getBean(FormSyncHelper.class);
            if (!helper.isAvailable()) {
                return;
            }

            String processInstanceId = execution.getProcessInstanceId();

            BizFieldSyncReq req = new BizFieldSyncReq();
            req.setProcessInstanceId(processInstanceId);
            req.setStatus("completed");
            req.setCurrentAssignee(null);
            req.setCurrentTaskName(null);

            helper.asyncSyncBizField(req);
        } catch (Exception e) {
            log.error("FormSyncExecutionListener 执行异常", e);
        }
    }
}
