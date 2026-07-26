package com.yx.flowable.domain.form;

import java.util.List;
import java.util.Map;

/**
 * 任务完成请求对象（支持表单数据和审批意见）
 *
 * @author YX
 */
public class TaskCompleteReq {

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

    /** 审批动作：approve / reject */
    private String action;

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

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
}
