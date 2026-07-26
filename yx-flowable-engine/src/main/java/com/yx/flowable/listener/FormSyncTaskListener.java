package com.yx.flowable.listener;

import org.flowable.engine.delegate.TaskListener;
import org.flowable.task.service.delegate.DelegateTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import com.yx.flowable.domain.form.BizFieldSyncReq;

/**
 * 表单业务表同步 TaskListener
 * <p>
 * 在任务 create/complete/assignment 事件时，通过 Feign 异步更新业务表的
 * current_assignee 和 current_task_name。
 * </p>
 * <p>
 * 由于 TaskListener 实例由 Flowable 创建（非 Spring 管理），
 * 通过静态 ApplicationContext 持有者获取 FormSyncHelper。
 * </p>
 *
 * @author YX
 */
public class FormSyncTaskListener implements TaskListener {

    private static final long serialVersionUID = 1L;

    private static final Logger log = LoggerFactory.getLogger(FormSyncTaskListener.class);

    @Override
    public void notify(DelegateTask delegateTask) {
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

            String processInstanceId = delegateTask.getProcessInstanceId();
            String assignee = delegateTask.getAssignee();
            String taskId = delegateTask.getId();
            String taskName = delegateTask.getName();

            BizFieldSyncReq req = new BizFieldSyncReq();
            req.setProcessInstanceId(processInstanceId);
            req.setCurrentAssignee(assignee);
            req.setCurrentTaskId(taskId);
            req.setCurrentTaskName(taskName);

            helper.asyncSyncBizField(req);
        } catch (Exception e) {
            log.error("FormSyncTaskListener 执行异常", e);
        }
    }
}
