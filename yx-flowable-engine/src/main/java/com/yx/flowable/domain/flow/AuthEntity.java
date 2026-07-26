package com.yx.flowable.domain.flow;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

/**
 * 审批基类
 *
 * @author YX
 */
public class AuthEntity {

    @NotBlank(message = "任务ID不能为空")
    private String taskId;

    private String assignee;

    /** 审批类型（如：通过、退回、委托等） */
    private String authType;

    /** 审批意见 */
    private String authMassage;

    /** 审批时的主表数据（可选） */
    private Map<String, Object> formData;

    /** 审批时的明细表数据（可选） */
    private Map<String, List<Map<String, Object>>> detailData;

    /** 表单定义 ID */
    private Long formDefinitionId;

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getAuthType() { return authType; }
    public void setAuthType(String authType) { this.authType = authType; }

    public String getAuthMassage() { return authMassage; }
    public void setAuthMassage(String authMassage) { this.authMassage = authMassage; }

    public Map<String, Object> getFormData() { return formData; }
    public void setFormData(Map<String, Object> formData) { this.formData = formData; }

    public Map<String, List<Map<String, Object>>> getDetailData() { return detailData; }
    public void setDetailData(Map<String, List<Map<String, Object>>> detailData) { this.detailData = detailData; }

    public Long getFormDefinitionId() { return formDefinitionId; }
    public void setFormDefinitionId(Long formDefinitionId) { this.formDefinitionId = formDefinitionId; }

}
