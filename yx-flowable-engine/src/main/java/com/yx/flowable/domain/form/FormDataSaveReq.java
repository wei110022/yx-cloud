package com.yx.flowable.domain.form;

import java.util.List;
import java.util.Map;

/**
 * 保存表单数据请求（流程引擎侧 DTO，镜像表单引擎的 FormDataSaveReq）
 *
 * @author YX
 */
public class FormDataSaveReq {

    /** 流程实例 ID */
    private String processInstanceId;

    /** 流程定义标识 */
    private String processDefinitionKey;

    /** 表单定义 ID */
    private Long formDefinitionId;

    /** 提交人 */
    private String submitUser;

    /** 部门 ID */
    private String deptId;

    /** 部门名称 */
    private String deptName;

    /** 主表数据（key 为 vModel 值） */
    private Map<String, Object> formData;

    /** 明细表数据（key 为 detailKey） */
    private Map<String, List<Map<String, Object>>> detailData;

    /** 审批意见 */
    private String comment;

    /** 操作状态：draft 表示暂存草稿 */
    private String status;

    /** 当前处理人（发起时由 Controller 同步写入） */
    private String currentAssignee;

    /** 当前处理任务 ID（发起时由 Controller 同步写入） */
    private String currentTaskId;

    /** 当前处理节点名称（发起时由 Controller 同步写入） */
    private String currentTaskName;

    public String getProcessInstanceId() {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId) {
        this.processInstanceId = processInstanceId;
    }

    public String getProcessDefinitionKey() {
        return processDefinitionKey;
    }

    public void setProcessDefinitionKey(String processDefinitionKey) {
        this.processDefinitionKey = processDefinitionKey;
    }

    public Long getFormDefinitionId() {
        return formDefinitionId;
    }

    public void setFormDefinitionId(Long formDefinitionId) {
        this.formDefinitionId = formDefinitionId;
    }

    public String getSubmitUser() {
        return submitUser;
    }

    public void setSubmitUser(String submitUser) {
        this.submitUser = submitUser;
    }

    public String getDeptId() {
        return deptId;
    }

    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public Map<String, Object> getFormData() {
        return formData;
    }

    public void setFormData(Map<String, Object> formData) {
        this.formData = formData;
    }

    public Map<String, List<Map<String, Object>>> getDetailData() {
        return detailData;
    }

    public void setDetailData(Map<String, List<Map<String, Object>>> detailData) {
        this.detailData = detailData;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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
}
