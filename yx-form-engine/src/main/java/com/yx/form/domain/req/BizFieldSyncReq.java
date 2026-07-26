package com.yx.form.domain.req;

/**
 * 业务表字段同步请求
 *
 * @author YX
 */
public class BizFieldSyncReq {

    /** 流程实例 ID */
    private String processInstanceId;

    /** 当前处理人 */
    private String currentAssignee;

    /** 当前任务 ID */
    private String currentTaskId;

    /** 当前任务名称 */
    private String currentTaskName;

    /** 状态（可选，流程结束时传入） */
    private String status;

    public String getProcessInstanceId() {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId) {
        this.processInstanceId = processInstanceId;
    }

    public String getCurrentAssignee() {
        return currentAssignee;
    }

    public void setCurrentAssignee(String currentAssignee) {
        this.currentAssignee = currentAssignee;
    }

    public String getCurrentTaskId() {
        return currentTaskId;
    }

    public void setCurrentTaskId(String currentTaskId) {
        this.currentTaskId = currentTaskId;
    }

    public String getCurrentTaskName() {
        return currentTaskName;
    }

    public void setCurrentTaskName(String currentTaskName) {
        this.currentTaskName = currentTaskName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
