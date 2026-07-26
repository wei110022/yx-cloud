package com.yx.flowable.service.impl.approval;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yx.flowable.domain.approval.ActivityVO;
import com.yx.flowable.domain.approval.CategoryStatsVO;
import com.yx.flowable.domain.approval.ProcessGroupVO;
import com.yx.flowable.domain.approval.TrendPointVO;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.enums.CategoryTypeEnum;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.mapper.ApprovalStatsMapper;
import com.yx.flowable.service.approval.ApprovalStatsService;
import com.yx.flowable.service.approval.UserNameResolver;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.repository.ProcessDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 审批统计 Service 实现
 *
 * @author YX
 */
@Service
public class ApprovalStatsServiceImpl implements ApprovalStatsService
{
    private static final Logger log = LoggerFactory.getLogger(ApprovalStatsServiceImpl.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 日期格式化器（线程安全） */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** actionType 常量 */
    private static final String ACTION_APPROVE = "approve";
    private static final String ACTION_REJECT = "reject";
    private static final String ACTION_WITHDRAW = "withdraw";
    private static final String ACTION_START = "start";

    /** deleteReason 关键字 */
    private static final String REASON_COMPLETED = "completed";
    private static final String REASON_REJECTED = "rejected";
    private static final String REASON_WITHDRAWN = "withdrawn";

    /** days 参数最小值 */
    private static final int MIN_TREND_DAYS = 1;

    /** days 参数最大值 */
    private static final int MAX_TREND_DAYS = 365;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private ApprovalStatsMapper approvalStatsMapper;

    @Autowired
    private FormEngineFeignClient formEngineFeignClient;

    @Autowired
    private UserNameResolver userNameResolver;

    @Override
    public List<CategoryStatsVO> getCategoryStats(String userId)
    {
        List<CategoryStatsVO> result = new ArrayList<>();
        result.add(buildTodoStats(userId));
        result.add(buildDoneStats(userId));
        result.add(buildCopyStats(userId));
        result.add(buildMyStartedStats(userId));
        result.add(buildDraftStats(userId));
        return result;
    }

    @Override
    public List<ProcessGroupVO> getGroupStats(String userId, String category)
    {
        switch (category)
        {
            case "todo":     return approvalStatsMapper.selectTodoGroupStats(userId);
            case "done":     return approvalStatsMapper.selectDoneGroupStats(userId);
            case "cc":       return approvalStatsMapper.selectCopyGroupStats(userId);
            case "myStarted": return approvalStatsMapper.selectMineGroupStats(userId);
            case "myDraft":  return getDraftGroupStats(userId);
            default:         return Collections.emptyList();
        }
    }

    /**
     * 查询草稿分组统计（通过 Feign 调用 form-engine）
     */
    private List<ProcessGroupVO> getDraftGroupStats(String userId)
    {
        AjaxResult result = formEngineFeignClient.getGroupStatsByApprovalStatus(userId, "draft");
        if (!result.isSuccess()) return Collections.emptyList();

        List<ProcessGroupVO> groups = convertData(result, new TypeReference<List<ProcessGroupVO>>() {});
        if (groups == null || groups.isEmpty()) return Collections.emptyList();

        // 补充流程名称（form-engine 只返回 processDefinitionKey + count）
        for (ProcessGroupVO group : groups)
        {
            String key = group.getProcessDefinitionKey();
            if (key == null || key.isEmpty()) continue;
            ProcessDefinition procDef = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionKey(key).latestVersion().singleResult();
            group.setProcessName(procDef != null ? procDef.getName() : key);
        }

        groups.removeIf(g -> g.getProcessDefinitionKey() == null || g.getCount() == null || g.getCount() <= 0);
        groups.sort((a, b) -> b.getCount().compareTo(a.getCount()));
        return groups;
    }

    // ========== 趋势统计与审批动态 ==========

    @Override
    public List<TrendPointVO> getTrendStats(String userId, int days)
    {
        if (days < MIN_TREND_DAYS || days > MAX_TREND_DAYS)
        {
            days = 7;
        }
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(days);
        String startDateStr = startDate.format(DATE_FORMATTER);

        // 查询有数据的日期
        List<TrendPointVO> dbData = approvalStatsMapper.selectTrendStats(userId, startDateStr);

        // 将数据库结果放入 Map，便于按日期查找
        Map<String, Long> dateCountMap = new HashMap<>(dbData.size());
        for (TrendPointVO point : dbData)
        {
            dateCountMap.put(point.getDate(), point.getCount());
        }

        // 补齐所有日期，确保返回 days 条记录
        List<TrendPointVO> result = new ArrayList<>(days);
        for (int i = days; i >= 1; i--)
        {
            LocalDate date = today.minusDays(i - 1);
            String dateStr = date.format(DATE_FORMATTER);
            TrendPointVO point = new TrendPointVO();
            point.setDate(dateStr);
            point.setCount(dateCountMap.getOrDefault(dateStr, 0L));
            result.add(point);
        }
        return result;
    }

    @Override
    public List<ActivityVO> getRecentActivities(String userId, int limit)
    {
        // 1. 查询任务类型的审批动态（已完成的任务）
        List<ActivityVO> taskActivities = approvalStatsMapper.selectRecentActivities(userId, limit);

        // 推断 actionType
        for (ActivityVO activity : taskActivities)
        {
            activity.setActionType(inferActionType(activity.getDeleteReason()));
        }

        // 2. 查询发起类型的审批动态（用户发起的流程实例）
        List<ActivityVO> startActivities = listStartActivities(userId, limit);

        // 3. 合并两类动态，按时间降序排序，取前 limit 条
        List<ActivityVO> merged = new ArrayList<>(taskActivities.size() + startActivities.size());
        merged.addAll(taskActivities);
        merged.addAll(startActivities);
        merged.sort((a, b) -> {
            if (a.getOperateTime() == null && b.getOperateTime() == null)
            {
                return 0;
            }
            if (a.getOperateTime() == null)
            {
                return 1;
            }
            if (b.getOperateTime() == null)
            {
                return -1;
            }
            return b.getOperateTime().compareTo(a.getOperateTime());
        });
        if (merged.size() > limit)
        {
            merged = merged.subList(0, limit);
        }

        // 4. 批量解析操作人姓名
        Set<String> operatorIds = new HashSet<>(merged.size());
        for (ActivityVO activity : merged)
        {
            if (activity.getOperatorId() != null && !activity.getOperatorId().isEmpty())
            {
                operatorIds.add(activity.getOperatorId());
            }
        }
        Map<String, String> nameMap = userNameResolver.resolve(operatorIds);
        for (ActivityVO activity : merged)
        {
            String operatorId = activity.getOperatorId();
            if (operatorId != null && nameMap.containsKey(operatorId))
            {
                activity.setOperatorName(nameMap.get(operatorId));
            }
        }

        return merged;
    }

    /**
     * 查询用户发起的流程实例，构建"发起"类型的审批动态
     */
    private List<ActivityVO> listStartActivities(String userId, int limit)
    {
        List<HistoricProcessInstance> instances = historyService.createHistoricProcessInstanceQuery()
                .startedBy(userId)
                .orderByProcessInstanceStartTime().desc()
                .listPage(0, limit);

        if (instances == null || instances.isEmpty())
        {
            return Collections.emptyList();
        }

        List<ActivityVO> result = new ArrayList<>(instances.size());
        for (HistoricProcessInstance hpi : instances)
        {
            ActivityVO activity = new ActivityVO();
            activity.setProcessInstanceId(hpi.getId());
            activity.setOperatorId(userId);
            activity.setActionType(ACTION_START);
            activity.setOperateTime(hpi.getStartTime());

            // 获取流程名称
            String processName = hpi.getProcessDefinitionName();
            if (processName == null || processName.isEmpty())
            {
                processName = hpi.getProcessDefinitionKey();
            }
            activity.setProcessName(processName);

            result.add(activity);
        }
        return result;
    }

    /**
     * 根据 deleteReason 推断操作类型
     */
    private String inferActionType(String deleteReason)
    {
        if (deleteReason == null || REASON_COMPLETED.equals(deleteReason))
        {
            return ACTION_APPROVE;
        }
        if (deleteReason.contains(REASON_REJECTED))
        {
            return ACTION_REJECT;
        }
        if (deleteReason.contains(REASON_WITHDRAWN))
        {
            return ACTION_WITHDRAW;
        }
        return ACTION_APPROVE;
    }

    // ========== 构建各分类统计 ==========

    private CategoryStatsVO buildTodoStats(String userId)
    {
        return buildStatsFromMapper(CategoryTypeEnum.TODO.getCode(), CategoryTypeEnum.TODO.getLabel(), approvalStatsMapper.selectTodoGroupStats(userId));
    }

    private CategoryStatsVO buildDoneStats(String userId)
    {
        return buildStatsFromMapper(CategoryTypeEnum.DONE.getCode(), CategoryTypeEnum.DONE.getLabel(), approvalStatsMapper.selectDoneGroupStats(userId));
    }

    private CategoryStatsVO buildMyStartedStats(String userId)
    {
        return buildStatsFromMapper(CategoryTypeEnum.MY_STARTED.getCode(), CategoryTypeEnum.MY_STARTED.getLabel(), approvalStatsMapper.selectMineGroupStats(userId));
    }

    private CategoryStatsVO buildCopyStats(String userId)
    {
        return buildStatsFromMapper(CategoryTypeEnum.CC.getCode(), CategoryTypeEnum.CC.getLabel(), approvalStatsMapper.selectCopyGroupStats(userId));
    }

    private CategoryStatsVO buildDraftStats(String userId)
    {
        return buildStatsFromMapper(CategoryTypeEnum.MY_DRAFT.getCode(), CategoryTypeEnum.MY_DRAFT.getLabel(), getDraftGroupStats(userId));
    }

    private CategoryStatsVO buildStatsFromMapper(String type, String name, List<ProcessGroupVO> groups)
    {
        CategoryStatsVO stats = new CategoryStatsVO();
        stats.setType(type);
        stats.setName(name);
        stats.setGroups(groups);
        stats.setTotalCount(groups.stream().mapToLong(g -> g.getCount() != null ? g.getCount() : 0).sum());
        return stats;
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
}
