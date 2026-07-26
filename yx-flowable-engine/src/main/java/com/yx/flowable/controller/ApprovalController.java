package com.yx.flowable.controller;

import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.common.web.page.TableDataInfo;
import com.yx.flowable.constants.FlowableConstants;
import com.yx.flowable.domain.approval.ActivityVO;
import com.yx.flowable.domain.approval.CategoryStatsVO;
import com.yx.flowable.domain.approval.ProcessGroupVO;
import com.yx.flowable.domain.approval.ProcessNodeVO;
import com.yx.flowable.domain.approval.TaskCardVO;
import com.yx.flowable.domain.approval.TaskDetailVO;
import com.yx.flowable.domain.approval.TrendPointVO;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.service.approval.ApprovalCardService;
import com.yx.flowable.service.approval.ApprovalDetailService;
import com.yx.flowable.service.approval.ApprovalStatsService;
import com.yx.flowable.service.approval.FlowableCcService;
import com.yx.flowable.service.approval.UserNameResolver;
import com.yx.flowable.service.approval.MessageNotifyHelper;
import com.yx.flowable.service.FlowService;
import org.flowable.bpmn.model.*;
import org.flowable.bpmn.model.Process;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.repository.ProcessDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 审批中心 Controller
 * 
 * @author YX
 */
@RestController
@RequestMapping("/approval")
public class ApprovalController
{
    private static final Logger log = LoggerFactory.getLogger(ApprovalController.class);

    @Autowired
    private ApprovalStatsService statsService;

    @Autowired
    private ApprovalCardService cardService;
    
    @Autowired
    private ApprovalDetailService detailService;

    @Autowired
    private FormEngineFeignClient formEngineFeignClient;

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private FlowService flowService;

    @Autowired
    private FlowableCcService ccService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private UserNameResolver userNameResolver;

    @Autowired
    private MessageNotifyHelper messageNotifyHelper;

    @Autowired
    private org.flowable.engine.TaskService taskService;

    /**
     * 获取分类统计
     */
    @GetMapping("/stats/categories")
    public AjaxResult getCategoryStats(@RequestParam String userId)
    {
        List<CategoryStatsVO> stats = statsService.getCategoryStats(userId);
        return AjaxResult.success(stats);
    }

    /**
     * 获取指定分类下按流程定义名称分组的统计数据
     *
     * @param category 一级分类：todo/done/copy/mine/draft
     * @param userId   用户 ID
     * @return 分组统计列表，仅包含 count > 0 的分组项
     */
    @GetMapping("/stats/groups")
    public AjaxResult getGroupStats(@RequestParam String category,
                                     @RequestParam String userId)
    {
        List<ProcessGroupVO> groups = statsService.getGroupStats(userId, category);
        log.info("getGroupStats 返回: category={}, userId={}, groups.size={}", category, userId, groups != null ? groups.size() : "null");
        return AjaxResult.success(groups);
    }

    /**
     * 获取审批趋势统计（按天聚合审批完成数）
     *
     * @param userId 用户 ID
     * @param days   统计天数（7 或 30），默认 7
     * @return 每日审批完成数列表
     */
    @GetMapping("/stats/trend")
    public AjaxResult getTrendStats(@RequestParam String userId,
                                     @RequestParam(defaultValue = "7") Integer days)
    {
        List<TrendPointVO> data = statsService.getTrendStats(userId, days);
        return AjaxResult.success(data);
    }

    /**
     * 获取最近审批动态
     *
     * @param userId 用户 ID
     * @param limit  返回条数上限，默认 10
     * @return 审批动态列表，按操作时间降序排列
     */
    @GetMapping("/stats/activities")
    public AjaxResult getRecentActivities(@RequestParam String userId,
                                           @RequestParam(defaultValue = "10") Integer limit)
    {
        List<ActivityVO> data = statsService.getRecentActivities(userId, limit);
        return AjaxResult.success(data);
    }

    /**
     * 获取待办卡片列表
     */
    @GetMapping("/todo/cards")
    public TableDataInfo getTodoCards(@RequestParam String userId,
                                       @RequestParam(required = false) String processDefinitionKey,
                                       @RequestParam(defaultValue = "1") Integer pageNum,
                                       @RequestParam(defaultValue = "20") Integer pageSize)
    {
        List<TaskCardVO> rows = cardService.getTodoCards(userId, processDefinitionKey, pageNum, pageSize);
        long total = cardService.countTodoCards(userId, processDefinitionKey);

        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }

    /**
     * 获取已办卡片列表
     */
    @GetMapping("/done/cards")
    public TableDataInfo getDoneCards(@RequestParam String userId,
                                       @RequestParam(required = false) String processDefinitionKey,
                                       @RequestParam(defaultValue = "1") Integer pageNum,
                                       @RequestParam(defaultValue = "20") Integer pageSize)
    {
        List<TaskCardVO> rows = cardService.getDoneCards(userId, processDefinitionKey, pageNum, pageSize);
        long total = cardService.countDoneCards(userId, processDefinitionKey);

        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }

    /**
     * 获取我发起的卡片列表
     */
    @GetMapping("/my-started/cards")
    public TableDataInfo getMyStartedCards(@RequestParam String userId,
                                            @RequestParam(required = false) String processDefinitionKey,
                                            @RequestParam(defaultValue = "1") Integer pageNum,
                                            @RequestParam(defaultValue = "20") Integer pageSize)
    {
        List<TaskCardVO> rows = cardService.getMyStartedCards(userId, processDefinitionKey, pageNum, pageSize);
        long total = cardService.countMyStartedCards(userId, processDefinitionKey);

        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }
    
    /**
     * 获取抄送卡片列表
     */
    @GetMapping("/cc/cards")
    public TableDataInfo getCcCards(@RequestParam String userId,
                                     @RequestParam(required = false) String processDefinitionKey,
                                     @RequestParam(defaultValue = "1") Integer pageNum,
                                     @RequestParam(defaultValue = "20") Integer pageSize)
    {
        List<TaskCardVO> rows = cardService.getCcCards(userId, processDefinitionKey, pageNum, pageSize);
        long total = cardService.countCcCards(userId, processDefinitionKey);

        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }
    
    /**
     * 获取草稿卡片列表
     */
    @GetMapping("/draft/cards")
    public TableDataInfo getDraftCards(@RequestParam String userId,
                                        @RequestParam(required = false) String processDefinitionKey,
                                        @RequestParam(defaultValue = "1") Integer pageNum,
                                        @RequestParam(defaultValue = "20") Integer pageSize)
    {
        List<TaskCardVO> rows = cardService.getDraftCards(userId, processDefinitionKey, pageNum, pageSize);
        long total = cardService.countDraftCards(userId, processDefinitionKey);

        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }
    
    /**
     * 删除草稿
     */
    @DeleteMapping("/draft/{draftId}")
    public AjaxResult deleteDraft(@PathVariable Long draftId,
                                   @RequestParam String userId)
    {
        try {
            AjaxResult result = formEngineFeignClient.deleteDraft(draftId, userId);
            if (result != null && result.isSuccess()) {
                return AjaxResult.success("删除成功");
            }
            return AjaxResult.error(result != null ? (String) result.get("msg") : "删除失败");
        } catch (Exception e) {
            log.error("删除草稿失败, draftId={}", draftId, e);
            return AjaxResult.error("删除失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取待办任务详情
     */
    @GetMapping("/todo/detail/{taskId}")
    public AjaxResult getTodoDetail(@PathVariable String taskId,
                                     @RequestParam String userId)
    {
        TaskDetailVO detail = detailService.getTaskDetail(taskId, userId);
        return AjaxResult.success(detail);
    }
    
    /**
     * 获取流程实例详情（用于已办、我发起的等）
     */
    @GetMapping("/instance/detail/{processInstanceId}")
    public AjaxResult getInstanceDetail(@PathVariable String processInstanceId,
                                         @RequestParam String userId,
                                         @RequestParam(required = false) String category)
    {
        TaskDetailVO detail = detailService.getInstanceDetail(processInstanceId, userId, category);
        return AjaxResult.success(detail);
    }
    
    /**
     * 撤回流程（我发起的）
     */
    @PostMapping("/withdraw/{processInstanceId}")
    public AjaxResult withdrawProcess(@PathVariable String processInstanceId,
                                       @RequestParam String userId,
                                       @RequestParam(required = false) String comment)
    {
        try {
            // 1. 检查流程是否是当前用户发起的
            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            if (hpi == null) {
                return AjaxResult.error("流程实例不存在");
            }
            if (!userId.equals(hpi.getStartUserId())) {
                return AjaxResult.error("只能撤回自己发起的流程");
            }

            // 2. 检查流程是否还在运行中
            boolean isRunning = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult() != null;
            if (!isRunning) {
                return AjaxResult.error("流程已结束，无法撤回");
            }

            // 3. 终止流程实例
            String reason = (comment != null && !comment.isEmpty()) ? comment : "发起人撤回";
            runtimeService.deleteProcessInstance(processInstanceId, reason);

            // 4. 更新表单审批状态为 withdrawn
            try {
                formEngineFeignClient.updateApprovalStatus(processInstanceId, "withdrawn");
            } catch (Exception e) {
                log.warn("更新审批状态失败, processInstanceId={}", processInstanceId, e);
            }

            // 5. 保存表单数据为草稿
            try {
                formEngineFeignClient.copyToDraft(processInstanceId, userId);
            } catch (Exception e) {
                log.warn("保存草稿失败, processInstanceId={}", processInstanceId, e);
            }

            return AjaxResult.success("撤回成功");
        } catch (Exception e) {
            log.error("撤回流程失败, processInstanceId={}", processInstanceId, e);
            return AjaxResult.error("撤回失败: " + e.getMessage());
        }
    }

    /**
     * 驳回终止流程（审批人操作）
     * 终止流程 + 更新状态为 rejected + 保存草稿
     */
    @PostMapping("/reject-terminate/{processInstanceId}")
    public AjaxResult rejectTerminateProcess(@PathVariable String processInstanceId,
                                              @RequestParam String userId,
                                              @RequestParam(required = false) String comment)
    {
        try {
            // 1. 验证流程实例存在且运行中
            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            if (hpi == null) {
                return AjaxResult.error("流程实例不存在");
            }
            boolean isRunning = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult() != null;
            if (!isRunning) {
                return AjaxResult.error("流程已结束，无法驳回终止");
            }

            // 2. 终止流程实例
            String reason = (comment != null && !comment.isEmpty()) ? comment : "驳回终止";
            runtimeService.deleteProcessInstance(processInstanceId, reason);

            // 3. 更新审批状态为 rejected
            try {
                formEngineFeignClient.updateApprovalStatus(processInstanceId, "rejected");
            } catch (Exception e) {
                log.warn("更新审批状态失败, processInstanceId={}", processInstanceId, e);
            }

            // 4. 保存表单数据为草稿
            try {
                String startUserId = hpi.getStartUserId();
                AjaxResult draftResult = formEngineFeignClient.copyToDraft(processInstanceId, startUserId);
                if (draftResult == null || !draftResult.isSuccess()) {
                    log.error("草稿保存失败, processInstanceId={}", processInstanceId);
                    return AjaxResult.error("驳回终止成功，但草稿保存失败");
                }
            } catch (Exception e) {
                log.error("草稿保存异常, processInstanceId={}", processInstanceId, e);
                return AjaxResult.error("驳回终止成功，但草稿保存失败: " + e.getMessage());
            }

            // 5. 发送退回消息给流程发起人
            try {
                String startUserId = hpi.getStartUserId();
                if (startUserId != null) {
                    String processName = hpi.getProcessDefinitionName();
                    messageNotifyHelper.notifyRejected(startUserId, processInstanceId,
                            processName, comment);
                }
            } catch (Exception e) {
                log.warn("发送退回消息失败, processInstanceId={}", processInstanceId, e);
            }

            return AjaxResult.success("驳回终止成功");
        } catch (Exception e) {
            log.error("驳回终止流程失败, processInstanceId={}", processInstanceId, e);
            return AjaxResult.error("驳回终止失败: " + e.getMessage());
        }
    }

    /**
     * 审批人撤回已审批任务
     * 将流程回退到审批人的节点
     */
    @PostMapping("/approver-withdraw")
    public AjaxResult approverWithdraw(@RequestParam String processInstanceId,
                                        @RequestParam String userId,
                                        @RequestParam(required = false) String comment)
    {
        try {
            // 1. 检查流程运行中
            boolean isRunning = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult() != null;
            if (!isRunning) {
                return AjaxResult.error("流程已结束，无法撤回");
            }

            // 2. 查询用户最后完成的任务
            List<org.flowable.task.api.history.HistoricTaskInstance> finishedTasks = historyService
                    .createHistoricTaskInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .taskAssignee(userId)
                    .finished()
                    .orderByTaskCreateTime().desc()
                    .listPage(0, 1);
            if (finishedTasks.isEmpty()) {
                return AjaxResult.error("未找到已完成的审批任务");
            }

            org.flowable.task.api.history.HistoricTaskInstance lastTask = finishedTasks.get(0);
            String targetNodeKey = lastTask.getTaskDefinitionKey();

            // 3. 检查撤回条件
            if (!detailService.canApproverWithdraw(processInstanceId, userId, targetNodeKey)) {
                return AjaxResult.error("下一节点已审批，无法撤回");
            }

            // 4. 获取当前活动节点 key
            List<org.flowable.engine.runtime.Execution> executions = runtimeService.createExecutionQuery()
                    .processInstanceId(processInstanceId)
                    .onlyChildExecutions()
                    .list();
            
            if (executions.isEmpty()) {
                return AjaxResult.error("未找到当前活动节点");
            }

            // 使用 flowService 执行回退
            String currentNodeKey = executions.get(0).getActivityId();
            flowService.approverWithdraw(processInstanceId, currentNodeKey, targetNodeKey, comment);

            return AjaxResult.success("撤回成功");
        } catch (Exception e) {
            log.error("审批人撤回失败, processInstanceId={}", processInstanceId, e);
            return AjaxResult.error("撤回失败: " + e.getMessage());
        }
    }

    /**
     * 标记抄送已读
     */
    @PostMapping("/cc/read/{id}")
    public AjaxResult markCcRead(@PathVariable Long id,
                                  @RequestParam String userId)
    {
        ccService.markAsRead(id, userId);
        return AjaxResult.success();
    }

    /**
     * 按流程实例标记抄送已读
     */
    @PostMapping("/cc/read-by-instance/{processInstanceId}")
    public AjaxResult markCcReadByInstance(@PathVariable String processInstanceId,
                                            @RequestParam String userId)
    {
        ccService.markAsReadByProcessInstance(processInstanceId, userId);
        return AjaxResult.success();
    }

    /**
     * 获取流程节点预览（发起申请时展示审批流程和审批人）
     */
    @GetMapping("/process/preview/{processDefinitionKey}")
    public AjaxResult getProcessPreview(@PathVariable String processDefinitionKey)
    {
        try {
            ProcessDefinition procDef = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionKey(processDefinitionKey)
                    .latestVersion()
                    .singleResult();
            if (procDef == null) {
                return AjaxResult.error("流程定义不存在");
            }

            BpmnModel bpmnModel = repositoryService.getBpmnModel(procDef.getId());
            Process process = bpmnModel.getMainProcess();

            List<ProcessNodeVO> nodes = new ArrayList<>();
            List<String> assigneeIds = new ArrayList<>();

            for (FlowElement element : process.getFlowElements()) {
                String type = element.getClass().getSimpleName();
                if (!type.contains("StartEvent") && !type.contains("UserTask") && !type.contains("EndEvent")) {
                    continue;
                }

                ProcessNodeVO node = new ProcessNodeVO();
                node.setNodeId(element.getId());
                node.setNodeType(type);
                node.setStatus("pending");

                if (element.getName() != null && !element.getName().isEmpty()) {
                    node.setNodeName(element.getName());
                } else if (type.contains("StartEvent")) {
                    node.setNodeName("开始");
                } else if (type.contains("EndEvent")) {
                    node.setNodeName("结束");
                } else {
                    node.setNodeName(element.getId());
                }

                // 提取 UserTask 的审批人配置
                if (element instanceof UserTask) {
                    UserTask userTask = (UserTask) element;
                    String assignee = userTask.getAssignee();
                    if (assignee != null && !assignee.isEmpty() && !assignee.startsWith("${")) {
                        node.setAssignee(assignee);
                        assigneeIds.add(assignee);
                    }
                    List<String> candidates = userTask.getCandidateUsers();
                    if (candidates != null && !candidates.isEmpty()) {
                        // 取第一个候选人作为展示
                        String candidate = candidates.get(0);
                        if (!candidate.startsWith("${")) {
                            node.setAssignee(candidate);
                            assigneeIds.add(candidate);
                        }
                    }
                }

                nodes.add(node);
            }

            // 批量解析用户昵称
            if (!assigneeIds.isEmpty()) {
                Map<String, String> nameMap = userNameResolver.resolve(assigneeIds);
                for (ProcessNodeVO node : nodes) {
                    if (node.getAssignee() != null) {
                        String nickName = nameMap.get(node.getAssignee());
                        node.setAssigneeName(nickName != null ? nickName : node.getAssignee());
                    }
                }
            }

            return AjaxResult.success(nodes);
        } catch (Exception e) {
            log.error("获取流程预览失败, key={}", processDefinitionKey, e);
            return AjaxResult.error("获取流程预览失败");
        }
    }

    /**
     * 催办流程（发起人催促审批人尽快处理）
     */
    @PostMapping("/urge/{processInstanceId}")
    public AjaxResult urgeProcess(@PathVariable String processInstanceId,
                                   @RequestParam String userId)
    {
        try
        {
            // 1. 验证流程实例存在且运行中
            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();
            if (hpi == null)
            {
                return AjaxResult.error("流程不存在或已结束");
            }

            boolean isRunning = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult() != null;
            if (!isRunning)
            {
                return AjaxResult.error("流程不存在或已结束");
            }

            // 2. 验证当前用户是流程发起人
            if (!userId.equals(hpi.getStartUserId()))
            {
                return AjaxResult.error("只能催办自己发起的流程");
            }

            // 3. 查询当前活动任务的审批人
            List<org.flowable.task.api.Task> tasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .list();

            if (tasks.isEmpty())
            {
                return AjaxResult.error("当前没有活动任务");
            }

            // 4. 收集审批人用户名列表（去重）
            List<String> assigneeUserNames = new ArrayList<>();
            for (org.flowable.task.api.Task task : tasks)
            {
                String assignee = task.getAssignee();
                if (assignee != null && !assignee.isEmpty() && !assigneeUserNames.contains(assignee))
                {
                    assigneeUserNames.add(assignee);
                }
            }

            if (assigneeUserNames.isEmpty())
            {
                return AjaxResult.error("当前任务没有指定审批人");
            }

            // 5. 发送催办消息
            String processName = hpi.getProcessDefinitionName();
            messageNotifyHelper.notifyUrged(assigneeUserNames, userId, processInstanceId, processName);

            return AjaxResult.success("催办成功");
        }
        catch (Exception e)
        {
            log.error("催办失败, processInstanceId={}", processInstanceId, e);
            return AjaxResult.error("催办失败: " + e.getMessage());
        }
    }
}
