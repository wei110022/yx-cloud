package com.yx.flowable.domain.nodeconfig;

/**
 * 流程节点配置实体
 *
 * @author YX
 */
public class NodeConfig {

    /** 主键 */
    private Long id;

    /** 流程定义标识 */
    private String processDefinitionKey;

    /** BPMN 节点 ID */
    private String nodeId;

    /** 节点名称 */
    private String nodeName;

    /** 节点类型：StartEvent/UserTask */
    private String nodeType;

    /** 关联的表单定义 ID */
    private Long formDefinitionId;

    /** 字段权限配置 JSON */
    private String fieldPermissions;

    /** 按钮配置 JSON */
    private String buttonConfig;

    /** 创建时间 */
    private String createTime;

    /** 更新时间 */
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
        return "NodeConfig{" +
                "id=" + id +
                ", processDefinitionKey='" + processDefinitionKey + '\'' +
                ", nodeId='" + nodeId + '\'' +
                ", formDefinitionId=" + formDefinitionId +
                '}';
    }
}
