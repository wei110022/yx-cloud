package com.yx.flowable.domain.form;

/**
 * 表单定义响应对象（流程引擎侧 DTO，镜像表单引擎的 FormDefinitionVO）
 *
 * @author YX
 */
public class FormDefinitionVO {

    /** 主键 */
    private Long id;

    /** 表单名称 */
    private String name;

    /** 表单标识 */
    private String formKey;

    /** JSON Schema 内容 */
    private String formJson;

    /** 版本号 */
    private Integer version;

    /** 状态：normal / disabled */
    private String status;

    /** 存储引擎：table / json */
    private String engineType;

    /** 同步状态：unsynced / synced / need_update */
    private String syncStatus;

    /** 创建时间 */
    private String createTime;

    /** 更新时间 */
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFormKey() { return formKey; }
    public void setFormKey(String formKey) { this.formKey = formKey; }

    public String getFormJson() { return formJson; }
    public void setFormJson(String formJson) { this.formJson = formJson; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getEngineType() { return engineType; }
    public void setEngineType(String engineType) { this.engineType = engineType; }

    public String getSyncStatus() { return syncStatus; }
    public void setSyncStatus(String syncStatus) { this.syncStatus = syncStatus; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
