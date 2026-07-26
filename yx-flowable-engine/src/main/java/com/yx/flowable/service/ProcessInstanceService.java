package com.yx.flowable.service;

import java.util.List;
import java.util.Map;

/**
 * 流程实例服务接口
 *
 * @author Yx
 */
public interface ProcessInstanceService
{
    /**
     * 启动流程实例
     *
     * @param processDefinitionKey 流程定义 Key
     * @param businessKey 业务 Key（可选）
     * @param variables 流程变量（可选）
     * @return 流程实例信息
     */
    Map<String, Object> startProcess(String processDefinitionKey, String businessKey, Map<String, Object> variables);

    /**
     * 查询流程实例列表
     *
     * @param processDefinitionKey 流程定义 Key（可选）
     * @param startedBy 发起人（可选）
     * @param businessKey 业务 Key（可选）
     * @return 流程实例列表
     */
    List<Map<String, Object>> listInstances(String processDefinitionKey, String startedBy, String businessKey, Integer pageNum, Integer pageSize);

    /**
     * 查询流程实例总数（用于分页）
     *
     * @param processDefinitionKey 流程定义 Key（可选）
     * @param startedBy 发起人（可选）
     * @param businessKey 业务 Key（可选）
     * @return 流程实例总数
     */
    long countInstances(String processDefinitionKey, String startedBy, String businessKey);

    /**
     * 挂起流程实例
     *
     * @param instanceId 流程实例 ID
     */
    void suspendInstance(String instanceId);

    /**
     * 激活流程实例
     *
     * @param instanceId 流程实例 ID
     */
    void activateInstance(String instanceId);

    /**
     * 终止流程实例
     *
     * @param instanceId 流程实例 ID
     * @param reason 终止原因
     */
    void deleteInstance(String instanceId, String reason);
}
