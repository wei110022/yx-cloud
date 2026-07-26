package com.yx.flowable.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.flowable.common.engine.api.FlowableObjectNotFoundException;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.flowable.domain.category.ProcessModelExt;
import com.yx.flowable.mapper.ProcessModelExtMapper;
import com.yx.flowable.service.FlowableTaskService;

/**
 * Flowable 任务服务实现类
 *
 * @author Yx
 */
@Service
public class FlowableTaskServiceImpl implements FlowableTaskService
{
    @Autowired
    private TaskService taskService;

    @Autowired
    private ProcessModelExtMapper processModelExtMapper;


    @Override
    public List<Map<String, Object>> listTodoTasks(String userId, Long categoryId, Integer pageNum, Integer pageSize)
    {
        // 当指定分类时，先查询该分类下的所有 processDefinitionKey
        List<String> keys = null;
        if (categoryId != null)
        {
            List<ProcessModelExt> models = processModelExtMapper.selectByCategoryId(categoryId);
            if (models == null || models.isEmpty())
            {
                return Collections.emptyList();
            }
            keys = models.stream()
                    .map(ProcessModelExt::getProcessDefinitionKey)
                    .filter(k -> k != null && !k.isEmpty())
                    .collect(Collectors.toList());
            if (keys.isEmpty())
            {
                return Collections.emptyList();
            }
        }

        TaskQuery query = taskService.createTaskQuery()
                .or().taskAssignee(userId).taskCandidateUser(userId).endOr()
                .orderByTaskCreateTime().desc();

        if (keys != null)
        {
            query.processDefinitionKeyIn(keys);
        }

        // 使用分页查询
        int firstResult = (pageNum - 1) * pageSize;
        List<Task> tasks = query.listPage(firstResult, pageSize);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Task task : tasks)
        {
            Map<String, Object> map = new HashMap<>();
            map.put("id", task.getId());
            map.put("name", task.getName());
            map.put("assignee", task.getAssignee());
            map.put("processInstanceId", task.getProcessInstanceId());
            map.put("processDefinitionId", task.getProcessDefinitionId());
            map.put("createTime", task.getCreateTime());
            map.put("description", task.getDescription());
            result.add(map);
        }
        
        return result;
    }

    @Override
    public long countTodoTasks(String userId)
    {
        return countTodoTasks(userId, null);
    }

    @Override
    public long countTodoTasks(String userId, Long categoryId)
    {
        // 当指定分类时，先查询该分类下的所有 processDefinitionKey
        List<String> keys = null;
        if (categoryId != null)
        {
            List<ProcessModelExt> models = processModelExtMapper.selectByCategoryId(categoryId);
            if (models == null || models.isEmpty())
            {
                return 0;
            }
            keys = models.stream()
                    .map(ProcessModelExt::getProcessDefinitionKey)
                    .filter(k -> k != null && !k.isEmpty())
                    .collect(Collectors.toList());
            if (keys.isEmpty())
            {
                return 0;
            }
        }

        TaskQuery query = taskService.createTaskQuery()
                .or().taskAssignee(userId).taskCandidateUser(userId).endOr();

        if (keys != null)
        {
            query.processDefinitionKeyIn(keys);
        }

        return query.count();
    }

    @Override
    public void claimTask(String taskId, String userId)
    {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null)
        {
            throw new FlowableObjectNotFoundException("任务不存在或已完成", Task.class);
        }
        taskService.claim(taskId, userId);
    }

    @Override
    public void completeTask(String taskId, Map<String, Object> variables)
    {
        if (variables != null && !variables.isEmpty())
        {
            taskService.complete(taskId, variables);
        }
        else
        {
            taskService.complete(taskId);
        }
    }

    @Override
    public void delegateTask(String taskId, String userId)
    {
        taskService.delegateTask(taskId, userId);
    }

    @Override
    public void transferTask(String taskId, String userId)
    {
        taskService.setAssignee(taskId, userId);
    }
}
