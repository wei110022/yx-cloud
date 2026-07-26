package com.yx.flowable.domain.nodeconfig;

import java.util.List;

/**
 * 流程模型关联的表单信息
 *
 * @author YX
 */
public class ProcessFormVO {

    /** 表单定义 ID */
    private Long formDefinitionId;

    /** 表单名称（Feign 获取失败时返回 "ID:" + formDefinitionId） */
    private String formName;

    /** 关联节点 ID（兼容旧接口，保留单值） */
    private String nodeId;

    /** 关联节点名称（兼容旧接口，保留单值） */
    private String nodeName;

    /** 聚合后的所有关联节点 ID 列表 */
    private List<String> nodeIds;

    /** 聚合后的所有关联节点名称列表 */
    private List<String> nodeNames;

    public Long getFormDefinitionId() { return formDefinitionId; }
    public void setFormDefinitionId(Long formDefinitionId) { this.formDefinitionId = formDefinitionId; }

    public String getFormName() { return formName; }
    public void setFormName(String formName) { this.formName = formName; }

    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }

    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }

    public List<String> getNodeIds() { return nodeIds; }
    public void setNodeIds(List<String> nodeIds) { this.nodeIds = nodeIds; }

    public List<String> getNodeNames() { return nodeNames; }
    public void setNodeNames(List<String> nodeNames) { this.nodeNames = nodeNames; }
}
