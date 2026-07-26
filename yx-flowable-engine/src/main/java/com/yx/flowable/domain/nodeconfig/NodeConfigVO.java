package com.yx.flowable.domain.nodeconfig;

/**
 * 节点配置响应对象
 *
 * @author YX
 */
public class NodeConfigVO {

    private Long id;
    private String processDefinitionKey;
    private String nodeId;
    private String nodeName;
    private String nodeType;
    private Long formDefinitionId;
    private String fieldPermissions;
    private String buttonConfig;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProcessDefinitionKey() { return processDefinitionKey; }
    public void setProcessDefinitionKey(String processDefinitionKey) { this.processDefinitionKey = processDefinitionKey; }

    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }

    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }

    public String getNodeType() { return nodeType; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }

    public Long getFormDefinitionId() { return formDefinitionId; }
    public void setFormDefinitionId(Long formDefinitionId) { this.formDefinitionId = formDefinitionId; }

    public String getFieldPermissions() { return fieldPermissions; }
    public void setFieldPermissions(String fieldPermissions) { this.fieldPermissions = fieldPermissions; }

    public String getButtonConfig() { return buttonConfig; }
    public void setButtonConfig(String buttonConfig) { this.buttonConfig = buttonConfig; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString()
    {
        return "NodeConfigVO{" +
                "id=" + id +
                ", processDefinitionKey='" + processDefinitionKey + '\'' +
                ", nodeId='" + nodeId + '\'' +
                ", formDefinitionId=" + formDefinitionId +
                '}';
    }
}
