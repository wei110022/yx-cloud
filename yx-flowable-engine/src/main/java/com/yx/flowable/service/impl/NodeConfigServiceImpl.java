package com.yx.flowable.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.Model;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.nodeconfig.NodeConfig;
import com.yx.flowable.domain.nodeconfig.NodeConfigSaveReq;
import com.yx.flowable.domain.nodeconfig.NodeConfigVO;
import com.yx.flowable.domain.nodeconfig.FormRelationVO;
import com.yx.flowable.domain.nodeconfig.ProcessFormVO;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.mapper.NodeConfigMapper;
import com.yx.flowable.service.NodeConfigService;

/**
 * 流程节点配置服务实现
 *
 * @author YX
 */
@Service
public class NodeConfigServiceImpl implements NodeConfigService {

    private static final Logger log = LoggerFactory.getLogger(NodeConfigServiceImpl.class);

    @Autowired
    private NodeConfigMapper nodeConfigMapper;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private FormEngineFeignClient feignClient;

    @Override
    public void saveOrUpdate(NodeConfigSaveReq req) {
        NodeConfig entity = new NodeConfig();
        entity.setProcessDefinitionKey(req.getProcessDefinitionKey());
        entity.setNodeId(req.getNodeId());
        entity.setNodeName(req.getNodeName());
        entity.setNodeType(req.getNodeType());
        entity.setFormDefinitionId(req.getFormDefinitionId());
        entity.setFieldPermissions(req.getFieldPermissions());
        entity.setButtonConfig(req.getButtonConfig());
        nodeConfigMapper.insertOrUpdate(entity);
    }

    @Override
    public NodeConfigVO getByProcessAndNode(String processDefinitionKey, String nodeId) {
        NodeConfig config = nodeConfigMapper.selectByProcessAndNode(processDefinitionKey, nodeId);
        return config != null ? toVO(config) : null;
    }

    @Override
    public List<NodeConfigVO> listByProcess(String processDefinitionKey) {
        List<NodeConfig> list = nodeConfigMapper.selectByProcess(processDefinitionKey);
        List<NodeConfigVO> result = new ArrayList<>();
        for (NodeConfig c : list) {
            result.add(toVO(c));
        }
        return result;
    }

    @Override
    public void deleteByProcess(String processDefinitionKey) {
        nodeConfigMapper.deleteByProcess(processDefinitionKey);
    }

    @Override
    public void deleteByProcessAndNode(String processDefinitionKey, String nodeId) {
        nodeConfigMapper.deleteByProcessAndNode(processDefinitionKey, nodeId);
    }

    @Override
    public List<FormRelationVO> getFormRelations(Long formDefinitionId) {
        List<NodeConfig> configs = nodeConfigMapper.selectByFormDefinitionId(formDefinitionId);
        // 按 processDefinitionKey 聚合，同一流程只返回一条记录
        Map<String, String> processNameCache = new HashMap<>();
        Map<String, FormRelationVO> aggregated = new java.util.LinkedHashMap<>();

        for (NodeConfig c : configs) {
            String key = c.getProcessDefinitionKey();
            String processName = processNameCache.computeIfAbsent(key, this::resolveProcessName);

            FormRelationVO vo = aggregated.get(key);
            if (vo == null) {
                vo = new FormRelationVO();
                vo.setProcessDefinitionKey(key);
                vo.setProcessName(processName);
                vo.setNodeId(c.getNodeId());
                vo.setNodeName(c.getNodeName());
                aggregated.put(key, vo);
            }
            vo.getNodeIds().add(c.getNodeId());
            vo.getNodeNames().add(c.getNodeName() != null ? c.getNodeName() : c.getNodeId());
        }
        return new ArrayList<>(aggregated.values());
    }

    @Override
    public List<ProcessFormVO> getProcessForms(String processDefinitionKey) {
        List<Map<String, Object>> rows = nodeConfigMapper.selectDistinctFormsByProcess(processDefinitionKey);
        if (rows.isEmpty()) {
            return new ArrayList<>();
        }

        // 收集所有 formDefinitionId，批量获取表单名称
        Set<Long> formIds = new HashSet<>();
        for (Map<String, Object> row : rows) {
            Object fid = row.get("formDefinitionId");
            if (fid != null) {
                formIds.add(Long.parseLong(fid.toString()));
            }
        }
        Map<Long, String> formNameMap = batchGetFormNames(formIds);

        List<ProcessFormVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Object fid = row.get("formDefinitionId");
            if (fid == null) {
                continue;
            }
            Long formDefinitionId = Long.parseLong(fid.toString());
            String nodeIdList = row.get("nodeIdList") != null ? row.get("nodeIdList").toString() : "";
            String nodeNameList = row.get("nodeNameList") != null ? row.get("nodeNameList").toString() : "";

            List<String> nodeIds = new ArrayList<>();
            List<String> nodeNames = new ArrayList<>();
            if (!nodeIdList.isEmpty()) {
                for (String s : nodeIdList.split(",")) {
                    nodeIds.add(s.trim());
                }
            }
            if (!nodeNameList.isEmpty()) {
                for (String s : nodeNameList.split(",")) {
                    nodeNames.add(s.trim());
                }
            }

            ProcessFormVO vo = new ProcessFormVO();
            vo.setFormDefinitionId(formDefinitionId);
            vo.setFormName(formNameMap.getOrDefault(formDefinitionId, "ID:" + formDefinitionId));
            vo.setNodeIds(nodeIds);
            vo.setNodeNames(nodeNames);
            // 兼容旧接口：nodeId/nodeName 取第一个
            if (!nodeIds.isEmpty()) {
                vo.setNodeId(nodeIds.get(0));
            }
            if (!nodeNames.isEmpty()) {
                vo.setNodeName(nodeNames.get(0));
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    public void batchSaveOrUpdate(List<NodeConfigSaveReq> reqList) {
        if (reqList == null || reqList.isEmpty()) {
            return;
        }
        for (NodeConfigSaveReq req : reqList) {
            saveOrUpdate(req);
        }
    }

    @Override
    public void syncNodes(String processDefinitionKey, List<String> activeNodeIds) {
        if (activeNodeIds == null || activeNodeIds.isEmpty()) {
            nodeConfigMapper.deleteByProcess(processDefinitionKey);
        } else {
            nodeConfigMapper.deleteNotInNodes(processDefinitionKey, activeNodeIds);
        }
    }

    @Override
    public int countByFormDefinitionId(Long formDefinitionId, boolean onlyActive) {
        return nodeConfigMapper.countProcessDefinitionsByFormId(formDefinitionId, onlyActive);
    }

    // ========== 以下为私有方法 ==========

    private NodeConfigVO toVO(NodeConfig config) {
        NodeConfigVO vo = new NodeConfigVO();
        vo.setId(config.getId());
        vo.setProcessDefinitionKey(config.getProcessDefinitionKey());
        vo.setNodeId(config.getNodeId());
        vo.setNodeName(config.getNodeName());
        vo.setNodeType(config.getNodeType());
        vo.setFormDefinitionId(config.getFormDefinitionId());
        vo.setFieldPermissions(config.getFieldPermissions());
        vo.setButtonConfig(config.getButtonConfig());
        vo.setCreateTime(config.getCreateTime());
        vo.setUpdateTime(config.getUpdateTime());
        return vo;
    }

    /**
     * 从 Flowable RepositoryService 获取流程名称
     */
    private String resolveProcessName(String processDefinitionKey) {
        try {
            List<Model> models = repositoryService.createModelQuery()
                    .modelKey(processDefinitionKey).orderByModelVersion().desc().list();
            if (!models.isEmpty()) {
                return models.get(0).getName();
            }
        } catch (Exception e) {
            log.warn("获取流程名称失败, key={}", processDefinitionKey, e);
        }
        return processDefinitionKey;
    }

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON_MAPPER = new com.fasterxml.jackson.databind.ObjectMapper()
            .configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /**
     * 批量获取表单名称（通过 Feign 逐个查询，失败降级）
     */
    private Map<Long, String> batchGetFormNames(Set<Long> formIds) {
        Map<Long, String> nameMap = new HashMap<>();
        for (Long id : formIds) {
            try {
                AjaxResult result = feignClient.getFormDefinition(id);
                if (result != null && result.isSuccess()) {
                    Map<String, Object> data = JSON_MAPPER.convertValue(
                            result.get(AjaxResult.DATA_TAG), new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
                    if (data != null && data.get("name") != null) {
                        nameMap.put(id, data.get("name").toString());
                        continue;
                    }
                }
            } catch (Exception e) {
                log.warn("获取表单名称失败, formDefinitionId={}", id, e);
            }
            nameMap.put(id, "ID:" + id);
        }
        return nameMap;
    }
}
