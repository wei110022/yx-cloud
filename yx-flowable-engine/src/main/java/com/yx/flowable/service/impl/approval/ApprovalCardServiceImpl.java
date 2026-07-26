package com.yx.flowable.service.impl.approval;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yx.flowable.domain.approval.FlowableCc;
import com.yx.flowable.domain.approval.TaskCardVO;
import com.yx.flowable.domain.enums.ApprovalStatusEnum;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.mapper.FlowableCcMapper;
import com.yx.flowable.service.approval.ApprovalCardService;
import com.yx.flowable.service.approval.UserNameResolver;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 审批卡片 Service 实现
 * 
 * @author YX
 */
@Service
public class ApprovalCardServiceImpl implements ApprovalCardService
{
    private static final Logger log = LoggerFactory.getLogger(ApprovalCardServiceImpl.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    @Autowired
    private org.flowable.engine.TaskService taskService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private UserNameResolver userNameResolver;

    @Autowired
    private FlowableCcMapper flowableCcMapper;

    @Autowired
    private FormEngineFeignClient formEngineFeignClient;

    @Override
    public List<TaskCardVO> getTodoCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize)
    {
        org.flowable.task.api.TaskQuery query = taskService.createTaskQuery()
                .or().taskAssignee(userId).taskCandidateUser(userId).endOr()
                .orderByTaskCreateTime().desc();

        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }

        int firstResult = (pageNum - 1) * pageSize;
        List<Task> tasks = query.listPage(firstResult, pageSize);

        List<TaskCardVO> cards = convertTasksToCards(tasks);

        // 批量转换发起人用户名为中文名称
        List<String> initiators = cards.stream()
                .map(TaskCardVO::getInitiator)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<String, String> nameMap = userNameResolver.resolve(initiators);
        cards.forEach(card -> {
            String nickName = nameMap.get(card.getInitiator());
            card.setInitiatorName(nickName != null ? nickName : card.getInitiator());
        });

        return cards;
    }

    @Override
    public long countTodoCards(String userId, String processDefinitionKey)
    {
        org.flowable.task.api.TaskQuery query = taskService.createTaskQuery()
                .or().taskAssignee(userId).taskCandidateUser(userId).endOr();

        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }

        return query.count();
    }

    @Override
    public List<TaskCardVO> getDoneCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize)
    {
        org.flowable.task.api.history.HistoricTaskInstanceQuery query = historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(userId)
                .finished()
                .orderByTaskCreateTime().desc();

        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }

        int firstResult = (pageNum - 1) * pageSize;
        List<HistoricTaskInstance> tasks = query.listPage(firstResult, pageSize);

        List<TaskCardVO> cards = convertHistoricTasksToCards(tasks);

        // 批量转换发起人用户名为中文名称
        List<String> initiators = cards.stream()
                .map(TaskCardVO::getInitiator)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<String, String> nameMap = userNameResolver.resolve(initiators);
        cards.forEach(card -> {
            String nickName = nameMap.get(card.getInitiator());
            card.setInitiatorName(nickName != null ? nickName : card.getInitiator());
        });

        return cards;
    }

    @Override
    public long countDoneCards(String userId, String processDefinitionKey)
    {
        org.flowable.task.api.history.HistoricTaskInstanceQuery query = historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(userId)
                .finished();

        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }

        return query.count();
    }

    @Override
    public List<TaskCardVO> getMyStartedCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize)
    {
        // 查历史流程实例（包含运行中和已结束的）
        org.flowable.engine.history.HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery()
                .startedBy(userId)
                .orderByProcessInstanceStartTime().desc();

        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }

        int firstResult = (pageNum - 1) * pageSize;
        List<org.flowable.engine.history.HistoricProcessInstance> instances = query.listPage(firstResult, pageSize);

        List<TaskCardVO> cards = new ArrayList<>();
        for (org.flowable.engine.history.HistoricProcessInstance instance : instances)
        {
            TaskCardVO card = new TaskCardVO();
            card.setId(instance.getId());
            card.setProcessInstanceId(instance.getId());
            card.setInitiator(instance.getStartUserId());
            card.setStartTime(instance.getStartTime());
            card.setEndTime(instance.getEndTime());

            if (instance.getEndTime() != null)
            {
                card.setStatus(ApprovalStatusEnum.ENDED.getLabel());
            }
            else
            {
                // 运行中：检查是否挂起
                org.flowable.engine.runtime.ProcessInstance running = runtimeService.createProcessInstanceQuery()
                        .processInstanceId(instance.getId()).singleResult();
                if (running != null && running.isSuspended())
                {
                    card.setStatus(ApprovalStatusEnum.SUSPENDED.getLabel());
                }
                else
                {
                    card.setStatus(ApprovalStatusEnum.IN_PROGRESS.getLabel());
                }
            }

            // 获取流程定义信息
            ProcessDefinition procDef = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionId(instance.getProcessDefinitionId())
                    .singleResult();
            if (procDef != null)
            {
                card.setProcessDefinitionKey(procDef.getKey());
                card.setProcessName(procDef.getName());
            }

            // 获取当前任务（运行中时）
            if (instance.getEndTime() == null)
            {
                List<Task> tasks = taskService.createTaskQuery()
                        .processInstanceId(instance.getId())
                        .list();
                if (!tasks.isEmpty())
                {
                    card.setCurrentTaskName(tasks.get(0).getName());
                }
            }

            cards.add(card);
        }

        // 批量转换发起人用户名为中文名称
        resolveInitiatorNames(cards);

        return cards;
    }

    @Override
    public long countMyStartedCards(String userId, String processDefinitionKey)
    {
        org.flowable.engine.history.HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery()
                .startedBy(userId);

        if (processDefinitionKey != null && !processDefinitionKey.isEmpty())
        {
            query.processDefinitionKey(processDefinitionKey);
        }

        return query.count();
    }

    /**
     * 转换任务列表为卡片列表
     */
    private List<TaskCardVO> convertTasksToCards(List<Task> tasks)
    {
        List<TaskCardVO> cards = new ArrayList<>();
        for (Task task : tasks)
        {
            TaskCardVO card = new TaskCardVO();
            card.setId(task.getId());
            card.setTaskId(task.getId());
            card.setProcessInstanceId(task.getProcessInstanceId());
            card.setTaskName(task.getName());
            card.setStartTime(task.getCreateTime());
            card.setStatus(ApprovalStatusEnum.IN_PROGRESS.getLabel());
            card.setCurrentTaskName(task.getName());

            // 获取流程定义信息
            ProcessDefinition procDef = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionId(task.getProcessDefinitionId())
                    .singleResult();
            if (procDef != null)
            {
                card.setProcessDefinitionKey(procDef.getKey());
                card.setProcessName(procDef.getName());
            }

            // 获取发起人
            ProcessInstance instance = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(task.getProcessInstanceId())
                    .singleResult();
            if (instance != null)
            {
                card.setInitiator(instance.getStartUserId());
            }

            cards.add(card);
        }
        return cards;
    }

    /**
     * 转换历史任务列表为卡片列表
     */
    private List<TaskCardVO> convertHistoricTasksToCards(List<HistoricTaskInstance> tasks)
    {
        List<TaskCardVO> cards = new ArrayList<>();
        for (HistoricTaskInstance task : tasks)
        {
            TaskCardVO card = new TaskCardVO();
            card.setId(task.getId());
            card.setTaskId(task.getId());
            card.setProcessInstanceId(task.getProcessInstanceId());
            card.setTaskName(task.getName());
            card.setStartTime(task.getStartTime());
            card.setEndTime(task.getEndTime());
            card.setStatus(ApprovalStatusEnum.COMPLETED.getLabel());

            // 计算耗时
            if (task.getDurationInMillis() != null)
            {
                card.setDuration(formatDuration(task.getDurationInMillis()));
            }

            // 获取流程定义信息
            ProcessDefinition procDef = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionId(task.getProcessDefinitionId())
                    .singleResult();
            if (procDef != null)
            {
                card.setProcessDefinitionKey(procDef.getKey());
                card.setProcessName(procDef.getName());
            }

            // 获取发起人
            org.flowable.engine.runtime.ProcessInstance instance = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(task.getProcessInstanceId())
                    .singleResult();
            if (instance != null)
            {
                card.setInitiator(instance.getStartUserId());
            }

            cards.add(card);
        }
        return cards;
    }

    /**
     * 转换流程实例列表为卡片列表
     */
    private List<TaskCardVO> convertInstancesToCards(List<ProcessInstance> instances)
    {
        List<TaskCardVO> cards = new ArrayList<>();
        for (ProcessInstance instance : instances)
        {
            TaskCardVO card = new TaskCardVO();
            card.setId(instance.getId());
            card.setProcessInstanceId(instance.getId());
            card.setInitiator(instance.getStartUserId());
            card.setStartTime(instance.getStartTime());
            card.setStatus(instance.isSuspended() ? ApprovalStatusEnum.SUSPENDED.getLabel() : ApprovalStatusEnum.IN_PROGRESS.getLabel());

            // 获取流程定义信息
            ProcessDefinition procDef = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionId(instance.getProcessDefinitionId())
                    .singleResult();
            if (procDef != null)
            {
                card.setProcessDefinitionKey(procDef.getKey());
                card.setProcessName(procDef.getName());
            }

            // 获取当前任务
            List<Task> tasks = taskService.createTaskQuery()
                    .processInstanceId(instance.getId())
                    .list();
            if (!tasks.isEmpty())
            {
                card.setCurrentTaskName(tasks.get(0).getName());
            }

            cards.add(card);
        }
        return cards;
    }

    /**
     * 格式化耗时
     */
    private String formatDuration(Long millis)
    {
        if (millis == null)
        {
            return "";
        }

        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0)
        {
            return days + "天";
        }
        else if (hours > 0)
        {
            return hours + "小时";
        }
        else if (minutes > 0)
        {
            return minutes + "分钟";
        }
        else
        {
            return seconds + "秒";
        }
    }
    
    @Override
    public List<TaskCardVO> getCcCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize)
    {
        int offset = (pageNum - 1) * pageSize;
        List<FlowableCc> ccList = flowableCcMapper.selectByUserId(userId, processDefinitionKey, offset, pageSize);

        List<TaskCardVO> cards = new ArrayList<>();
        for (FlowableCc cc : ccList)
        {
            TaskCardVO card = new TaskCardVO();
            card.setId(String.valueOf(cc.getId()));
            card.setProcessInstanceId(cc.getProcessInstanceId());
            card.setProcessDefinitionKey(cc.getProcessDefinitionKey());
            card.setProcessName(cc.getProcessName());
            card.setTaskName(cc.getTaskName());
            card.setStartTime(cc.getCreateTime());
            card.setInitiator(cc.getInitiatorId());

            // 查询流程当前状态（同库 ACT_HI_PROCINST）
            org.flowable.engine.history.HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(cc.getProcessInstanceId())
                    .singleResult();
            if (hpi != null)
            {
                card.setStatus(hpi.getEndTime() != null ? ApprovalStatusEnum.ENDED.getLabel() : ApprovalStatusEnum.IN_PROGRESS.getLabel());
            }

            // 获取当前任务名称（同库 ACT_RU_TASK）
            List<Task> tasks = taskService.createTaskQuery()
                    .processInstanceId(cc.getProcessInstanceId())
                    .list();
            if (!tasks.isEmpty())
            {
                card.setCurrentTaskName(tasks.get(0).getName());
            }

            cards.add(card);
        }

        // 批量转换发起人用户名为中文名称（通过 Feign 调用 system 服务）
        List<String> initiators = cards.stream()
                .map(TaskCardVO::getInitiator)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<String, String> nameMap = userNameResolver.resolve(initiators);
        cards.forEach(card -> {
            String nickName = nameMap.get(card.getInitiator());
            card.setInitiatorName(nickName != null ? nickName : card.getInitiator());
        });

        return cards;
    }
    
    @Override
    public long countCcCards(String userId, String processDefinitionKey)
    {
        return flowableCcMapper.countByUserId(userId, processDefinitionKey);
    }
    
    @Override
    @SuppressWarnings("unchecked")
    public List<TaskCardVO> getDraftCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize)
    {
        List<TaskCardVO> cards = new ArrayList<>();
        try {
            AjaxResult result = formEngineFeignClient.listByApprovalStatus(
                    userId, "draft", processDefinitionKey, pageNum, pageSize);
            if (result == null || !result.isSuccess()) return cards;

            Map<String, Object> dataMap = convertData(result, new TypeReference<Map<String, Object>>() {});
            if (dataMap == null) return cards;

            List<Map<String, Object>> rows = MAPPER.convertValue(
                    dataMap.get("rows"), new TypeReference<List<Map<String, Object>>>() {});
            if (rows == null) return cards;

            for (Map<String, Object> row : rows) {
                TaskCardVO card = new TaskCardVO();
                card.setId(row.get("id") != null ? row.get("id").toString() : null);
                card.setProcessInstanceId(row.get("processInstanceId") != null ? row.get("processInstanceId").toString() : null);
                card.setProcessDefinitionKey(row.get("processDefinitionKey") != null ? row.get("processDefinitionKey").toString() : null);
                card.setInitiator(userId);
                card.setStatus(ApprovalStatusEnum.DRAFT.getLabel());

                // 通过 processDefinitionKey 获取流程名称
                String procDefKey = card.getProcessDefinitionKey();
                if (procDefKey != null && !procDefKey.isEmpty()) {
                    ProcessDefinition procDef = repositoryService.createProcessDefinitionQuery()
                            .processDefinitionKey(procDefKey).latestVersion().singleResult();
                    if (procDef != null) card.setProcessName(procDef.getName());
                }

                // 解析创建时间
                Object createTime = row.get("createTime");
                if (createTime instanceof String) {
                    try {
                        java.time.LocalDateTime ldt = java.time.LocalDateTime.parse((String) createTime,
                                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                        card.setStartTime(java.util.Date.from(ldt.atZone(java.time.ZoneId.systemDefault()).toInstant()));
                    } catch (Exception ignored) {}
                } else if (createTime instanceof Number) {
                    card.setStartTime(new java.util.Date(((Number) createTime).longValue()));
                }

                cards.add(card);
            }
        } catch (Exception e) {
            log.warn("加载草稿卡片失败: {}", e.getMessage());
        }

        // 批量转换发起人用户名为中文名称
        resolveInitiatorNames(cards);
        return cards;
    }

    @Override
    public long countDraftCards(String userId, String processDefinitionKey)
    {
        try {
            AjaxResult result = formEngineFeignClient.listByApprovalStatus(
                    userId, "draft", processDefinitionKey, 1, 1);
            if (result == null || !result.isSuccess()) return 0;

            Map<String, Object> dataMap = convertData(result, new TypeReference<Map<String, Object>>() {});
            if (dataMap == null) return 0;

            Object total = dataMap.get("total");
            if (total != null) return Long.parseLong(total.toString());
        } catch (Exception e) {
            log.warn("统计草稿数量失败: {}", e.getMessage());
        }
        return 0;
    }
    
    @Override
    public List<TaskCardVO> getTodoCardsWithFilter(String userId, String processDefinitionKey,
                                                     String status, String startUserName,
                                                     String startTime, String endTime,
                                                     Integer pageNum, Integer pageSize)
    {
        // 获取较大范围的数据，在内存中过滤
        List<TaskCardVO> allCards = getTodoCards(userId, processDefinitionKey, 1, 500);
        List<TaskCardVO> filtered = filterCards(allCards, status, startUserName, startTime, endTime);
        // 手动分页
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, filtered.size());
        if (start >= filtered.size()) return new ArrayList<>();
        return filtered.subList(start, end);
    }
    
    @Override
    public List<TaskCardVO> getDoneCardsWithFilter(String userId, String processDefinitionKey,
                                                     String status, String startUserName,
                                                     String startTime, String endTime,
                                                     Integer pageNum, Integer pageSize)
    {
        List<TaskCardVO> allCards = getDoneCards(userId, processDefinitionKey, 1, 500);
        List<TaskCardVO> filtered = filterCards(allCards, status, startUserName, startTime, endTime);
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, filtered.size());
        if (start >= filtered.size()) return new ArrayList<>();
        return filtered.subList(start, end);
    }

    /**
     * 内存过滤卡片列表
     */
    private List<TaskCardVO> filterCards(List<TaskCardVO> cards, String status,
                                          String startUserName, String startTime, String endTime)
    {
        java.time.format.DateTimeFormatter dateOnly = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd");
        return cards.stream().filter(card -> {
            // 按状态过滤
            if (status != null && !status.isEmpty() && !status.equals(card.getStatus())) {
                return false;
            }
            // 按发起人过滤（模糊匹配昵称或用户名）
            if (startUserName != null && !startUserName.isEmpty()) {
                String initiator = card.getInitiator() != null ? card.getInitiator() : "";
                String initiatorName = card.getInitiatorName() != null ? card.getInitiatorName() : "";
                if (!initiator.contains(startUserName) && !initiatorName.contains(startUserName)) {
                    return false;
                }
            }
            // 按时间范围过滤
            if (startTime != null && !startTime.isEmpty() && card.getStartTime() != null) {
                try {
                    java.time.LocalDate filterStartDate = java.time.LocalDate.parse(startTime, dateOnly);
                    java.util.Date filterStart = java.util.Date.from(filterStartDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
                    if (card.getStartTime().before(filterStart)) return false;
                } catch (Exception ignored) {}
            }
            if (endTime != null && !endTime.isEmpty() && card.getStartTime() != null) {
                try {
                    java.time.LocalDate filterEndDate = java.time.LocalDate.parse(endTime, dateOnly);
                    // 加一天，使 endTime 包含当天
                    java.util.Date filterEnd = java.util.Date.from(filterEndDate.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
                    if (card.getStartTime().after(filterEnd)) return false;
                } catch (Exception ignored) {}
            }
            return true;
        }).collect(Collectors.toList());
    }

    // ========== Feign 返回值转换工具 ==========

    /**
     * 从 AjaxResult 中提取 data 字段并用 Jackson 转换为目标类型
     */
    private <T> T convertData(AjaxResult result, TypeReference<T> typeRef)
    {
        try
        {
            Object data = result.get(AjaxResult.DATA_TAG);
            if (data == null) return null;
            return MAPPER.convertValue(data, typeRef);
        }
        catch (Exception e)
        {
            log.warn("Feign 返回值转换失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 批量转换发起人用户名为中文名称
     */
    private void resolveInitiatorNames(List<TaskCardVO> cards)
    {
        List<String> initiators = cards.stream()
                .map(TaskCardVO::getInitiator)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<String, String> nameMap = userNameResolver.resolve(initiators);
        cards.forEach(card -> {
            String nickName = nameMap.get(card.getInitiator());
            card.setInitiatorName(nickName != null ? nickName : card.getInitiator());
        });
    }
}
