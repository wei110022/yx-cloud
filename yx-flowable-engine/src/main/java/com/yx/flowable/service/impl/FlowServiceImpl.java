package com.yx.flowable.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.EndEvent;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.FlowNode;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.SequenceFlow;
import org.flowable.bpmn.model.StartEvent;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.runtime.Execution;
import org.flowable.task.api.DelegationState;
import org.flowable.task.api.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.enums.JumpTypeEnum;
import com.yx.flowable.domain.flow.*;
import com.yx.flowable.domain.form.FormDataSaveReq;
import com.yx.flowable.exception.FlowException;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.service.FlowService;

/**
 * 流程操作服务实现（从流程接口迁移并优化）
 *
 * @author YX
 */
@Service
public class FlowServiceImpl implements FlowService {

    private static final Logger log = LoggerFactory.getLogger(FlowServiceImpl.class);

    @Autowired
    private TaskService taskService;

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private FormEngineFeignClient feignClient;

    @Value("${form.engine.enabled:false}")
    private boolean formEngineEnabled;

    // ========== 公共方法 ==========

    private Task getTaskOrThrow(String taskId) {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        if (task == null) {
            throw new FlowException("任务【" + taskId + "】不存在");
        }
        return task;
    }

    private void addCommentIfNeeded(AuthEntity entity, String processInstanceId) {
        if (entity.getAuthType() != null && !entity.getAuthType().isEmpty()) {
            try {
                taskService.addComment(entity.getTaskId(), processInstanceId,
                        entity.getAuthType(), entity.getAuthMassage());
            } catch (Exception e) {
                log.warn("添加审批意见失败, taskId={}", entity.getTaskId(), e);
            }
        }
    }

    private void saveFormDataIfNeeded(AuthEntity entity, String processInstanceId) {
        if (!formEngineEnabled) return;
        if (entity.getFormData() == null || entity.getFormData().isEmpty()) return;

        try {
            FormDataSaveReq req = new FormDataSaveReq();
            req.setProcessInstanceId(processInstanceId);
            req.setFormDefinitionId(entity.getFormDefinitionId());
            req.setFormData(entity.getFormData());
            req.setDetailData(entity.getDetailData());

            AjaxResult result = feignClient.saveFormData(req);
            if (result == null || !result.isSuccess()) {
                log.warn("表单数据保存失败（表单服务暂不可用），流程操作继续执行. processInstanceId={}, taskId={}",
                        processInstanceId, entity.getTaskId());
            }
        } catch (Exception e) {
            log.warn("表单数据保存异常（表单服务暂不可用），流程操作继续执行. processInstanceId={}, taskId={}",
                    processInstanceId, entity.getTaskId(), e);
        }
    }

    private List<TaskRespEntity> buildTaskRespList(String processInstanceId) {
        List<Task> tasks = taskService.createTaskQuery()
                .processInstanceId(processInstanceId).list();
        List<TaskRespEntity> result = new ArrayList<>();
        for (Task t : tasks) {
            TaskRespEntity resp = new TaskRespEntity();
            resp.setTaskId(t.getId());
            resp.setTaskName(t.getName());
            resp.setAssignee(t.getAssignee());
            resp.setProcessInstanceId(t.getProcessInstanceId());
            result.add(resp);
        }
        return result;
    }

    // ========== 核心业务方法 ==========

    @Override
    public List<TaskRespEntity> advanceTask(TaskEntity taskEntity) {
        Task task = getTaskOrThrow(taskEntity.getTaskId());
        String processInstanceId = task.getProcessInstanceId();
        log.info("流程推进: taskId={}, assignee={}", taskEntity.getTaskId(), taskEntity.getAssignee());

        // 先保存表单数据
        saveFormDataIfNeeded(taskEntity, processInstanceId);

        // 记录审批意见
        addCommentIfNeeded(taskEntity, processInstanceId);

        // 处理委派任务
        if (DelegationState.PENDING.equals(task.getDelegationState())) {
            taskService.resolveTask(taskEntity.getTaskId());
        }

        // 完成任务
        Map<String, Object> variables = taskEntity.getMap();
        if (variables != null && !variables.isEmpty()) {
            taskService.complete(taskEntity.getTaskId(), variables);
        } else {
            taskService.complete(taskEntity.getTaskId());
        }

        return buildTaskRespList(processInstanceId);
    }

    @Override
    public List<TaskRespEntity> flowFreeJump(FlowJumpEntity entity) {
        Task task = getTaskOrThrow(entity.getTaskId());
        String processInstanceId = task.getProcessInstanceId();
        String processDefinitionId = task.getProcessDefinitionId();
        log.info("流程跳转: taskId={}, jumpType={}, targetNode={}",
                entity.getTaskId(), entity.getJumpType(), entity.getTaskDefinitionKey());

        // 先保存表单数据
        saveFormDataIfNeeded(entity, processInstanceId);

        // 记录审批意见
        addCommentIfNeeded(entity, processInstanceId);

        String targetNodeKey = entity.getTaskDefinitionKey();

        // 根据 jumpType 确定目标节点
        if (JumpTypeEnum.REJECT_PREV.getCode().equals(entity.getJumpType())) {
            // 退回上一步：取 backNodes 列表第一个节点（最近的前序 UserTask）
            List<Map<String, Object>> backNodes = getBackNodesByTaskId(entity.getTaskId(), "back");
            if (backNodes.isEmpty()) {
                throw new FlowException("未找到可跳转的前序节点");
            }
            targetNodeKey = (String) backNodes.get(0).get("id");
        } else if (JumpTypeEnum.REJECT_START.getCode().equals(entity.getJumpType())) {
            // 退回发起人：取 backNodes 最后一个 UserTask（最靠近开始节点的 UserTask）
            List<Map<String, Object>> backNodes = getBackNodesByTaskId(entity.getTaskId(), "back");
            if (backNodes.isEmpty()) {
                throw new FlowException("未找到可跳转的前序节点");
            }
            targetNodeKey = (String) backNodes.get(backNodes.size() - 1).get("id");
        } else if (JumpTypeEnum.REJECT_TO.getCode().equals(entity.getJumpType())) {
            // 退回到指定节点
            if (targetNodeKey == null || targetNodeKey.isEmpty()) {
                throw new FlowException("退回目标节点不能为空");
            }
        }

        if (targetNodeKey == null || targetNodeKey.isEmpty()) {
            throw new FlowException("跳转流程异常，目标节点为空");
        }

        // 执行跳转
        runtimeService.createChangeActivityStateBuilder()
                .processInstanceId(processInstanceId)
                .moveActivityIdTo(task.getTaskDefinitionKey(), targetNodeKey)
                .changeState();

        return buildTaskRespList(processInstanceId);
    }

    @Override
    public List<TaskRespEntity> delegateTask(DelegateTaskEntity entity) {
        Task task = getTaskOrThrow(entity.getTaskId());
        log.info("任务委派: taskId={}, delegateTo={}", entity.getTaskId(), entity.getDelegateUserId());
        addCommentIfNeeded(entity, task.getProcessInstanceId());
        taskService.delegateTask(entity.getTaskId(), entity.getDelegateUserId());
        return buildTaskRespList(task.getProcessInstanceId());
    }

    @Override
    public List<TaskRespEntity> transfer(TransferEntity entity) {
        Task task = getTaskOrThrow(entity.getTaskId());
        log.info("任务转办: taskId={}, transferTo={}", entity.getTaskId(), entity.getTransferUserId());
        addCommentIfNeeded(entity, task.getProcessInstanceId());
        taskService.setAssignee(entity.getTaskId(), entity.getTransferUserId());
        return buildTaskRespList(task.getProcessInstanceId());
    }

    @Override
    public List<TaskRespEntity> addMultiInstance(AddMultiInstance entity) {
        Task task = getTaskOrThrow(entity.getTaskId());
        String processInstanceId = task.getProcessInstanceId();
        log.info("加签: taskId={}, users={}", entity.getTaskId(), entity.getAddMultiInstanceUsers());
        addCommentIfNeeded(entity, processInstanceId);

        if (entity.getAddMultiInstanceUsers() == null || entity.getAddMultiInstanceUsers().isEmpty()) {
            throw new FlowException("加签用户不能为空");
        }

        for (String userId : entity.getAddMultiInstanceUsers()) {
            Map<String, Object> vars = new HashMap<>();
            vars.put("assignee", userId);
            runtimeService.addMultiInstanceExecution(task.getTaskDefinitionKey(),
                    processInstanceId, vars);
        }
        return buildTaskRespList(processInstanceId);
    }

    @Override
    public List<TaskRespEntity> deleteMultiInstance(DeleteMultiInstance entity) {
        log.info("减签: taskId={}, executionId={}", entity.getTaskId(), entity.getExecutionId());
        Task task = getTaskOrThrow(entity.getTaskId());
        addCommentIfNeeded(entity, task.getProcessInstanceId());

        if (entity.getExecutionId() == null || entity.getExecutionId().isEmpty()) {
            throw new FlowException("减签执行ID不能为空");
        }
        runtimeService.deleteMultiInstanceExecution(entity.getExecutionId(), false);
        return buildTaskRespList(task.getProcessInstanceId());
    }

    @Override
    public void deleteFlow(String processInstId) {
        log.info("删除流程实例: processInstId={}", processInstId);
        try {
            runtimeService.deleteProcessInstance(processInstId, "管理员删除");
        } catch (Exception e) {
            // 运行时实例不存在，尝试删除历史实例
            try {
                HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(processInstId).singleResult();
                if (hpi != null) {
                    historyService.deleteHistoricProcessInstance(processInstId);
                } else {
                    throw new FlowException("流程实例不存在: " + processInstId);
                }
            } catch (FlowException fe) {
                throw fe;
            } catch (Exception ex) {
                throw new FlowException("删除流程实例失败: " + ex.getMessage(), ex);
            }
        }
    }

    @Override
    public List<TaskRespEntity> getDeleteTask(String taskId) {
        Task task = getTaskOrThrow(taskId);
        String processInstanceId = task.getProcessInstanceId();
        // 获取同一节点的所有执行实例（多实例场景）
        List<Execution> executions = runtimeService.createExecutionQuery()
                .processInstanceId(processInstanceId)
                .activityId(task.getTaskDefinitionKey())
                .list();

        List<TaskRespEntity> result = new ArrayList<>();
        for (Execution exec : executions) {
            List<Task> tasks = taskService.createTaskQuery()
                    .executionId(exec.getId()).list();
            for (Task t : tasks) {
                if (!t.getId().equals(taskId)) {
                    TaskRespEntity resp = new TaskRespEntity();
                    resp.setTaskId(t.getId());
                    resp.setTaskName(t.getName());
                    resp.setAssignee(t.getAssignee());
                    resp.setProcessInstanceId(processInstanceId);
                    result.add(resp);
                }
            }
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getBackNodesByTaskId(String taskId, String type) {
        Task task = getTaskOrThrow(taskId);
        String processDefinitionId = task.getProcessDefinitionId();
        BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
        Process process = bpmnModel.getMainProcess();

        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> visited = new HashSet<>();

        // 递归查找前序 UserTask 节点
        getBackUserTasks(process, task.getTaskDefinitionKey(), result, visited);
        return result;
    }

    /**
     * 递归查找前序 UserTask 节点（防死循环）
     * 遇到 StartEvent 停止继续向上递归，不收集 StartEvent
     */
    private void getBackUserTasks(Process process, String currentNodeKey,
                                   List<Map<String, Object>> result, Set<String> visited) {
        if (visited.contains(currentNodeKey)) return;
        visited.add(currentNodeKey);

        FlowElement currentElement = process.getFlowElement(currentNodeKey);
        if (!(currentElement instanceof FlowNode)) return;

        FlowNode currentNode = (FlowNode) currentElement;
        List<SequenceFlow> incomingFlows = currentNode.getIncomingFlows();

        for (SequenceFlow flow : incomingFlows) {
            FlowElement sourceElement = process.getFlowElement(flow.getSourceRef());
            if (sourceElement instanceof UserTask) {
                UserTask userTask = (UserTask) sourceElement;
                Map<String, Object> nodeInfo = new HashMap<>();
                nodeInfo.put("id", userTask.getId());
                nodeInfo.put("name", userTask.getName());
                nodeInfo.put("assignee", userTask.getAssignee());
                // 避免重复添加
                boolean exists = result.stream()
                        .anyMatch(m -> userTask.getId().equals(m.get("id")));
                if (!exists) {
                    result.add(nodeInfo);
                }
                // 继续向前递归，查找更早的 UserTask
                getBackUserTasks(process, sourceElement.getId(), result, visited);
            } else if (sourceElement instanceof StartEvent) {
                // 遇到 StartEvent 停止递归，不收集开始节点
            } else if (sourceElement instanceof FlowNode) {
                // 继续向前递归（网关等中间节点）
                getBackUserTasks(process, sourceElement.getId(), result, visited);
            }
        }
    }

    @Override
    public void copyTask(String taskId, List<String> userIds, String comment) {
        Task task = getTaskOrThrow(taskId);
        String processInstanceId = task.getProcessInstanceId();

        // 记录抄送意见
        if (comment != null && !comment.isEmpty()) {
            taskService.addComment(taskId, processInstanceId, "抄送", comment);
        }

        // 为每个抄送用户添加 IdentityLink（participant 类型）
        for (String userId : userIds) {
            runtimeService.addParticipantUser(processInstanceId, userId);
            log.info("抄送任务: taskId={}, 抄送用户={}", taskId, userId);
        }
    }

    @Override
    public void approverWithdraw(String processInstanceId, String currentNodeKey, String targetNodeKey, String comment)
    {
        log.info("审批人撤回: processInstanceId={}, currentNode={}, targetNode={}", processInstanceId, currentNodeKey, targetNodeKey);

        // 记录撤回意见
        if (comment != null && !comment.isEmpty()) {
            // 获取当前活动任务以记录 comment
            List<Task> tasks = taskService.createTaskQuery()
                .processInstanceId(processInstanceId)
                .taskDefinitionKey(currentNodeKey)
                .list();
            if (!tasks.isEmpty()) {
                taskService.addComment(tasks.get(0).getId(), processInstanceId, "withdraw", comment);
            }
        }

        // 执行流程回退
        runtimeService.createChangeActivityStateBuilder()
            .processInstanceId(processInstanceId)
            .moveActivityIdTo(currentNodeKey, targetNodeKey)
            .changeState();
    }
}
