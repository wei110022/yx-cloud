package com.yx.flowable.domain.form;

import java.util.List;
import java.util.Map;

/**
 * 表单数据响应对象（流程引擎侧 DTO，镜像表单引擎的 FormDataVO）
 *
 * @author YX
 */
public class FormDataVO {

    /** 主键 */
    private Long id;

    /** 流程实例 ID */
    private String processInstanceId;

    /** 表单定义 ID */
    private Long formDefinitionId;

    /** 对应版本的 JSON Schema（用于渲染） */
    private String formJson;

    /** 提交人 */
    private String submitUser;

    /** 提交时间 */
    private String submitTime;

    /** 主表业务数据 */
    private Map<String, Object> formData;

    /** 明细表数据 */
    private Map<String, List<Map<String, Object>>> detailData;

    /** 审批意见 */
    private String comment;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProcessInstanceId() {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId) {
        this.processInstanceId = processInstanceId;
    }

    public Long getFormDefinitionId() {
        return formDefinitionId;
    }

    public void setFormDefinitionId(Long formDefinitionId) {
        this.formDefinitionId = formDefinitionId;
    }

    public String getFormJson() {
        return formJson;
    }

    public void setFormJson(String formJson) {
        this.formJson = formJson;
    }

    public String getSubmitUser() {
        return submitUser;
    }

    public void setSubmitUser(String submitUser) {
        this.submitUser = submitUser;
    }

    public String getSubmitTime() {
        return submitTime;
    }

    public void setSubmitTime(String submitTime) {
        this.submitTime = submitTime;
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
}
