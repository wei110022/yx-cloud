package com.yx.flowable.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.flowable.engine.IdentityService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.engine.runtime.ProcessInstanceQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.flowable.service.ProcessInstanceService;

/**
 * 流程实例服务实现类
 *
 * @author Yx
 */
@Service
public class ProcessInstanceServiceImpl implements ProcessInstanceService
{
    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private IdentityService identityService;

    @Override
    public Map<String, Object> startProcess(String processDefinitionKey, String businessKey, Map<String, Object> variables)
    {
        if (processDefinitionKey == null || processDefinitionKey.isEmpty())
        {
            throw new IllegalArgumentException("processDefinitionKey 不能为空");
        }

        // 从流程变量中获取提交人，设置为流程发起人
        String userId = null;
        if (variables != null)
        {
            Object submitUser = variables.get(com.yx.flowable.constants.FlowableConstants.VAR_SUBMIT_USER);
            if (submitUser != null)
            {
                userId = submitUser.toString();
            }
        }
        if (userId != null && !userId.isEmpty())
        {
            identityService.setAuthenticatedUserId(userId);
        }

        try
        {
            ProcessInstance instance;
            if (businessKey != null && !businessKey.isEmpty())
            {
                if (variables != null && !variables.isEmpty())
                {
                    instance = runtimeService.startProcessInstanceByKey(processDefinitionKey, businessKey, variables);
                }
                else
                {
                    instance = runtimeService.startProcessInstanceByKey(processDefinitionKey, businessKey);
                }
            }
            else
            {
                if (variables != null && !variables.isEmpty())
                {
                    instance = runtimeService.startProcessInstanceByKey(processDefinitionKey, variables);
                }
                else
                {
                    instance = runtimeService.startProcessInstanceByKey(processDefinitionKey);
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("processInstanceId", instance.getId());
            result.put("processDefinitionId", instance.getProcessDefinitionId());
            result.put("processDefinitionKey", instance.getProcessDefinitionKey());
            result.put("processDefinitionName", instance.getProcessDefinitionName());
            result.put("businessKey", instance.getBusinessKey());
            result.put("startTime", instance.getStartTime());
            
            return result;
        }
        finally
        {
            // 清除认证上下文，避免影响后续请求
            identityService.setAuthenticatedUserId(null);
        }
    }

    @Override
    public List<Map<String, Object>> listInstances(String processDefinitionKey, String startedBy, String businessKey, Integer pageNum, Integer pageSize)
    {
        ProcessInstanceQuery query = runtimeService.createProcessInstanceQuery().orderByProcessInstanceId().desc();
        
        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }
        if (startedBy != null && !startedBy.isEmpty())
        {
            query.startedBy(startedBy);
        }
        if (businessKey != null && !businessKey.isEmpty())
        {
            query.processInstanceBusinessKey(businessKey);
        }

        // 使用分页查询
        int firstResult = (pageNum - 1) * pageSize;
        List<ProcessInstance> instances = query.listPage(firstResult, pageSize);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (ProcessInstance inst : instances)
        {
            Map<String, Object> map = new HashMap<>();
            map.put("id", inst.getId());
            map.put("processDefinitionId", inst.getProcessDefinitionId());
            map.put("processDefinitionKey", inst.getProcessDefinitionKey());
            map.put("processDefinitionName", inst.getProcessDefinitionName());
            map.put("businessKey", inst.getBusinessKey());
            map.put("startedBy", inst.getStartUserId());
            map.put("startTime", inst.getStartTime());
            map.put("suspended", inst.isSuspended());
            result.add(map);
        }
        
        return result;
    }

    @Override
    public long countInstances(String processDefinitionKey, String startedBy, String businessKey)
    {
        ProcessInstanceQuery query = runtimeService.createProcessInstanceQuery();
        
        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }
        if (startedBy != null && !startedBy.isEmpty())
        {
            query.startedBy(startedBy);
        }
        if (businessKey != null && !businessKey.isEmpty())
        {
            query.processInstanceBusinessKey(businessKey);
        }
        
        return query.count();
    }

    @Override
    public void suspendInstance(String instanceId)
    {
        runtimeService.suspendProcessInstanceById(instanceId);
    }

    @Override
    public void activateInstance(String instanceId)
    {
        runtimeService.activateProcessInstanceById(instanceId);
    }

    @Override
    public void deleteInstance(String instanceId, String reason)
    {
        if (reason == null || reason.isEmpty())
        {
            reason = "用户手动终止";
        }
        runtimeService.deleteProcessInstance(instanceId, reason);
    }
}
