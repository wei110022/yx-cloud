package com.yx.flowable.domain.category;

/**
 * 流程模型扩展实体（关联分类）
 *
 * @author YX
 */
public class ProcessModelExt {

    private Long id;
    private String modelId;
    private String processDefinitionKey;
    private Long categoryId;
    private String createBy;
    private Long deptId;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getModelId() { return modelId; }
    public void setModelId(String modelId) { this.modelId = modelId; }

    public String getProcessDefinitionKey() { return processDefinitionKey; }
    public void setProcessDefinitionKey(String processDefinitionKey) { this.processDefinitionKey = processDefinitionKey; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString()
    {
        return "ProcessModelExt{" +
                "id=" + id +
                ", modelId='" + modelId + '\'' +
                ", processDefinitionKey='" + processDefinitionKey + '\'' +
                ", categoryId=" + categoryId +
                '}';
    }
}
