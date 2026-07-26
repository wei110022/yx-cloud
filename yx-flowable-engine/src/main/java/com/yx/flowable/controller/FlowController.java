package com.yx.flowable.controller;

import java.util.List;
import java.util.Map;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.SequenceFlow;
import org.flowable.bpmn.model.StartEvent;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.history.HistoricProcessInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import com.yx.flowable.common.web.controller.BaseController;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.flow.*;
import com.yx.flowable.service.FlowService;
import com.yx.flowable.service.approval.MessageNotifyHelper;

/**
 * 流程操作接口（迁移自流程接口模块）
 *
 * @author YX
 */
@RestController
@RequestMapping("/flow")
public class FlowController extends BaseController {

    @Autowired
    private FlowService flowService;

    @Autowired
    private org.flowable.engine.TaskService taskService;

    @Autowired
    private org.flowable.engine.RepositoryService repositoryService;

    @Autowired
    private com.yx.flowable.listener.ApprovalStatusHelper approvalStatusHelper;

    @Autowired
    private org.flowable.engine.HistoryService historyService;

    @Autowired
    private MessageNotifyHelper messageNotifyHelper;

    @PostMapping("/advanceTask")
    public AjaxResult advanceTask(@Validated @RequestBody TaskEntity taskEntity) {
        List<TaskRespEntity> result = flowService.advanceTask(taskEntity);

        // 发送待办到达消息给新任务的审批人
        notifyNewTaskAssignees(result, taskEntity.getTaskId());

        return success(result);
    }

    @PostMapping("/flowFreeJump")
    public AjaxResult flowFreeJump(@Validated @RequestBody FlowJumpEntity entity) {
        // 驳回操作前获取 processInstanceId 和流程定义信息
        org.flowable.task.api.Task task = taskService.createTaskQuery()
                .taskId(entity.getTaskId()).singleResult();
        String processInstanceId = task != null ? task.getProcessInstanceId() : null;

        List<TaskRespEntity> result = flowService.flowFreeJump(entity);

        // 根据退回目标节点判断审批状态：
        // 退回到第一个用户任务（发起人节点）→ rejected
        // 退回到中间审批节点 → 保持 processing（流程仍在审批中）
        if (processInstanceId != null && task != null) {
            String targetNodeKey = entity.getTaskDefinitionKey();
            String approvalStatus = isFirstUserTask(task.getProcessDefinitionId(), targetNodeKey)
                    ? "rejected" : "processing";
            approvalStatusHelper.asyncUpdateApprovalStatus(processInstanceId, approvalStatus);

            // 发送退回消息给流程发起人
            try
            {
                HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(processInstanceId).singleResult();
                if (hpi != null && hpi.getStartUserId() != null)
                {
                    String processName = hpi.getProcessDefinitionName();
                    String comment = entity.getAuthMassage();
                    messageNotifyHelper.notifyRejected(hpi.getStartUserId(), processInstanceId,
                            processName, comment);
                }
            }
            catch (Exception e)
            {
                logger.warn("发送退回消息失败, processInstanceId={}", processInstanceId, e);
            }
        }

        // 发送待办到达消息给新任务的审批人（退回后产生的新任务）
        notifyNewTaskAssignees(result, entity.getTaskId());

        return success(result);
    }

    /**
     * 判断目标节点是否是流程的第一个用户任务（从 StartEvent 出发的第一个 UserTask）
     */
    private boolean isFirstUserTask(String processDefinitionId, String targetNodeKey) {
        if (targetNodeKey == null || targetNodeKey.isEmpty()) {
            return false;
        }
        try {
            BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
            Process process = bpmnModel.getMainProcess();
            // 找到 StartEvent
            for (FlowElement element : process.getFlowElements()) {
                if (element instanceof StartEvent) {
                    // 从 StartEvent 的出线找第一个 UserTask
                    for (SequenceFlow flow : ((StartEvent) element).getOutgoingFlows()) {
                        FlowElement target = process.getFlowElement(flow.getTargetRef());
                        if (target instanceof UserTask) {
                            return target.getId().equals(targetNodeKey);
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("判断第一个用户任务失败, processDefinitionId={}: {}", processDefinitionId, e.getMessage());
        }
        // 无法判断时默认标记为 rejected（保守策略）
        return true;
    }

    @PostMapping("/delegateTask")
    public AjaxResult delegateTask(@Validated @RequestBody DelegateTaskEntity entity) {
        List<TaskRespEntity> result = flowService.delegateTask(entity);
        return success(result);
    }

    @PostMapping("/transfer")
    public AjaxResult transfer(@Validated @RequestBody TransferEntity entity) {
        List<TaskRespEntity> result = flowService.transfer(entity);
        return success(result);
    }

    @PostMapping("/addMultiInstance")
    public AjaxResult addMultiInstance(@Validated @RequestBody AddMultiInstance entity) {
        List<TaskRespEntity> result = flowService.addMultiInstance(entity);
        return success(result);
    }

    @PostMapping("/deleteMultiInstance")
    public AjaxResult deleteMultiInstance(@Validated @RequestBody DeleteMultiInstance entity) {
        List<TaskRespEntity> result = flowService.deleteMultiInstance(entity);
        return success(result);
    }

    @PostMapping("/getBackNodesByTaskId")
    public AjaxResult getBackNodesByTaskId(@RequestParam String taskId,
                                           @RequestParam(required = false) String type) {
        List<Map<String, Object>> result = flowService.getBackNodesByTaskId(taskId, type);
        return success(result);
    }

    @PostMapping("/getDeleteTask")
    public AjaxResult getDeleteTask(@RequestParam String taskId) {
        List<TaskRespEntity> result = flowService.getDeleteTask(taskId);
        return success(result);
    }

    @PostMapping("/deleteFlow")
    public AjaxResult deleteFlow(@RequestParam String processInstId) {
        flowService.deleteFlow(processInstId);
        return success("删除成功");
    }

    @PostMapping("/copyTask")
    public AjaxResult copyTask(@RequestBody Map<String, Object> params) {
        String taskId = (String) params.get("taskId");
        @SuppressWarnings("unchecked")
        List<String> userIds = (List<String>) params.get("userIds");
        String comment = (String) params.get("comment");
        if (taskId == null || userIds == null || userIds.isEmpty()) {
            return error("taskId 和 userIds 不能为空");
        }
        flowService.copyTask(taskId, userIds, comment);

        // 发送抄送消息给被抄送人
        try
        {
            org.flowable.task.api.Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
            if (task != null)
            {
                String processInstanceId = task.getProcessInstanceId();
                HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(processInstanceId).singleResult();
                String processName = hpi != null ? hpi.getProcessDefinitionName() : "";
                String senderUserName = task.getAssignee();

                for (String receiverUserName : userIds)
                {
                    messageNotifyHelper.notifyCcReceived(receiverUserName, senderUserName,
                            processInstanceId, processName);
                }
            }
        }
        catch (Exception e)
        {
            logger.warn("发送抄送消息失败, taskId={}", taskId, e);
        }

        return success("抄送成功");
    }

    // ========== 私有辅助方法 ==========

    /**
     * 通知新任务的审批人（待办到达消息）
     *
     * @param newTasks 新创建的任务列表
     * @param sourceTaskId 触发操作的原始任务ID（用于获取流程信息）
     */
    private void notifyNewTaskAssignees(List<TaskRespEntity> newTasks, String sourceTaskId)
    {
        if (newTasks == null || newTasks.isEmpty())
        {
            return;
        }

        try
        {
            String processInstanceId = newTasks.get(0).getProcessInstanceId();
            if (processInstanceId == null)
            {
                return;
            }

            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId).singleResult();
            String processName = hpi != null ? hpi.getProcessDefinitionName() : "";

            for (TaskRespEntity newTask : newTasks)
            {
                String assignee = newTask.getAssignee();
                if (assignee != null && !assignee.isEmpty())
                {
                    messageNotifyHelper.notifyTodoArrived(assignee, processInstanceId,
                            processName, newTask.getTaskId());
                }
            }
        }
        catch (Exception e)
        {
            logger.warn("发送待办到达消息失败, sourceTaskId={}", sourceTaskId, e);
        }
    }
}
