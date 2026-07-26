package com.yx.flowable.service;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * 流程定义服务接口
 *
 * @author Yx
 */
public interface ProcessDefinitionService
{
    /**
     * 查询流程定义列表（最新版本）
     *
     * @param name 流程定义名称（可选，模糊匹配）
     * @param key 流程定义 Key（可选，模糊匹配）
     * @return 流程定义列表
     */
    List<Map<String, Object>> listDefinitions(String name, String key, Integer pageNum, Integer pageSize);
    
    long countDefinitions(String name, String key);

    /**
     * 挂起流程定义
     *
     * @param definitionId 流程定义 ID
     */
    void suspendDefinition(String definitionId);

    /**
     * 激活流程定义
     *
     * @param definitionId 流程定义 ID
     */
    void activateDefinition(String definitionId);

    /**
     * 删除流程定义（按 deploymentId）
     *
     * @param deploymentId 部署 ID
     */
    void deleteDefinition(String deploymentId);

    /**
     * 获取流程定义的 BPMN XML 内容
     *
     * @param definitionId 流程定义 ID
     * @return BPMN XML 字符串
     */
    String getDefinitionXml(String definitionId);

    /**
     * 生成流程图图片（PNG 格式）
     *
     * @param definitionId 流程定义 ID
     * @param instanceId   流程实例 ID（可选，用于高亮当前活动节点）
     * @return PNG 图片输入流
     */
    InputStream generateDiagram(String definitionId, String instanceId);
}
