package com.yx.flowable.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.flowable.engine.HistoryService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricActivityInstanceQuery;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.flowable.task.api.history.HistoricTaskInstanceQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.flowable.service.ProcessHistoryService;

/**
 * 流程历史服务实现类
 *
 * @author Yx
 */
@Service
public class ProcessHistoryServiceImpl implements ProcessHistoryService
{
    @Autowired
    private HistoryService historyService;

    @Override
    public List<Map<String, Object>> listFinishedInstances(String processDefinitionKey, String startTimeBegin, String startTimeEnd)
    {
        HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery()
                .finished()
                .orderByProcessInstanceStartTime()
                .desc();
        
        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }
        if (startTimeBegin != null && !startTimeBegin.isEmpty())
        {
            query.startedAfter(parseDate(startTimeBegin));
        }
        if (startTimeEnd != null && !startTimeEnd.isEmpty())
        {
            query.startedBefore(parseDate(startTimeEnd));
        }
        
        List<HistoricProcessInstance> instances = query.list();
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (HistoricProcessInstance inst : instances)
        {
            Map<String, Object> map = new HashMap<>();
            map.put("id", inst.getId());
            map.put("processDefinitionId", inst.getProcessDefinitionId());
            map.put("processDefinitionName", inst.getProcessDefinitionName());
            map.put("processDefinitionKey", inst.getProcessDefinitionKey());
            map.put("businessKey", inst.getBusinessKey());
            map.put("startTime", inst.getStartTime());
            map.put("endTime", inst.getEndTime());
            map.put("duration", inst.getDurationInMillis());
            result.add(map);
        }
        
        return result;
    }

    @Override
    public long countFinishedInstances(String processDefinitionKey, String startTimeBegin, String startTimeEnd)
    {
        HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery().finished();
        
        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }
        if (startTimeBegin != null && !startTimeBegin.isEmpty())
        {
            query.startedAfter(parseDate(startTimeBegin));
        }
        if (startTimeEnd != null && !startTimeEnd.isEmpty())
        {
            query.startedBefore(parseDate(startTimeEnd));
        }
        
        return query.count();
    }

    @Override
    public List<Map<String, Object>> listDoneTasks(String userId, String startTimeBegin, String startTimeEnd, Integer pageNum, Integer pageSize)
    {
        HistoricTaskInstanceQuery query = historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(userId)
                .finished()
                .orderByTaskCreateTime()
                .desc();
        
        if (startTimeBegin != null && !startTimeBegin.isEmpty())
        {
            query.taskCompletedAfter(parseDate(startTimeBegin));
        }
        if (startTimeEnd != null && !startTimeEnd.isEmpty())
        {
            query.taskCompletedBefore(parseDate(startTimeEnd));
        }
        
        // 使用分页查询
        int firstResult = (pageNum - 1) * pageSize;
        List<HistoricTaskInstance> tasks = query.listPage(firstResult, pageSize);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (HistoricTaskInstance task : tasks)
        {
            Map<String, Object> map = new HashMap<>();
            map.put("id", task.getId());
            map.put("name", task.getName());
            map.put("processInstanceId", task.getProcessInstanceId());
            map.put("processDefinitionId", task.getProcessDefinitionId());
            map.put("assignee", task.getAssignee());
            map.put("startTime", task.getStartTime());
            map.put("endTime", task.getEndTime());
            map.put("duration", task.getDurationInMillis());
            result.add(map);
        }
        
        return result;
    }

    @Override
    public long countDoneTasks(String userId, String startTimeBegin, String startTimeEnd)
    {
        HistoricTaskInstanceQuery query = historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(userId)
                .finished();
        
        if (startTimeBegin != null && !startTimeBegin.isEmpty())
        {
            query.taskCompletedAfter(parseDate(startTimeBegin));
        }
        if (startTimeEnd != null && !startTimeEnd.isEmpty())
        {
            query.taskCompletedBefore(parseDate(startTimeEnd));
        }
        
        return query.count();
    }

    @Override
    public List<Map<String, Object>> listActivities(String processInstanceId)
    {
        HistoricActivityInstanceQuery query = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricActivityInstanceId()
                .asc();
        
        List<HistoricActivityInstance> activities = query.list();
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (HistoricActivityInstance activity : activities)
        {
            Map<String, Object> map = new HashMap<>();
            map.put("id", activity.getId());
            map.put("activityId", activity.getActivityId());
            map.put("activityName", activity.getActivityName());
            map.put("activityType", activity.getActivityType());
            map.put("processInstanceId", activity.getProcessInstanceId());
            map.put("startTime", activity.getStartTime());
            map.put("endTime", activity.getEndTime());
            map.put("duration", activity.getDurationInMillis());
            map.put("assignee", activity.getAssignee());
            result.add(map);
        }
        
        return result;
    }

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private Date parseDate(String dateStr)
    {
        try
        {
            LocalDateTime ldt = LocalDateTime.parse(dateStr, DATETIME_FORMATTER);
            return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
        }
        catch (Exception e)
        {
            try
            {
                LocalDate ld = LocalDate.parse(dateStr, DATE_FORMATTER);
                return Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
            }
            catch (Exception ex)
            {
                return null;
            }
        }
    }
}
