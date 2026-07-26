package com.yx.flowable.domain.nodeconfig;

import java.util.List;
import java.util.ArrayList;

/**
 * 表单关联的流程模型信息
 *
 * @author YX
 */
public class FormRelationVO {

    /** 流程定义标识 */
    private String processDefinitionKey;

    /** 流程名称 */
    private String processName;

    /** 引用该表单的节点 ID（兼容旧接口，取第一个） */
    private String nodeId;

    /** 节点名称（兼容旧接口，取第一个） */
    private String nodeName;

    /** 聚合后的所有关联节点 ID 列表 */
    private List<String> nodeIds = new ArrayList<>();

    /** 聚合后的所有关联节点名称列表 */
    private List<String> nodeNames = new ArrayList<>();

    public String getProcessDefinitionKey() { return processDefinitionKey; }
    public void setProcessDefinitionKey(String processDefinitionKey) { this.processDefinitionKey = processDefinitionKey; }

    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }

    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }

    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }

    public List<String> getNodeIds() { return nodeIds; }
    public void setNodeIds(List<String> nodeIds) { this.nodeIds = nodeIds; }

    public List<String> getNodeNames() { return nodeNames; }
    public void setNodeNames(List<String> nodeNames) { this.nodeNames = nodeNames; }
}
