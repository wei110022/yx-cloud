package com.yx.flowable.service.impl.approval;

import com.yx.flowable.domain.approval.*;
import com.yx.flowable.domain.nodeconfig.NodeConfigVO;
import com.yx.flowable.service.NodeConfigService;
import com.yx.flowable.service.approval.ApprovalDetailService;
import com.yx.flowable.service.approval.UserNameResolver;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.Process;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 审批详情 Service 实现
 * 
 * @author YX
 */
@Service
public class ApprovalDetailServiceImpl implements ApprovalDetailService
{
    private static final Logger log = LoggerFactory.getLogger(ApprovalDetailServiceImpl.class);
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private TaskService taskService;
    
    @Autowired
    private RuntimeService runtimeService;
    
    @Autowired
    private HistoryService historyService;
    
    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private UserNameResolver userNameResolver;

    @Autowired
    private NodeConfigService nodeConfigService;

    @Override
    public TaskDetailVO getTaskDetail(String taskId, String userId)
    {
        // 1. 获取任务信息
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null) {
            throw new RuntimeException("任务不存在: " + taskId);
        }
        
        // 2. 构建详情VO
        TaskDetailVO detail = new TaskDetailVO();
        detail.setTaskId(taskId);
        detail.setProcessInstanceId(task.getProcessInstanceId());
        detail.setProcessDefinitionId(task.getProcessDefinitionId());
        detail.setCurrentTaskName(task.getName());
        
        // 3. 获取流程实例信息
        HistoricProcessInstance processInstance = historyService.createHistoricProcessInstanceQuery()
            .processInstanceId(task.getProcessInstanceId())
            .singleResult();
        
        if (processInstance != null) {
            detail.setProcessName(processInstance.getProcessDefinitionName());
            detail.setInitiator(processInstance.getStartUserId());
            detail.setInitiatorName(userNameResolver.resolveOne(processInstance.getStartUserId()));
            detail.setStartTime(formatDate(processInstance.getStartTime()));
            detail.setStatus(processInstance.getEndTime() != null ? "completed" : "inProgress");
        }
        
        // 4. 获取流程节点
        detail.setProcessNodes(buildProcessNodes(task.getProcessDefinitionId(), task.getProcessInstanceId()));
        
        // 5. 获取审批记录
        detail.setComments(buildComments(task.getProcessInstanceId()));
        
        // 6. 获取按钮配置
        detail.setButtons(buildButtonConfigs(taskId));
        
        // 7. 获取表单数据（需要表单引擎支持，这里返回空）
        detail.setFormSchema(new HashMap<>());
        detail.setFormData(new HashMap<>());
        detail.setFieldPermissions(new HashMap<>());
        
        return detail;
    }

    @Override
    public TaskDetailVO getInstanceDetail(String processInstanceId, String userId, String category)
    {
        // 1. 获取流程实例信息
        HistoricProcessInstance processInstance = historyService.createHistoricProcessInstanceQuery()
            .processInstanceId(processInstanceId)
            .singleResult();
        
        if (processInstance == null) {
            throw new RuntimeException("流程实例不存在: " + processInstanceId);
        }
        
        // 2. 构建详情VO
        TaskDetailVO detail = new TaskDetailVO();
        detail.setProcessInstanceId(processInstanceId);
        detail.setProcessDefinitionId(processInstance.getProcessDefinitionId());
        detail.setProcessName(processInstance.getProcessDefinitionName());
        detail.setInitiator(processInstance.getStartUserId());
        detail.setInitiatorName(userNameResolver.resolveOne(processInstance.getStartUserId()));
        detail.setStartTime(formatDate(processInstance.getStartTime()));
        detail.setStatus(processInstance.getEndTime() != null ? "completed" : "inProgress");
        
        // 3. 获取流程节点
        detail.setProcessNodes(buildProcessNodes(processInstance.getProcessDefinitionId(), processInstanceId));
        
        // 4. 获取审批记录
        detail.setComments(buildComments(processInstanceId));
        
        // 5. 按钮配置为空（已办/我发起的无可操作按钮）
        detail.setButtons(new ArrayList<>());
        
        // 6. 撤回按钮逻辑（始终展示，不满足条件时禁用并提示原因）
        if ("myStarted".equals(category)) {
            List<ButtonConfigVO> withdrawButtons = new ArrayList<>();
            ButtonConfigVO withdrawBtn = new ButtonConfigVO();
            withdrawBtn.setButtonCode("withdraw");
            withdrawBtn.setButtonName("撤回");
            withdrawBtn.setButtonType("warning");
            withdrawBtn.setVisible(true);
            withdrawBtn.setOrder(1);
            try {
                // 检查流程是否已结束
                boolean isRunning = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId).singleResult() != null;
                if (!isRunning) {
                    withdrawBtn.setEnabled(false);
                    withdrawBtn.setDisableReason("流程已结束，无法撤回");
                } else if (canInitiatorWithdraw(processInstanceId, userId)) {
                    withdrawBtn.setEnabled(true);
                } else {
                    withdrawBtn.setEnabled(false);
                    withdrawBtn.setDisableReason("已有审批人完成审批，无法撤回");
                }
            } catch (Exception e) {
                log.warn("检查发起人撤回条件失败, processInstanceId={}", processInstanceId, e);
                withdrawBtn.setEnabled(false);
                withdrawBtn.setDisableReason("撤回条件检查失败");
            }
            withdrawButtons.add(withdrawBtn);
            detail.setButtons(withdrawButtons);
        } else if ("done".equals(category)) {
            List<ButtonConfigVO> withdrawButtons = new ArrayList<>();
            ButtonConfigVO withdrawBtn = new ButtonConfigVO();
            withdrawBtn.setButtonCode("withdraw");
            withdrawBtn.setButtonName("撤回");
            withdrawBtn.setButtonType("warning");
            withdrawBtn.setVisible(true);
            withdrawBtn.setOrder(1);
            try {
                boolean isRunning = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId).singleResult() != null;
                if (!isRunning) {
                    withdrawBtn.setEnabled(false);
                    withdrawBtn.setDisableReason("流程已结束，无法撤回");
                } else {
                    List<org.flowable.task.api.history.HistoricTaskInstance> finishedTasks = historyService
                        .createHistoricTaskInstanceQuery()
                        .processInstanceId(processInstanceId)
                        .taskAssignee(userId)
                        .finished()
                        .orderByTaskCreateTime().desc()
                        .listPage(0, 1);
                    
                    if (finishedTasks.isEmpty()) {
                        withdrawBtn.setEnabled(false);
                        withdrawBtn.setDisableReason("未找到已完成的审批任务");
                    } else {
                        String taskDefKey = finishedTasks.get(0).getTaskDefinitionKey();
                        if (canApproverWithdraw(processInstanceId, userId, taskDefKey)) {
                            withdrawBtn.setEnabled(true);
                        } else {
                            withdrawBtn.setEnabled(false);
                            withdrawBtn.setDisableReason("下一节点已有人审批，无法撤回");
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("查询撤回按钮配置失败, processInstanceId={}", processInstanceId, e);
                withdrawBtn.setEnabled(false);
                withdrawBtn.setDisableReason("撤回条件检查失败");
            }
            withdrawButtons.add(withdrawBtn);
            detail.setButtons(withdrawButtons);
        }
        
        // 7. 获取表单数据
        detail.setFormSchema(new HashMap<>());
        detail.setFormData(new HashMap<>());
        detail.setFieldPermissions(new HashMap<>());
        
        return detail;
    }

    /**
     * 判断流程实例是否因撤回/强制终止而结束（deleteReason 不为空且不是正常完成）
     */
    private boolean isProcessTerminated(String processInstanceId)
    {
        HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
            .processInstanceId(processInstanceId)
            .singleResult();
        if (hpi == null || hpi.getDeleteReason() == null || hpi.getDeleteReason().isEmpty())
        {
            return false;
        }
        // Flowable 正常结束时 deleteReason 为 null；deleteProcessInstance 调用后会有值
        return true;
    }

    /**
     * 构建流程节点列表
     */
    private List<ProcessNodeVO> buildProcessNodes(String processDefinitionId, String processInstanceId)
    {
        List<ProcessNodeVO> nodes = new ArrayList<>();
        
        try {
            // 1. 获取流程定义的所有节点
            BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
            Process process = bpmnModel.getMainProcess();

            // 1.1 判断流程是否被强制终止（撤回/驳回终止），用于后续节点状态修正
            boolean processTerminated = isProcessTerminated(processInstanceId);
            
            // 2. 获取历史活动实例
            List<HistoricActivityInstance> activities = historyService
                .createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricActivityInstanceStartTime()
                .asc()
                .list();
            
            // 3. 按 activityId 分组（修正：支持会签多条记录）
            Map<String, List<HistoricActivityInstance>> activitiesByNode = activities.stream()
                .collect(Collectors.groupingBy(HistoricActivityInstance::getActivityId));
            
            // 4. 收集所有 assignee 用户名，批量转换
            Set<String> allAssignees = new HashSet<>();
            for (List<HistoricActivityInstance> actList : activitiesByNode.values()) {
                for (HistoricActivityInstance act : actList) {
                    if (act.getAssignee() != null && !act.getAssignee().isEmpty()) {
                        allAssignees.add(act.getAssignee());
                    }
                }
            }
            Map<String, String> nameMap = userNameResolver.resolve(allAssignees);
            
            // 5. 预查询所有 comment，按 taskId 分组
            // 注意：getTaskComments(taskId) 只返回 type="comment" 的记录
            // 改用 getProcessInstanceComments 获取所有类型的 comment
            Map<String, List<org.flowable.engine.task.Comment>> commentsByTaskId = new HashMap<>();
            try {
                List<org.flowable.engine.task.Comment> allComments = taskService.getProcessInstanceComments(processInstanceId);
                for (org.flowable.engine.task.Comment c : allComments) {
                    if (c.getTaskId() != null) {
                        commentsByTaskId.computeIfAbsent(c.getTaskId(), k -> new ArrayList<>()).add(c);
                    }
                }
            } catch (Exception e) {
                log.warn("预查询流程 comment 失败, processInstanceId={}", processInstanceId, e);
            }
            
            // 5. 遍历流程定义的所有节点
            Collection<FlowElement> flowElements = process.getFlowElements();
            for (FlowElement element : flowElements) {
                String elementType = element.getClass().getSimpleName();
                if (!elementType.contains("StartEvent") && 
                    !elementType.contains("UserTask") && 
                    !elementType.contains("EndEvent")) {
                    continue;
                }
                
                ProcessNodeVO node = new ProcessNodeVO();
                node.setNodeId(element.getId());
                // 节点名称：优先用 BPMN 中配置的名称，没有则根据类型默认
                if (element.getName() != null && !element.getName().isEmpty()) {
                    node.setNodeName(element.getName());
                } else if (elementType.contains("StartEvent")) {
                    node.setNodeName("开始");
                } else if (elementType.contains("EndEvent")) {
                    node.setNodeName("结束");
                } else {
                    node.setNodeName(element.getId());
                }
                node.setNodeType(elementType);
                
                List<HistoricActivityInstance> nodeActivities = activitiesByNode.get(element.getId());
                
                if (nodeActivities != null && !nodeActivities.isEmpty()) {
                    // 判断是否为会签节点：同一 activityId 下有多个不同 assignee
                    boolean isCountersign = nodeActivities.size() > 1 && elementType.contains("UserTask")
                        && nodeActivities.stream().map(HistoricActivityInstance::getAssignee).distinct().count() > 1;

                    if (isCountersign) {
                        // 会签节点：多个处理人
                        // 区分正常完成和被强制终止
                        boolean allEnded = nodeActivities.stream().allMatch(a -> a.getEndTime() != null);
                        if (allEnded)
                        {
                            // 检查是否有任意一条有 Comment（有 Comment 说明是正常审批完成）
                            boolean anyHasComment = nodeActivities.stream()
                                .anyMatch(a -> a.getTaskId() != null
                                    && commentsByTaskId.containsKey(a.getTaskId())
                                    && !commentsByTaskId.get(a.getTaskId()).isEmpty());
                            node.setStatus((!anyHasComment && processTerminated) ? "withdrawn" : "completed");
                        }
                        else
                        {
                            node.setStatus("active");
                        }
                        
                        List<AssigneeInfo> assigneeList = new ArrayList<>();
                        for (HistoricActivityInstance act : nodeActivities) {
                            AssigneeInfo info = new AssigneeInfo();
                            info.setUserName(act.getAssignee());
                            info.setNickName(nameMap.getOrDefault(act.getAssignee(), act.getAssignee()));
                            info.setStatus(act.getEndTime() != null ? "completed" : "active");
                            info.setEndTime(formatDate(act.getEndTime()));
                            assigneeList.add(info);
                        }
                        node.setAssigneeList(assigneeList);
                        
                        HistoricActivityInstance firstAct = nodeActivities.get(0);
                        node.setStartTime(formatDate(firstAct.getStartTime()));
                        
                        if (nodeActivities.stream().allMatch(a -> a.getEndTime() != null)) {
                            HistoricActivityInstance lastAct = nodeActivities.stream()
                                .max((a, b) -> a.getEndTime().compareTo(b.getEndTime()))
                                .orElse(firstAct);
                            node.setEndTime(formatDate(lastAct.getEndTime()));
                        }
                    } else {
                        // 非会签节点（可能有多条记录：驳回后重审）
                        // 按 startTime 倒序排列，最新的在前
                        nodeActivities.sort((a, b) -> {
                            if (a.getStartTime() == null) return 1;
                            if (b.getStartTime() == null) return -1;
                            return b.getStartTime().compareTo(a.getStartTime());
                        });
                        
                        HistoricActivityInstance latestActivity = nodeActivities.get(0);
                        
                        if (latestActivity.getEndTime() != null) {
                            // 区分正常完成和被强制终止（撤回/驳回终止）
                            // 判断依据：该任务是否有 Comment 记录（正常审批会写 Comment）
                            boolean hasComment = commentsByTaskId.containsKey(latestActivity.getTaskId())
                                && !commentsByTaskId.get(latestActivity.getTaskId()).isEmpty();
                            if (!hasComment && processTerminated)
                            {
                                // 有 endTime 但无 Comment，且流程被强制终止 → 该节点是被撤回/终止时强制结束的
                                node.setStatus("withdrawn");
                            }
                            else
                            {
                                node.setStatus("completed");
                            }
                        } else {
                            node.setStatus("active");
                        }
                        
                        node.setAssignee(latestActivity.getAssignee());
                        node.setAssigneeName(nameMap.getOrDefault(latestActivity.getAssignee(), latestActivity.getAssignee()));
                        node.setStartTime(formatDate(latestActivity.getStartTime()));
                        node.setEndTime(formatDate(latestActivity.getEndTime()));
                        
                        // 计算耗时（最新一条）
                        if (latestActivity.getStartTime() != null && latestActivity.getEndTime() != null) {
                            long duration = latestActivity.getEndTime().getTime() - latestActivity.getStartTime().getTime();
                            node.setDuration(formatDuration(duration));
                        }
                    }
                    
                    // 构建 approvalRecords 列表（所有已完成的 UserTask 记录）
                    if (elementType.contains("UserTask")) {
                        List<ApprovalRecordVO> approvalRecords = new ArrayList<>();
                        // 按 startTime 倒序排列
                        List<HistoricActivityInstance> sortedActivities = new ArrayList<>(nodeActivities);
                        sortedActivities.sort((a, b) -> {
                            if (a.getStartTime() == null) return 1;
                            if (b.getStartTime() == null) return -1;
                            return b.getStartTime().compareTo(a.getStartTime());
                        });
                        
                        for (HistoricActivityInstance act : sortedActivities) {
                            if (act.getTaskId() == null) continue;
                            
                            ApprovalRecordVO record = new ApprovalRecordVO();
                            record.setTaskId(act.getTaskId());
                            record.setAssignee(act.getAssignee());
                            record.setAssigneeName(nameMap.getOrDefault(act.getAssignee(), act.getAssignee()));
                            record.setStartTime(formatDate(act.getStartTime()));
                            record.setEndTime(formatDate(act.getEndTime()));
                            
                            // 计算每条记录的耗时
                            if (act.getStartTime() != null && act.getEndTime() != null) {
                                long dur = act.getEndTime().getTime() - act.getStartTime().getTime();
                                record.setDuration(formatDuration(dur));
                            }
                            
                            // 查询 Comment 获取 action 和 comment（从预查询 map 中取）
                            if (act.getEndTime() != null) {
                                List<org.flowable.engine.task.Comment> taskComments = commentsByTaskId.get(act.getTaskId());
                                if (taskComments != null && !taskComments.isEmpty()) {
                                    org.flowable.engine.task.Comment lastComment = taskComments.get(taskComments.size() - 1);
                                    record.setComment(lastComment.getFullMessage());
                                    if (lastComment.getType() != null) {
                                        record.setAction(lastComment.getType());
                                    }
                                } else if (processTerminated) {
                                    // 无 Comment 且流程被强制终止 → 该任务是被撤回/终止时强制结束的，不是正常审批
                                    record.setAction("withdrawn");
                                }
                            }
                            
                            approvalRecords.add(record);
                        }
                        node.setApprovalRecords(approvalRecords);
                        
                        // 向后兼容：completed 和 withdrawn 节点都设置 comment 和 action
                        if ("completed".equals(node.getStatus()) || "withdrawn".equals(node.getStatus())) {
                            for (ApprovalRecordVO record : approvalRecords) {
                                if (record.getAction() != null || record.getComment() != null) {
                                    if (record.getComment() != null) {
                                        node.setComment(record.getComment());
                                    }
                                    if (record.getAction() != null) {
                                        node.setAction(record.getAction());
                                    }
                                    break;
                                }
                            }
                        }
                        
                        // 查询附件（取最新一条已完成任务的附件）
                        try {
                            for (HistoricActivityInstance act : sortedActivities) {
                                if (act.getTaskId() != null && act.getEndTime() != null) {
                                    List<org.flowable.engine.task.Attachment> attachments = taskService.getTaskAttachments(act.getTaskId());
                                    if (attachments != null && !attachments.isEmpty()) {
                                        List<AttachmentVO> attachmentVOs = new ArrayList<>();
                                        for (org.flowable.engine.task.Attachment att : attachments) {
                                            AttachmentVO vo = new AttachmentVO();
                                            vo.setFileName(att.getName());
                                            vo.setFileUrl(att.getUrl());
                                            attachmentVOs.add(vo);
                                        }
                                        node.setAttachments(attachmentVOs);
                                    }
                                    break;
                                }
                            }
                        } catch (Exception e) {
                            log.error("查询审批附件失败, nodeId={}", element.getId(), e);
                        }
                    }
                } else if (elementType.contains("UserTask")) {
                    // 检查是否是当前活动节点
                    long activeCount = historyService.createHistoricActivityInstanceQuery()
                        .processInstanceId(processInstanceId)
                        .activityId(element.getId())
                        .unfinished()
                        .count();
                    
                    if (activeCount > 0) {
                        node.setStatus("active");
                        // 从运行中的任务获取 assignee
                        try {
                            List<Task> activeTasks = taskService.createTaskQuery()
                                .processInstanceId(processInstanceId)
                                .taskDefinitionKey(element.getId())
                                .list();
                            if (!activeTasks.isEmpty()) {
                                String assignee = activeTasks.get(0).getAssignee();
                                if (assignee != null && !assignee.isEmpty()) {
                                    node.setAssignee(assignee);
                                    // 收集到 allAssignees 中可能已经不在了，单独解析
                                    node.setAssigneeName(userNameResolver.resolveOne(assignee));
                                }
                            }
                        } catch (Exception e) {
                            log.warn("获取活动节点 assignee 失败, nodeId={}", element.getId(), e);
                        }
                    } else {
                        node.setStatus("pending");
                        // 从 BPMN 模型中获取配置的 assignee
                        try {
                            if (element instanceof org.flowable.bpmn.model.UserTask) {
                                org.flowable.bpmn.model.UserTask userTask = (org.flowable.bpmn.model.UserTask) element;
                                String assignee = userTask.getAssignee();
                                if (assignee != null && !assignee.isEmpty() && !assignee.startsWith("${")) {
                                    node.setAssignee(assignee);
                                    node.setAssigneeName(userNameResolver.resolveOne(assignee));
                                }
                                // 候选人
                                List<String> candidateUsers = userTask.getCandidateUsers();
                                if (candidateUsers != null && !candidateUsers.isEmpty()) {
                                    String firstCandidate = candidateUsers.get(0);
                                    if (!firstCandidate.startsWith("${")) {
                                        node.setAssignee(firstCandidate);
                                        node.setAssigneeName(userNameResolver.resolveOne(firstCandidate));
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("获取 pending 节点配置 assignee 失败, nodeId={}", element.getId(), e);
                        }
                    }
                } else {
                    node.setStatus("pending");
                }
                
                nodes.add(node);
            }
        } catch (Exception e) {
            log.error("构建流程节点失败", e);
        }
        
        return nodes;
    }

    /**
     * 构建审批记录列表
     */
    private List<CommentVO> buildComments(String processInstanceId)
    {
        List<CommentVO> comments = new ArrayList<>();
        
        try {
            // 获取流程实例的所有评论
            List<org.flowable.task.api.history.HistoricTaskInstance> tasks = historyService
                .createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .finished()
                .list();
            
            // 先收集所有 userId，批量解析昵称
            // 使用 getProcessInstanceComments 获取所有类型的 comment（包括 approve/reject 等自定义 type）
            Set<String> allUserIds = new HashSet<>();
            Map<String, List<org.flowable.engine.task.Comment>> taskCommentsMap = new LinkedHashMap<>();
            List<org.flowable.engine.task.Comment> allProcessComments = taskService.getProcessInstanceComments(processInstanceId);
            for (org.flowable.engine.task.Comment c : allProcessComments) {
                if (c.getTaskId() != null) {
                    taskCommentsMap.computeIfAbsent(c.getTaskId(), k -> new ArrayList<>()).add(c);
                }
                if (c.getUserId() != null && !c.getUserId().isEmpty()) {
                    allUserIds.add(c.getUserId());
                }
            }
            Map<String, String> commentNameMap = userNameResolver.resolve(allUserIds);
            
            for (org.flowable.task.api.history.HistoricTaskInstance task : tasks) {
                List<org.flowable.engine.task.Comment> taskComments = taskCommentsMap.get(task.getId());
                if (taskComments == null) continue;
                
                for (org.flowable.engine.task.Comment comment : taskComments) {
                    CommentVO commentVO = new CommentVO();
                    commentVO.setId(comment.getId());
                    commentVO.setTaskId(task.getId());
                    commentVO.setProcessInstanceId(processInstanceId);
                    commentVO.setUserId(comment.getUserId());
                    commentVO.setUserName(commentNameMap.getOrDefault(comment.getUserId(), comment.getUserId()));
                    // 从评论类型获取操作名称
                    String commentType = comment.getType();
                    if ("approve".equals(commentType)) {
                        commentVO.setAction("通过");
                    } else if ("reject".equals(commentType)) {
                        commentVO.setAction("退回");
                    } else if ("transfer".equals(commentType)) {
                        commentVO.setAction("转办");
                    } else if ("delegate".equals(commentType)) {
                        commentVO.setAction("委托");
                    } else if ("addSign".equals(commentType)) {
                        commentVO.setAction("加签");
                    } else if ("withdraw".equals(commentType)) {
                        commentVO.setAction("撤回");
                    } else {
                        commentVO.setAction("审批");
                    }
                    commentVO.setComment(comment.getFullMessage());
                    commentVO.setCreateTime(comment.getTime() != null ? comment.getTime().toString() : null);
                    
                    comments.add(commentVO);
                }
            }
            
            // 按创建时间倒序排列
            comments.sort((a, b) -> {
                if (a.getCreateTime() == null) return 1;
                if (b.getCreateTime() == null) return -1;
                return b.getCreateTime().compareTo(a.getCreateTime());
            });
        } catch (Exception e) {
            log.error("构建审批记录失败", e);
        }
        
        return comments;
    }

    /**
     * 构建按钮配置（从 NodeConfig 读取）
     */
    private List<ButtonConfigVO> buildButtonConfigs(String taskId)
    {
        List<ButtonConfigVO> buttons = new ArrayList<>();
        
        try {
            Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
            if (task == null) {
                return buttons; // 任务不存在，返回空列表
            }
            
            // 从 processDefinitionId 解析 processDefinitionKey
            String processDefinitionId = task.getProcessDefinitionId();
            String processDefinitionKey = processDefinitionId.split(":")[0];
            String taskDefinitionKey = task.getTaskDefinitionKey();
            
            // 查询节点配置
            NodeConfigVO nodeConfig = nodeConfigService.getByProcessAndNode(processDefinitionKey, taskDefinitionKey);
            
            if (nodeConfig != null && nodeConfig.getButtonConfig() != null && !nodeConfig.getButtonConfig().isEmpty()) {
                // 解析 buttonConfig JSON
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                List<Map<String, Object>> configList = mapper.readValue(nodeConfig.getButtonConfig(), 
                    mapper.getTypeFactory().constructCollectionType(List.class, Map.class));
                
                for (Map<String, Object> config : configList) {
                    // 只返回 enabled=true 的按钮，未配置 enabled 默认为 true
                    boolean enabled = config.containsKey("enabled") ? Boolean.TRUE.equals(config.get("enabled")) : true;
                    if (!enabled) {
                        continue;
                    }
                    ButtonConfigVO btn = new ButtonConfigVO();
                    // 按钮配置面板存储的字段是 buttonType，优先读取
                    String code = config.containsKey("buttonType") ? (String) config.get("buttonType") : (String) config.get("buttonCode");
                    btn.setButtonCode(code);
                    btn.setButtonName(config.containsKey("label") ? (String) config.get("label") : (String) config.get("buttonName"));
                    // variant 是显式配置的样式；没有则根据按钮类型推断
                    if (config.containsKey("variant")) {
                        btn.setButtonType((String) config.get("variant"));
                    } else {
                        btn.setButtonType(inferButtonStyle(code));
                    }
                    btn.setVisible(config.containsKey("visible") ? (Boolean) config.get("visible") : true);
                    btn.setEnabled(true);
                    btn.setOrder(config.containsKey("order") ? ((Number) config.get("order")).intValue() : 0);
                    buttons.add(btn);
                }
                
                // 按 order 排序
                buttons.sort((a, b) -> Integer.compare(a.getOrder(), b.getOrder()));
            }
            // 没有配置按钮时返回空列表，不再返回默认按钮
        } catch (Exception e) {
            log.warn("解析按钮配置失败, taskId={}", taskId, e);
            // 解析失败返回空列表
        }
        
        return buttons;
    }

    /**
     * 获取默认按钮配置（通过 + 退回）
     */
    private List<ButtonConfigVO> getDefaultButtons()
    {
        List<ButtonConfigVO> buttons = new ArrayList<>();
        
        ButtonConfigVO approve = new ButtonConfigVO();
        approve.setButtonCode("approve");
        approve.setButtonName("通过");
        approve.setButtonType("primary");
        approve.setVisible(true);
        approve.setEnabled(true);
        approve.setOrder(1);
        buttons.add(approve);
        
        ButtonConfigVO reject = new ButtonConfigVO();
        reject.setButtonCode("reject");
        reject.setButtonName("退回");
        reject.setButtonType("danger");
        reject.setVisible(true);
        reject.setEnabled(true);
        reject.setOrder(2);
        buttons.add(reject);
        
        return buttons;
    }

    /**
     * 根据按钮类型推断样式
     */
    private String inferButtonStyle(String buttonCode)
    {
        if (buttonCode == null)
        {
            return "default";
        }
        switch (buttonCode) {
            case "approve":
            case "submit":
                return "primary";
            case "rejectPrev":
            case "rejectStart":
            case "rejectTo":
            case "withdraw":
                return "warning";
            case "terminate":
            case "rejectTerminate":
                return "danger";
            default:
                return "default";
        }
    }

    /**
     * 格式化耗时
     */
    private String formatDuration(long milliseconds)
    {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return days + "天" + (hours % 24) + "小时";
        } else if (hours > 0) {
            return hours + "小时" + (minutes % 60) + "分钟";
        } else if (minutes > 0) {
            return minutes + "分钟";
        } else {
            return seconds + "秒";
        }
    }

    /**
     * 格式化 Date 为 yyyy-MM-dd HH:mm:ss 字符串（线程安全）
     */
    private String formatDate(Date date)
    {
        if (date == null)
        {
            return null;
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime().format(DATETIME_FORMATTER);
    }

    /**
     * 检查发起人是否可以撤回流程
     * 条件：userId 等于流程发起人 + 流程运行中 + 流程走过的第一个审批节点无已完成审批
     */
    @Override
    public boolean canInitiatorWithdraw(String processInstanceId, String userId)
    {
        try {
            // 检查流程发起人
            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
            if (hpi == null || !userId.equals(hpi.getStartUserId())) {
                return false;
            }
            // 检查流程是否运行中
            boolean isRunning = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult() != null;
            if (!isRunning) {
                return false;
            }
            // 检查是否有已完成的 UserTask（排除开始节点）
            long completedUserTasks = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .activityType("userTask")
                .finished()
                .count();
            return completedUserTasks == 0;
        } catch (Exception e) {
            log.warn("检查发起人撤回条件失败, processInstanceId={}", processInstanceId, e);
            return false;
        }
    }

    /**
     * 检查审批人是否可以撤回已审批任务
     * 条件：流程运行中 + 节点配置含 withdraw + 下一节点无已完成审批
     */
    @Override
    public boolean canApproverWithdraw(String processInstanceId, String userId, String taskDefinitionKey)
    {
        try {
            // 检查流程是否运行中
            boolean isRunning = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult() != null;
            if (!isRunning) {
                return false;
            }
            
            // 获取流程定义 key
            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
            if (hpi == null) {
                return false;
            }
            
            // 获取 BpmnModel，找到下一个 UserTask 节点
            BpmnModel bpmnModel = repositoryService.getBpmnModel(hpi.getProcessDefinitionId());
            Process process = bpmnModel.getMainProcess();
            FlowElement currentElement = process.getFlowElement(taskDefinitionKey);
            if (currentElement == null) {
                return false;
            }
            
            // 查找当前活动节点（即下一个节点）
            List<Task> activeTasks = taskService.createTaskQuery()
                .processInstanceId(processInstanceId)
                .list();
            if (activeTasks.isEmpty()) {
                return false;
            }
            
            // 查询审批人最后完成任务的结束时间，作为时间基准
            List<org.flowable.task.api.history.HistoricTaskInstance> myFinishedTasks = historyService
                .createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .taskDefinitionKey(taskDefinitionKey)
                .taskAssignee(userId)
                .finished()
                .orderByTaskCreateTime().desc()
                .listPage(0, 1);
            if (myFinishedTasks.isEmpty()) {
                return false;
            }
            java.util.Date myTaskEndTime = myFinishedTasks.get(0).getEndTime();
            
            // 检查当前活动节点是否有在审批人完成之后已完成的审批任务
            for (Task activeTask : activeTasks) {
                String activeNodeKey = activeTask.getTaskDefinitionKey();
                if (activeNodeKey.equals(taskDefinitionKey)) {
                    continue; // 跳过审批人自己的节点
                }
                // 查询该节点在审批人完成之后是否有已完成的记录
                long completedAfterCount = historyService.createHistoricActivityInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .activityId(activeNodeKey)
                    .finished()
                    .finishedAfter(myTaskEndTime)
                    .count();
                if (completedAfterCount > 0) {
                    return false;
                }
            }
            
            return true;
        } catch (Exception e) {
            log.warn("检查审批人撤回条件失败, processInstanceId={}", processInstanceId, e);
            return false;
        }
    }
}
