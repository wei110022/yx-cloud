package com.yx.flowable.domain.form;

import java.util.List;
import java.util.Map;

/**
 * 流程启动请求对象（支持表单数据）
 *
 * @author YX
 */
public class ProcessStartReq {

    /** 流程定义 Key */
    private String processDefinitionKey;

    /** 业务 Key（可选） */
    private String businessKey;

    /** 流程变量（可选） */
    private Map<String, Object> variables;

    /** 表单定义 ID（可选，有表单时传入） */
    private Long formDefinitionId;

    /** 主表数据 */
    private Map<String, Object> formData;

    /** 明细表数据 */
    private Map<String, List<Map<String, Object>>> detailData;

    /** 提交人 */
    private String submitUser;

    /** 部门 ID */
    private String deptId;

    /** 部门名称 */
    private String deptName;

    /** 审批意见 */
    private String comment;

    public String getProcessDefinitionKey() { return processDefinitionKey; }
    public void setProcessDefinitionKey(String processDefinitionKey) { this.processDefinitionKey = processDefinitionKey; }

    public String getBusinessKey() { return businessKey; }
    public void setBusinessKey(String businessKey) { this.businessKey = businessKey; }

    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }

    public Long getFormDefinitionId() { return formDefinitionId; }
    public void setFormDefinitionId(Long formDefinitionId) { this.formDefinitionId = formDefinitionId; }

    public Map<String, Object> getFormData() { return formData; }
    public void setFormData(Map<String, Object> formData) { this.formData = formData; }

    public Map<String, List<Map<String, Object>>> getDetailData() { return detailData; }
    public void setDetailData(Map<String, List<Map<String, Object>>> detailData) { this.detailData = detailData; }

    public String getSubmitUser() { return submitUser; }
    public void setSubmitUser(String submitUser) { this.submitUser = submitUser; }

    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
