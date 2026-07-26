package com.yx.flowable.service.impl;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.common.engine.api.FlowableObjectNotFoundException;
import org.flowable.engine.ProcessEngineConfiguration;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.repository.ProcessDefinitionQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.flowable.service.ProcessDefinitionService;
import com.yx.flowable.mapper.ProcessModelExtMapper;
import com.yx.flowable.mapper.ProcessCategoryMapper;
import com.yx.flowable.domain.category.ProcessModelExt;
import com.yx.flowable.domain.category.ProcessCategory;

/**
 * 流程定义服务实现类
 *
 * @author Yx
 */
@Service
public class ProcessDefinitionServiceImpl implements ProcessDefinitionService
{
    private static final Logger log = LoggerFactory.getLogger(ProcessDefinitionServiceImpl.class);

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private ProcessEngineConfiguration processEngineConfiguration;

    @Autowired
    private ProcessModelExtMapper processModelExtMapper;

    @Autowired
    private ProcessCategoryMapper processCategoryMapper;

    @Override
    public List<Map<String, Object>> listDefinitions(String name, String key, Integer pageNum, Integer pageSize)
    {
        ProcessDefinitionQuery query = repositoryService.createProcessDefinitionQuery()
                .latestVersion()
                .orderByProcessDefinitionName()
                .asc();
        
        if (name != null && !name.isEmpty())
        {
            query.processDefinitionNameLike("%" + name + "%");
        }
        if (key != null && !key.isEmpty())
        {
            query.processDefinitionKeyLike("%" + key + "%");
        }

        // 使用分页查询
        int firstResult = (pageNum - 1) * pageSize;
        List<ProcessDefinition> definitions = query.listPage(firstResult, pageSize);

        // 批量查询扩展表，建立 processDefinitionKey -> ProcessModelExt 映射
        List<ProcessModelExt> allExts = processModelExtMapper.selectAll();
        Map<String, ProcessModelExt> extMap = new HashMap<>();
        for (ProcessModelExt ext : allExts) {
            if (ext.getProcessDefinitionKey() != null) {
                extMap.put(ext.getProcessDefinitionKey(), ext);
            }
        }

        // 批量查询分类表，建立 categoryId -> ProcessCategory 映射
        List<ProcessCategory> allCategories = processCategoryMapper.selectAll();
        Map<Long, ProcessCategory> categoryMap = new HashMap<>();
        for (ProcessCategory cat : allCategories) {
            categoryMap.put(cat.getId(), cat);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        
        for (ProcessDefinition def : definitions)
        {
            Map<String, Object> map = new HashMap<>();
            map.put("id", def.getId());
            map.put("name", def.getName());
            map.put("key", def.getKey());
            map.put("version", def.getVersion());
            map.put("deploymentId", def.getDeploymentId());
            map.put("suspended", def.isSuspended());

            // 从扩展表获取分类信息
            ProcessModelExt ext = extMap.get(def.getKey());
            if (ext != null && ext.getCategoryId() != null) {
                map.put("categoryId", ext.getCategoryId());
                ProcessCategory cat = categoryMap.get(ext.getCategoryId());
                map.put("categoryName", cat != null ? cat.getCategoryName() : null);
                map.put("categoryCode", cat != null ? cat.getCategoryCode() : null);
            } else {
                map.put("categoryId", null);
                map.put("categoryName", null);
                map.put("categoryCode", null);
            }
            // 保留原始 Flowable category 字段
            map.put("category", def.getCategory());

            result.add(map);
        }
        
        return result;
    }
    
    @Override
    public long countDefinitions(String name, String key)
    {
        ProcessDefinitionQuery query = repositoryService.createProcessDefinitionQuery()
                .latestVersion();
        
        if (name != null && !name.isEmpty())
        {
            query.processDefinitionNameLike("%" + name + "%");
        }
        if (key != null && !key.isEmpty())
        {
            query.processDefinitionKeyLike("%" + key + "%");
        }
        
        return query.count();
    }

    @Override
    public void suspendDefinition(String definitionId)
    {
        repositoryService.suspendProcessDefinitionById(definitionId, true, null);
    }

    @Override
    public void activateDefinition(String definitionId)
    {
        repositoryService.activateProcessDefinitionById(definitionId, true, null);
    }

    @Override
    public void deleteDefinition(String deploymentId)
    {
        repositoryService.deleteDeployment(deploymentId, true);
    }

    @Override
    public String getDefinitionXml(String definitionId)
    {
        try
        {
            ProcessDefinition definition = repositoryService.getProcessDefinition(definitionId);
            try (InputStream inputStream = repositoryService.getResourceAsStream(
                    definition.getDeploymentId(), definition.getResourceName()))
            {
                return IOUtils.toString(inputStream, StandardCharsets.UTF_8);
            }
        }
        catch (FlowableObjectNotFoundException e)
        {
            log.warn("流程定义不存在: {}", definitionId);
            return null;
        }
        catch (Exception e)
        {
            log.error("获取流程定义XML失败: {}", definitionId, e);
            return null;
        }
    }

    @Override
    public InputStream generateDiagram(String definitionId, String instanceId)
    {
        BpmnModel bpmnModel;
        try
        {
            bpmnModel = repositoryService.getBpmnModel(definitionId);
        }
        catch (FlowableObjectNotFoundException e)
        {
            log.warn("流程定义不存在: {}", definitionId);
            return null;
        }

        List<String> activeActivityIds = Collections.emptyList();
        if (instanceId != null && !instanceId.isEmpty())
        {
            try
            {
                activeActivityIds = runtimeService.getActiveActivityIds(instanceId);
            }
            catch (Exception e)
            {
                log.warn("获取活动节点失败（实例可能已结束）: {}", instanceId, e);
            }
        }

        return processEngineConfiguration.getProcessDiagramGenerator().generateDiagram(
                bpmnModel,
                "png",
                activeActivityIds,
                Collections.emptyList(),
                processEngineConfiguration.getActivityFontName(),
                processEngineConfiguration.getLabelFontName(),
                processEngineConfiguration.getAnnotationFontName(),
                null,
                1.0,
                true
        );
    }
}
