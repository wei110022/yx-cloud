package com.yx.flowable.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.StartEvent;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.yx.flowable.common.web.controller.BaseController;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.common.web.page.TableDataInfo;
import com.yx.flowable.constants.FlowableConstants;
import com.yx.flowable.domain.form.FormDataSaveReq;
import com.yx.flowable.domain.form.TaskCompleteReq;
import com.yx.flowable.domain.nodeconfig.NodeConfig;
import com.yx.flowable.domain.nodeconfig.NodeConfigVO;
import com.yx.flowable.mapper.NodeConfigMapper;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.service.FlowableTaskService;
import com.yx.flowable.service.NodeConfigService;
import com.yx.flowable.service.approval.MessageNotifyHelper;

/**
 * 任务管理
 *
 * @author Yx
 */
@RestController
@RequestMapping("/task")
public class TaskController extends BaseController
{
    @Autowired
    private FlowableTaskService flowableTaskService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private FormEngineFeignClient feignClient;

    @Autowired
    private NodeConfigService nodeConfigService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private NodeConfigMapper nodeConfigMapper;

    @Autowired
    private MessageNotifyHelper messageNotifyHelper;

    @GetMapping("/todo")
    public TableDataInfo todo(@RequestParam String userId,
                              @RequestParam(required = false) Long categoryId,
                              @RequestParam(required = false, defaultValue = "1") Integer pageNum,
                              @RequestParam(required = false, defaultValue = "10") Integer pageSize)
    {
        List<Map<String, Object>> rows = flowableTaskService.listTodoTasks(userId, categoryId, pageNum, pageSize);
        long total = flowableTaskService.countTodoTasks(userId, categoryId);
        
        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }

    @PutMapping("/{id}/claim")
    public AjaxResult claim(@PathVariable String id, @RequestParam String userId)
    {
        flowableTaskService.claimTask(id, userId);
        return success("签收成功");
    }

    /**
     * 获取任务表单（Schema + 历史数据）
     * 三级回退查找逻辑：①任务节点 formKey → ②node_config.form_definition_id → ③开始节点 formKey
     * 新增返回字段：inherited（是否继承）、isResubmit（是否退回重新提交）、canWithdraw（是否可撤回）
     */
    @GetMapping("/{id}/form")
    public AjaxResult getTaskForm(@PathVariable String id,
                                  @RequestParam(required = false) String userId)
    {
        try
        {
            // 先查运行中任务，查不到再查历史任务（已办场景）
            Task task = taskService.createTaskQuery().taskId(id).singleResult();
            String processDefinitionId;
            String processInstanceId;
            String taskDefinitionKey;

            if (task != null)
            {
                processDefinitionId = task.getProcessDefinitionId();
                processInstanceId = task.getProcessInstanceId();
                taskDefinitionKey = task.getTaskDefinitionKey();
            }
            else
            {
                // 从历史任务表查
                HistoricTaskInstance histTask = historyService.createHistoricTaskInstanceQuery()
                        .taskId(id).singleResult();
                if (histTask == null)
                {
                    return error("任务不存在: " + id);
                }
                processDefinitionId = histTask.getProcessDefinitionId();
                processInstanceId = histTask.getProcessInstanceId();
                taskDefinitionKey = histTask.getTaskDefinitionKey();
            }

            String processKey = processDefinitionId.split(":")[0];

            // 获取 BPMN 模型
            BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
            Process process = bpmnModel.getMainProcess();
            FlowElement flowElement = process.getFlowElement(taskDefinitionKey, true);

            // ========== 三级回退查找表单定义 ==========
            Long formDefId = null;
            boolean inherited = false;

            // 第一级：任务节点 formKey
            if (flowElement instanceof UserTask)
            {
                String formKey = ((UserTask) flowElement).getFormKey();
                if (formKey != null && !formKey.isEmpty())
                {
                    try
                    {
                        formDefId = Long.parseLong(formKey);
                    }
                    catch (NumberFormatException e)
                    {
                        logger.warn("任务节点 formKey 格式异常: {}", formKey);
                    }
                }
            }

            // 第二级：node_config.form_definition_id
            if (formDefId == null)
            {
                try
                {
                    NodeConfig nodeConfig = nodeConfigMapper.selectByProcessAndNode(
                            processKey, taskDefinitionKey);
                    if (nodeConfig != null && nodeConfig.getFormDefinitionId() != null)
                    {
                        formDefId = nodeConfig.getFormDefinitionId();
                    }
                }
                catch (Exception e)
                {
                    logger.warn("查询 node_config 失败, processKey={}, nodeId={}",
                            processKey, taskDefinitionKey, e);
                }
            }

            // 第三级：开始节点 formKey（标记 inherited）
            if (formDefId == null)
            {
                for (FlowElement element : process.getFlowElements())
                {
                    if (element instanceof StartEvent)
                    {
                        String startFormKey = ((StartEvent) element).getFormKey();
                        if (startFormKey != null && !startFormKey.isEmpty())
                        {
                            try
                            {
                                formDefId = Long.parseLong(startFormKey);
                                inherited = true;
                            }
                            catch (NumberFormatException e)
                            {
                                logger.warn("开始节点 formKey 格式异常: {}", startFormKey);
                            }
                        }
                        break;
                    }
                }
            }

            Map<String, Object> data = new HashMap<>();
            data.put("inherited", inherited);

            // ========== 查询表单定义和历史数据 ==========
            if (formDefId != null && feignClient != null)
            {
                // 获取表单定义 Schema
                AjaxResult formResult = feignClient.getFormDefinition(formDefId);
                if (isCallSuccess(formResult))
                {
                    data.put("formDefinition", formResult.get("data"));
                }
                else
                {
                    data.put("formDefinition", null);
                }

                // 获取历史表单数据
                AjaxResult historyResult = feignClient.listFormData(processInstanceId);
                if (isCallSuccess(historyResult))
                {
                    data.put("historyData", historyResult.get("data"));
                }
                else
                {
                    data.put("historyData", null);
                }
            }
            else
            {
                // 无表单定义或表单引擎不可用
                data.put("formDefinition", null);
                data.put("historyData", null);

                // 尝试获取历史表单数据供只读展示
                if (feignClient != null)
                {
                    try
                    {
                        AjaxResult historyResult = feignClient.listFormData(processInstanceId);
                        if (isCallSuccess(historyResult))
                        {
                            data.put("historyData", historyResult.get("data"));
                        }
                    }
                    catch (Exception e)
                    {
                        logger.warn("获取历史表单数据失败", e);
                    }
                }
            }

            // ========== 获取节点配置（字段权限 + 按钮配置） ==========
            try
            {
                NodeConfigVO nodeConfigVO = nodeConfigService.getByProcessAndNode(
                        processKey, taskDefinitionKey);
                data.put("fieldPermissions", nodeConfigVO != null ? nodeConfigVO.getFieldPermissions() : null);
                data.put("buttonConfig", nodeConfigVO != null ? nodeConfigVO.getButtonConfig() : null);
            }
            catch (Exception e)
            {
                logger.warn("获取节点配置失败, taskId={}", id, e);
                data.put("fieldPermissions", null);
                data.put("buttonConfig", null);
            }

            // ========== 计算 isResubmit 和 canWithdraw ==========
            boolean isResubmit = false;
            boolean canWithdraw = false;

            try
            {
                // 获取流程发起人
                HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(processInstanceId).singleResult();
                String startUserId = (hpi != null) ? hpi.getStartUserId() : null;

                if (userId != null && !userId.isEmpty() && startUserId != null)
                {
                    // isResubmit：任务是被退回产生的 + 当前用户是流程发起人
                    if (userId.equals(startUserId))
                    {
                        // 查询流程历史中是否有退回操作记录（通过查找 deleteReason 包含退回相关信息的历史活动）
                        List<HistoricActivityInstance> activities = historyService
                                .createHistoricActivityInstanceQuery()
                                .processInstanceId(processInstanceId)
                                .activityType("userTask")
                                .finished()
                                .orderByHistoricActivityInstanceEndTime()
                                .desc()
                                .list();

                        // 如果存在已完成的历史活动，且当前任务的 assignee 等于发起人，说明可能是退回场景
                        // 更精确的判断：检查是否有活动的 deleteReason 包含跳转信息
                        for (HistoricActivityInstance activity : activities)
                        {
                            String deleteReason = activity.getDeleteReason();
                            if (deleteReason != null && deleteReason.contains("Change activity to"))
                            {
                                // 存在跳转记录，且当前用户是发起人，判定为退回重新提交
                                isResubmit = true;
                                break;
                            }
                        }
                    }

                    // canWithdraw：当前用户是发起人 + 当前任务是最近创建的（没有后续任务被完成）
                    if (userId.equals(startUserId))
                    {
                        // 查询当前流程实例中所有活跃任务
                        List<Task> activeTasks = taskService.createTaskQuery()
                                .processInstanceId(processInstanceId).list();

                        // 当前任务是唯一活跃任务，或者没有后续已完成的任务
                        // 检查是否有比当前任务更新的已完成任务
                        boolean hasLaterCompletedTask = false;
                        List<HistoricActivityInstance> completedAfter = historyService
                                .createHistoricActivityInstanceQuery()
                                .processInstanceId(processInstanceId)
                                .activityType("userTask")
                                .finished()
                                .orderByHistoricActivityInstanceEndTime()
                                .desc()
                                .list();

                        if (!completedAfter.isEmpty())
                        {
                            HistoricActivityInstance latestCompleted = completedAfter.get(0);
                            // 如果最近完成的任务的结束时间晚于当前任务的创建时间，说明有后续任务已处理
                            if (task.getCreateTime() != null && latestCompleted.getEndTime() != null
                                    && latestCompleted.getEndTime().after(task.getCreateTime()))
                            {
                                hasLaterCompletedTask = true;
                            }
                        }

                        // 发起人 + 没有后续任务被完成 → 可撤回
                        canWithdraw = !hasLaterCompletedTask;
                    }
                }
            }
            catch (Exception e)
            {
                logger.warn("计算 isResubmit/canWithdraw 失败, taskId={}", id, e);
            }

            data.put("isResubmit", isResubmit);
            data.put("canWithdraw", canWithdraw);

            return success(data);
        }
        catch (Exception e)
        {
            logger.error("获取任务表单失败, taskId={}", id, e);
            return error("获取任务表单失败: " + e.getMessage());
        }
    }

    /**
     * 完成任务（支持表单数据保存和审批意见）
     */
    @PostMapping("/{id}/complete")
    public AjaxResult complete(@PathVariable String id,
                               @RequestBody(required = false) TaskCompleteReq req)
    {
        try
        {
            if (req == null)
            {
                // 兼容无请求体的简单完成
                flowableTaskService.completeTask(id, null);
                return success("完成成功");
            }

            Task task = taskService.createTaskQuery().taskId(id).singleResult();
            if (task == null)
            {
                return error("任务不存在: " + id);
            }

            String processInstanceId = task.getProcessInstanceId();
            String processDefinitionKey = task.getProcessDefinitionId();
            // 提取 processDefinitionKey（格式: key:version:id）
            try
            {
                processDefinitionKey = processDefinitionKey.split(":")[0];
            }
            catch (Exception e)
            {
                // 保持原值
            }

            Map<String, Object> variables = req.getVariables();
            if (variables == null) { variables = new HashMap<>(); }

            boolean hasFormData = feignClient != null && req.getFormDefinitionId() != null;

            if (hasFormData)
            {
                // 将主表数据加入流程变量
                if (req.getFormData() != null)
                {
                    variables.putAll(req.getFormData());
                }

                // 保存表单数据
                FormDataSaveReq saveReq = new FormDataSaveReq();
                saveReq.setProcessInstanceId(processInstanceId);
                saveReq.setProcessDefinitionKey(processDefinitionKey);
                saveReq.setFormDefinitionId(req.getFormDefinitionId());
                saveReq.setFormData(req.getFormData());
                saveReq.setDetailData(req.getDetailData());
                saveReq.setSubmitUser(req.getSubmitUser());
                saveReq.setDeptId(req.getDeptId());
                saveReq.setDeptName(req.getDeptName());
                saveReq.setComment(req.getComment());

                AjaxResult saveResult = feignClient.saveFormData(saveReq);
                if (!isCallSuccess(saveResult))
                {
                    return error("完成失败：表单数据保存失败 — " + saveResult.get("msg"));
                }

                // 完成任务
                try
                {
                    flowableTaskService.completeTask(id, variables);
                }
                catch (Exception e)
                {
                    // 任务完成失败，补偿表单数据
                    try
                    {
                        feignClient.compensateFormData(processInstanceId, id);
                    }
                    catch (Exception ex)
                    {
                        logger.error("补偿表单数据失败, processInstanceId={}, taskId={}",
                                processInstanceId, id, ex);
                    }
                    throw e;
                }

                // 添加审批意见到 Flowable（type 使用审批动作，用于时间线展示）
                if (req.getComment() != null && !req.getComment().isEmpty())
                {
                    try
                    {
                        String actionType = req.getAction() != null ? req.getAction() : "comment";
                        taskService.addComment(id, processInstanceId, actionType, req.getComment());
                    }
                    catch (Exception e)
                    {
                        logger.warn("添加审批意见到 Flowable 失败, taskId={}", id, e);
                    }
                }
            }
            else
            {
                // 无表单数据，直接完成
                flowableTaskService.completeTask(id, variables);

                // 仍然添加审批意见
                if (req.getComment() != null && !req.getComment().isEmpty())
                {
                    try
                    {
                        String actionType = req.getAction() != null ? req.getAction() : "comment";
                        taskService.addComment(id, processInstanceId, actionType, req.getComment());
                    }
                    catch (Exception e)
                    {
                        logger.warn("添加审批意见到 Flowable 失败, taskId={}", id, e);
                    }
                }
            }

            // 发送待办到达消息给新任务的审批人
            notifyNewTaskAssignees(processInstanceId, id);

            return success("完成成功");
        }
        catch (Exception e)
        {
            logger.error("完成任务失败, taskId={}", id, e);
            return error("完成失败：" + e.getMessage());
        }
    }

    /**
     * 按流程实例ID获取表单（Schema + 历史数据），供"我发起的"详情使用
     * 查找逻辑：开始节点 formKey → node_config.form_definition_id
     */
    @GetMapping("/instance/{processInstanceId}/form")
    public AjaxResult getInstanceForm(@PathVariable String processInstanceId)
    {
        try
        {
            // 1. 查询流程实例（先查运行中，再查历史）
            String processDefinitionId = null;
            try
            {
                org.flowable.engine.runtime.ProcessInstance pi = runtimeService
                        .createProcessInstanceQuery()
                        .processInstanceId(processInstanceId)
                        .singleResult();
                if (pi != null)
                {
                    processDefinitionId = pi.getProcessDefinitionId();
                }
            }
            catch (Exception e)
            {
                logger.warn("查询运行中流程实例失败, processInstanceId={}", processInstanceId, e);
            }

            if (processDefinitionId == null)
            {
                HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(processInstanceId)
                        .singleResult();
                if (hpi == null)
                {
                    return error("流程实例不存在: " + processInstanceId);
                }
                processDefinitionId = hpi.getProcessDefinitionId();
            }

            String processKey = processDefinitionId.split(":")[0];

            // 2. 从开始节点获取 formKey
            BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
            Process process = bpmnModel.getMainProcess();

            Long formDefId = null;
            for (FlowElement element : process.getFlowElements())
            {
                if (element instanceof StartEvent)
                {
                    String startFormKey = ((StartEvent) element).getFormKey();
                    if (startFormKey != null && !startFormKey.isEmpty())
                    {
                        try
                        {
                            formDefId = Long.parseLong(startFormKey);
                        }
                        catch (NumberFormatException e)
                        {
                            logger.warn("开始节点 formKey 格式异常: {}", startFormKey);
                        }
                    }
                    break;
                }
            }

            // 3. 回退：从 node_config 查开始节点配置
            if (formDefId == null)
            {
                try
                {
                    NodeConfig nodeConfig = nodeConfigMapper.selectByProcessAndNode(processKey, "startEvent");
                    if (nodeConfig != null && nodeConfig.getFormDefinitionId() != null)
                    {
                        formDefId = nodeConfig.getFormDefinitionId();
                    }
                }
                catch (Exception e)
                {
                    logger.warn("查询 node_config 失败, processKey={}", processKey, e);
                }
            }

            Map<String, Object> data = new HashMap<>();

            // 4. 查询表单定义和历史数据
            if (formDefId != null && feignClient != null)
            {
                AjaxResult formResult = feignClient.getFormDefinition(formDefId);
                data.put("formDefinition", isCallSuccess(formResult) ? formResult.get("data") : null);

                AjaxResult historyResult = feignClient.listFormData(processInstanceId);
                data.put("historyData", isCallSuccess(historyResult) ? historyResult.get("data") : null);
            }
            else
            {
                data.put("formDefinition", null);
                // 即使没有 formDefId，也尝试获取历史数据
                if (feignClient != null)
                {
                    try
                    {
                        AjaxResult historyResult = feignClient.listFormData(processInstanceId);
                        data.put("historyData", isCallSuccess(historyResult) ? historyResult.get("data") : null);
                    }
                    catch (Exception e)
                    {
                        logger.warn("获取历史表单数据失败, processInstanceId={}", processInstanceId, e);
                        data.put("historyData", null);
                    }
                }
                else
                {
                    data.put("historyData", null);
                }
            }

            return success(data);
        }
        catch (Exception e)
        {
            logger.error("获取流程实例表单失败, processInstanceId={}", processInstanceId, e);
            return error("获取流程实例表单失败: " + e.getMessage());
        }
    }

    @PutMapping("/{id}/delegate")
    public AjaxResult delegate(@PathVariable String id, @RequestParam String userId)
    {
        flowableTaskService.delegateTask(id, userId);
        return success("委派成功");
    }

    @PutMapping("/{id}/transfer")
    public AjaxResult transfer(@PathVariable String id, @RequestParam String userId)
    {
        flowableTaskService.transferTask(id, userId);
        return success("转办成功");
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

    /**
     * 通知新任务的审批人（待办到达消息）
     * <p>
     * 任务完成后查询流程实例当前活动任务，向新任务的审批人发送待办到达消息。
     * </p>
     *
     * @param processInstanceId 流程实例ID
     * @param completedTaskId   已完成的任务ID
     */
    private void notifyNewTaskAssignees(String processInstanceId, String completedTaskId)
    {
        try
        {
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId).list();
            if (activeTasks == null || activeTasks.isEmpty())
            {
                return;
            }

            HistoricProcessInstance hpi = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId).singleResult();
            String processName = hpi != null ? hpi.getProcessDefinitionName() : "";

            for (Task activeTask : activeTasks)
            {
                String assignee = activeTask.getAssignee();
                if (assignee != null && !assignee.isEmpty())
                {
                    messageNotifyHelper.notifyTodoArrived(assignee, processInstanceId,
                            processName, activeTask.getId());
                }
            }
        }
        catch (Exception e)
        {
            logger.warn("发送待办到达消息失败, processInstanceId={}, completedTaskId={}",
                    processInstanceId, completedTaskId, e);
        }
    }
}
