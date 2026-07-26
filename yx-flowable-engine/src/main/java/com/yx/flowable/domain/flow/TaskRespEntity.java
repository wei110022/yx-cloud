package com.yx.flowable.domain.flow;

/**
 * 任务响应实体
 *
 * @author YX
 */
public class TaskRespEntity {

    private String taskId;
    private String taskName;
    private String assignee;
    private String processInstanceId;

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getProcessInstanceId() { return processInstanceId; }
    public void setProcessInstanceId(String processInstanceId) { this.processInstanceId = processInstanceId; }
}
