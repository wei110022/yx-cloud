package com.yx.flowable.domain.nodeconfig;

import jakarta.validation.constraints.NotBlank;

/**
 * 节点配置保存请求
 *
 * @author YX
 */
public class NodeConfigSaveReq {

    @NotBlank(message = "流程定义标识不能为空")
    private String processDefinitionKey;

    @NotBlank(message = "节点ID不能为空")
    private String nodeId;

    private String nodeName;

    /** 节点类型：StartEvent / UserTask */
    private String nodeType;

    private Long formDefinitionId;

    /** 字段权限配置 JSON */
    private String fieldPermissions;

    /** 按钮配置 JSON */
    private String buttonConfig;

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
}
