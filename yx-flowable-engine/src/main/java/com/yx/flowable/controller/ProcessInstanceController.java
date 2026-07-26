package com.yx.flowable.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.FlowNode;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.SequenceFlow;
import org.flowable.bpmn.model.StartEvent;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.yx.flowable.common.web.controller.BaseController;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.common.web.page.TableDataInfo;
import com.yx.flowable.constants.FlowableConstants;
import com.yx.flowable.domain.form.FormDataSaveReq;
import com.yx.flowable.domain.form.ProcessStartReq;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.service.ProcessDefinitionService;
import com.yx.flowable.service.ProcessInstanceService;

/**
 * 流程实例管理
 *
 * @author Yx
 */
@RestController
@RequestMapping("/process/instance")
public class ProcessInstanceController extends BaseController
{
    @Autowired
    private ProcessInstanceService processInstanceService;

    @Autowired
    private ProcessDefinitionService processDefinitionService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private FormEngineFeignClient feignClient;

    @Autowired
    private TaskService taskService;

    @Autowired
    private com.yx.flowable.listener.ApprovalStatusHelper approvalStatusHelper;

    @Autowired
    private com.yx.flowable.service.approval.MessageNotifyHelper messageNotifyHelper;

    /**
     * 启动流程实例（支持表单数据保存和分布式事务补偿）
     */
    @PostMapping("/start")
    public AjaxResult start(@RequestBody ProcessStartReq req)
    {
        try
        {
            String processDefinitionKey = req.getProcessDefinitionKey();
            String businessKey = req.getBusinessKey();
            Map<String, Object> variables = req.getVariables();
            if (variables == null) { variables = new HashMap<>(); }

            // 将提交人放入流程变量，供 startProcess 设置发起人（从 header 获取，不依赖前端传参）
            String submitUserFromHeader = getCurrentUsername();
            if (submitUserFromHeader != null && !submitUserFromHeader.isEmpty())
            {
                variables.put(FlowableConstants.VAR_SUBMIT_USER, submitUserFromHeader);
            }
            else if (req.getSubmitUser() != null && !req.getSubmitUser().isEmpty())
            {
                variables.put(FlowableConstants.VAR_SUBMIT_USER, req.getSubmitUser());
            }

            boolean hasFormData = feignClient != null && req.getFormDefinitionId() != null;

            // 获取 formKey 用于版本变量名
            String formKey = null;
            if (hasFormData)
            {
                ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                        .processDefinitionKey(processDefinitionKey).latestVersion().singleResult();
                if (definition != null)
                {
                    BpmnModel bpmnModel = repositoryService.getBpmnModel(definition.getId());
                    Process process = bpmnModel.getMainProcess();
                    for (FlowElement element : process.getFlowElements())
                    {
                        if (element instanceof StartEvent)
                        {
                            formKey = ((StartEvent) element).getFormKey();
                            break;
                        }
                    }
                }
            }

            // 先启动流程获取 processInstanceId
            Map<String, Object> startResult;
            String processInstanceId = null;

            if (hasFormData)
            {
                // 将主表数据加入流程变量
                if (req.getFormData() != null)
                {
                    variables.putAll(req.getFormData());
                }

                // 先启动流程获取 processInstanceId
                startResult = processInstanceService.startProcess(processDefinitionKey, businessKey, variables);
                processInstanceId = (String) startResult.get("processInstanceId");

                // 流程启动后同步查询第一个任务（此时任务已创建，无竞态问题）
                String currentAssignee = null;
                String currentTaskId = null;
                String currentTaskName = null;
                try
                {
                    List<Task> activeTasks = taskService.createTaskQuery()
                            .processInstanceId(processInstanceId)
                            .active()
                            .list();
                    if (!activeTasks.isEmpty())
                    {
                        Task firstTask = activeTasks.get(0);
                        currentAssignee = firstTask.getAssignee();
                        currentTaskId = firstTask.getId();
                        currentTaskName = firstTask.getName();
                    }
                }
                catch (Exception e)
                {
                    logger.warn("查询当前任务信息失败, processInstanceId={}", processInstanceId, e);
                }

                // 再保存表单数据（含当前处理人、任务ID和节点名称）
                // submitUser、deptId、deptName 从网关 header 获取，不依赖前端传参
                String submitUser = getCurrentUsername();
                if (submitUser == null || submitUser.isEmpty())
                {
                    submitUser = req.getSubmitUser(); // 兜底
                }
                String deptId = getCurrentDeptId();
                String deptName = getCurrentDeptName();

                FormDataSaveReq saveReq = new FormDataSaveReq();
                saveReq.setProcessInstanceId(processInstanceId);
                saveReq.setProcessDefinitionKey(processDefinitionKey);
                saveReq.setFormDefinitionId(req.getFormDefinitionId());
                saveReq.setFormData(req.getFormData());
                saveReq.setDetailData(req.getDetailData());
                saveReq.setSubmitUser(submitUser);
                saveReq.setDeptId(deptId);
                saveReq.setDeptName(deptName);
                saveReq.setComment(req.getComment());
                saveReq.setCurrentAssignee(currentAssignee);
                saveReq.setCurrentTaskId(currentTaskId);
                saveReq.setCurrentTaskName(currentTaskName);

                AjaxResult saveResult = feignClient.saveFormData(saveReq);
                if (!isCallSuccess(saveResult))
                {
                    // 表单保存失败，补偿：终止已启动的流程
                    try
                    {
                        runtimeService.deleteProcessInstance(processInstanceId, "表单数据保存失败，回滚流程");
                    }
                    catch (Exception ex)
                    {
                        logger.error("补偿删除流程实例失败, processInstanceId={}", processInstanceId, ex);
                    }
                    return error("启动失败：表单数据保存失败 — " + saveResult.get("msg"));
                }

                // 流程启动成功且表单数据保存成功，异步回调更新审批状态为 processing
                approvalStatusHelper.asyncUpdateApprovalStatus(processInstanceId, "processing");
            }
            else
            {
                // 无表单数据，直接启动
                startResult = processInstanceService.startProcess(processDefinitionKey, businessKey, variables);
                processInstanceId = (String) startResult.get("processInstanceId");
            }

            // 流程启动成功后，通知第一个审批人有新待办
            if (processInstanceId != null)
            {
                try
                {
                    List<Task> activeTasks = taskService.createTaskQuery()
                            .processInstanceId(processInstanceId)
                            .active()
                            .list();
                    ProcessDefinition pd = repositoryService.createProcessDefinitionQuery()
                            .processDefinitionKey(processDefinitionKey).latestVersion().singleResult();
                    String processName = pd != null ? pd.getName() : processDefinitionKey;

                    for (Task task : activeTasks)
                    {
                        String assignee = task.getAssignee();
                        if (assignee != null && !assignee.isEmpty())
                        {
                            messageNotifyHelper.notifyTodoArrived(assignee, processInstanceId,
                                    processName, task.getId());
                        }
                    }
                }
                catch (Exception e)
                {
                    logger.warn("流程启动后发送待办到达消息失败, processInstanceId={}", processInstanceId, e);
                }
            }

            return success(startResult);
        }
        catch (Exception e)
        {
            logger.error("启动流程实例失败", e);
            return error("启动失败：" + e.getMessage());
        }
    }

    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String processDefinitionKey,
                              @RequestParam(required = false) String startedBy,
                              @RequestParam(required = false) String businessKey,
                              @RequestParam(required = false, defaultValue = "1") Integer pageNum,
                              @RequestParam(required = false, defaultValue = "10") Integer pageSize)
    {
        List<Map<String, Object>> rows = processInstanceService.listInstances(processDefinitionKey, startedBy, businessKey, pageNum, pageSize);
        long total = processInstanceService.countInstances(processDefinitionKey, startedBy, businessKey);
        
        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }

    @PutMapping("/{id}/suspend")
    public AjaxResult suspend(@PathVariable String id)
    {
        processInstanceService.suspendInstance(id);
        return success("挂起成功");
    }

    @PutMapping("/{id}/activate")
    public AjaxResult activate(@PathVariable String id)
    {
        processInstanceService.activateInstance(id);
        return success("激活成功");
    }

    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable String id, @RequestParam(required = false) String reason)
    {
        processInstanceService.deleteInstance(id, reason);

        // 删除成功后异步回调更新审批状态为 withdrawn（撤回）
        approvalStatusHelper.asyncUpdateApprovalStatus(id, "withdrawn");

        return success("终止成功");
    }

    /**
     * 获取流程实例高亮数据（XML + 已完成节点 + 当前活动节点 + 已走过连线）
     */
    @GetMapping("/{instanceId}/highlight")
    public AjaxResult getHighlightData(@PathVariable String instanceId)
    {
        try
        {
            List<HistoricActivityInstance> allActivities = historyService.createHistoricActivityInstanceQuery()
                    .processInstanceId(instanceId)
                    .orderByHistoricActivityInstanceStartTime().asc()
                    .list();

            if (allActivities.isEmpty())
            {
                return error("流程实例不存在或无活动记录");
            }

            String processDefinitionId = allActivities.get(0).getProcessDefinitionId();

            String xml = processDefinitionService.getDefinitionXml(processDefinitionId);
            if (xml == null)
            {
                return error("流程定义不存在");
            }

            List<String> finishedActivityIds = new ArrayList<>();
            List<String> activeActivityIds = new ArrayList<>();

            try
            {
                activeActivityIds = runtimeService.getActiveActivityIds(instanceId);
            }
            catch (Exception e)
            {
                // 流程实例已结束，无活动节点
                logger.debug("获取活动节点失败（实例可能已结束）, instanceId={}", instanceId);
            }

            for (HistoricActivityInstance activity : allActivities)
            {
                String activityId = activity.getActivityId();
                if ("sequenceFlow".equals(activity.getActivityType()))
                {
                    continue;
                }
                if (activity.getEndTime() != null && !activeActivityIds.contains(activityId))
                {
                    // 排除被退回/跳转操作终止的活动节点，这些节点不应标记为已完成（绿色）
                    String deleteReason = activity.getDeleteReason();
                    if (deleteReason != null && deleteReason.contains("Change activity to"))
                    {
                        continue;
                    }
                    if (!finishedActivityIds.contains(activityId))
                    {
                        finishedActivityIds.add(activityId);
                    }
                }
            }

            List<String> finishedFlowIds = new ArrayList<>();
            BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
            List<String> allFinishedIds = new ArrayList<>(finishedActivityIds);
            allFinishedIds.addAll(activeActivityIds);

            for (String activityId : allFinishedIds)
            {
                FlowElement flowElement = bpmnModel.getMainProcess().getFlowElement(activityId, true);
                if (flowElement == null || !(flowElement instanceof FlowNode))
                {
                    continue;
                }
                FlowNode flowNode = (FlowNode) flowElement;
                for (SequenceFlow flow : flowNode.getOutgoingFlows())
                {
                    String targetId = flow.getTargetRef();
                    if (allFinishedIds.contains(targetId))
                    {
                        finishedFlowIds.add(flow.getId());
                    }
                }
            }

            Map<String, Object> data = new HashMap<>();
            data.put("xml", xml);
            data.put("finishedActivityIds", finishedActivityIds);
            data.put("activeActivityIds", activeActivityIds);
            data.put("finishedFlowIds", finishedFlowIds);

            return success(data);
        }
        catch (Exception e)
        {
            logger.error("获取流程实例高亮数据失败, instanceId={}", instanceId, e);
            return error("获取流程实例高亮数据失败");
        }
    }

    // ========== 私有方法 ==========

    private boolean isCallSuccess(AjaxResult result)
    {
        if (result == null)
        {
            return false;
        }
        Object codeObj = result.get("code");
        if (codeObj == null)
        {
            return false;
        }
        int code = codeObj instanceof Number ? ((Number) codeObj).intValue() : Integer.parseInt(codeObj.toString());
        return code == 200;
    }
}
