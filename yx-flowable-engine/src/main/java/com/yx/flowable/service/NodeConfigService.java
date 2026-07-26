package com.yx.flowable.service;

import java.util.List;
import java.util.Map;
import com.yx.flowable.domain.nodeconfig.NodeConfigSaveReq;
import com.yx.flowable.domain.nodeconfig.NodeConfigVO;
import com.yx.flowable.domain.nodeconfig.FormRelationVO;
import com.yx.flowable.domain.nodeconfig.ProcessFormVO;

/**
 * 流程节点配置服务接口
 *
 * @author YX
 */
public interface NodeConfigService {

    /**
     * 保存或更新节点配置
     */
    void saveOrUpdate(NodeConfigSaveReq req);

    /**
     * 查询单个节点配置
     */
    NodeConfigVO getByProcessAndNode(String processDefinitionKey, String nodeId);

    /**
     * 查询流程下所有节点配置
     */
    List<NodeConfigVO> listByProcess(String processDefinitionKey);

    /**
     * 删除流程下所有节点配置
     */
    void deleteByProcess(String processDefinitionKey);

    /**
     * 删除单个节点配置
     */
    void deleteByProcessAndNode(String processDefinitionKey, String nodeId);

    /**
     * 查询引用某表单的流程模型列表
     */
    List<FormRelationVO> getFormRelations(Long formDefinitionId);

    /**
     * 查询流程模型关联的表单列表
     */
    List<ProcessFormVO> getProcessForms(String processDefinitionKey);

    /**
     * 批量保存或更新节点配置
     */
    void batchSaveOrUpdate(List<NodeConfigSaveReq> reqList);

    /**
     * 同步清理过期节点配置（删除不在列表中的节点）
     */
    void syncNodes(String processDefinitionKey, List<String> activeNodeIds);

    /**
     * 统计引用指定表单的流程定义数量
     *
     * @param formDefinitionId 表单定义 ID
     * @param onlyActive 是否仅统计已激活的流程定义
     * @return 去重后的流程定义数量
     */
    int countByFormDefinitionId(Long formDefinitionId, boolean onlyActive);
}
