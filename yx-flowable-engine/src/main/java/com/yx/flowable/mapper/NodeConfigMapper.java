package com.yx.flowable.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.yx.flowable.domain.nodeconfig.NodeConfig;

/**
 * 流程节点配置 Mapper
 *
 * @author YX
 */
@Mapper
public interface NodeConfigMapper {

    /**
     * 插入或更新节点配置（INSERT ... ON DUPLICATE KEY UPDATE）
     */
    int insertOrUpdate(NodeConfig nodeConfig);

    /**
     * 按流程定义标识和节点 ID 查询
     */
    NodeConfig selectByProcessAndNode(@Param("processDefinitionKey") String processDefinitionKey,
                                      @Param("nodeId") String nodeId);

    /**
     * 按流程定义标识查询所有节点配置
     */
    List<NodeConfig> selectByProcess(@Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 删除流程下所有节点配置
     */
    int deleteByProcess(@Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 删除单个节点配置
     */
    int deleteByProcessAndNode(@Param("processDefinitionKey") String processDefinitionKey,
                               @Param("nodeId") String nodeId);

    /**
     * 按表单定义 ID 查询关联的节点配置
     */
    List<NodeConfig> selectByFormDefinitionId(@Param("formDefinitionId") Long formDefinitionId);

    /**
     * 按流程定义标识查询不重复的表单定义 ID 列表（GROUP BY 聚合）
     */
    List<Map<String, Object>> selectDistinctFormsByProcess(@Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 删除不在指定节点列表中的配置（用于同步清理过期节点）
     */
    int deleteNotInNodes(@Param("processDefinitionKey") String processDefinitionKey,
                         @Param("nodeIds") List<String> nodeIds);

    /**
     * 统计引用指定表单的流程定义数量（去重）
     *
     * @param formDefinitionId 表单定义 ID
     * @param onlyActive 是否仅统计已激活的流程定义
     * @return 去重后的流程定义数量
     */
    int countProcessDefinitionsByFormId(@Param("formDefinitionId") Long formDefinitionId,
                                       @Param("onlyActive") boolean onlyActive);
}
