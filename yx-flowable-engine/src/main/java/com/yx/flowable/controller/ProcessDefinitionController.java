package com.yx.flowable.controller;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.io.IOUtils;
import org.flowable.bpmn.converter.BpmnXMLConverter;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.StartEvent;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.yx.flowable.common.web.controller.BaseController;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.common.web.page.TableDataInfo;
import com.yx.flowable.constants.FlowableConstants;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yx.flowable.feign.FormEngineFeignClient;
import com.yx.flowable.service.ProcessDefinitionService;

/**
 * 流程定义管理
 *
 * @author Yx
 */
@RestController
@RequestMapping("/process/definition")
public class ProcessDefinitionController extends BaseController
{
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Autowired
    private ProcessDefinitionService processDefinitionService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private org.flowable.engine.RuntimeService runtimeService;

    @Autowired
    private org.flowable.engine.HistoryService historyService;

    @Autowired
    private com.yx.flowable.mapper.NodeConfigMapper nodeConfigMapper;

    @Autowired
    private com.yx.flowable.mapper.ProcessModelExtMapper processModelExtMapper;

    @Autowired
    private FormEngineFeignClient feignClient;

    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String name,
                              @RequestParam(required = false) String key,
                              @RequestParam(required = false, defaultValue = "1") Integer pageNum,
                              @RequestParam(required = false, defaultValue = "10") Integer pageSize)
    {
        List<Map<String, Object>> rows = processDefinitionService.listDefinitions(name, key, pageNum, pageSize);
        long total = processDefinitionService.countDefinitions(name, key);
        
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
        processDefinitionService.suspendDefinition(id);
        return success("挂起成功");
    }
    
    @PutMapping("/{id}/activate")
    public AjaxResult activate(@PathVariable String id)
    {
        processDefinitionService.activateDefinition(id);
        return success("激活成功");
    }

    @DeleteMapping("/{deploymentId}")
    public AjaxResult remove(@PathVariable String deploymentId)
    {
        processDefinitionService.deleteDefinition(deploymentId);
        return success("删除成功");
    }

    /**
     * 深度删除流程定义（清理流程运行数据）
     * 删除内容：流程实例（运行中+历史）、部署
     * 注意：节点配置、表单数据、模型扩展（分类）跟模型绑定，在删除模型时清理，不在此处删除
     */
    @DeleteMapping("/deep-delete")
    public AjaxResult deepDelete(@RequestBody List<String> processDefinitionKeys)
    {
        if (processDefinitionKeys == null || processDefinitionKeys.isEmpty())
        {
            return error("请选择要删除的流程定义");
        }

        Map<String, Object> stats = new java.util.LinkedHashMap<>();
        int totalInstances = 0;
        int totalHistoryInstances = 0;
        int totalDeployments = 0;
        List<String> errors = new ArrayList<>();

        for (String processKey : processDefinitionKeys)
        {
            try
            {
                // 1. 删除运行中的流程实例
                List<org.flowable.engine.runtime.ProcessInstance> runningInstances =
                    runtimeService.createProcessInstanceQuery()
                        .processDefinitionKey(processKey).list();
                for (org.flowable.engine.runtime.ProcessInstance inst : runningInstances)
                {
                    runtimeService.deleteProcessInstance(inst.getId(), "流程定义深度删除");
                }
                totalInstances += runningInstances.size();

                // 2. 删除历史流程实例
                List<org.flowable.engine.history.HistoricProcessInstance> historyInstances =
                    historyService.createHistoricProcessInstanceQuery()
                        .processDefinitionKey(processKey).list();
                for (org.flowable.engine.history.HistoricProcessInstance hist : historyInstances)
                {
                    historyService.deleteHistoricProcessInstance(hist.getId());
                }
                totalHistoryInstances += historyInstances.size();

                // 3. 删除所有版本的部署
                List<ProcessDefinition> defs = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionKey(processKey).list();
                Set<String> deploymentIds = new HashSet<>();
                for (ProcessDefinition def : defs)
                {
                    deploymentIds.add(def.getDeploymentId());
                }
                for (String depId : deploymentIds)
                {
                    try
                    {
                        repositoryService.deleteDeployment(depId, true);
                        totalDeployments++;
                    }
                    catch (Exception e)
                    {
                        logger.warn("删除部署失败, deploymentId={}", depId, e);
                    }
                }
            }
            catch (Exception e)
            {
                logger.error("深度删除流程定义失败, processKey={}", processKey, e);
                errors.add(processKey + ": " + e.getMessage());
            }
        }

        stats.put("流程实例（运行中）", totalInstances);
        stats.put("流程实例（历史）", totalHistoryInstances);
        stats.put("部署记录", totalDeployments);
        if (!errors.isEmpty())
        {
            stats.put("errors", errors);
        }

        return success(stats);
    }

    /**
     * 部署流程定义（含表单校验和物理表同步）
     */
    @PostMapping("/deploy")
    public AjaxResult deploy(@RequestParam("file") MultipartFile file,
                             @RequestParam(value = "name", required = false) String name)
    {
        try
        {
            String fileName = file.getOriginalFilename();
            if (name == null || name.isEmpty()) { name = fileName; }
            byte[] fileBytes = file.getBytes();

            // 解析 BPMN XML 提取所有 formKey
            if (feignClient != null)
            {
                Set<String> formKeys = extractFormKeysFromBpmn(fileBytes);
                if (!formKeys.isEmpty())
                {
                    // 1. 校验表单是否存在且未禁用
                    AjaxResult validateResult = feignClient.validateForms(new ArrayList<>(formKeys));
                    if (!isCallSuccess(validateResult))
                    {
                        return error("部署失败：表单校验失败 — " + validateResult.get("msg"));
                    }
                    Map<String, Object> validateData = MAPPER.convertValue(
                            validateResult.get("data"), new TypeReference<Map<String, Object>>() {});
                    if (validateData != null)
                    {
                        Boolean valid = MAPPER.convertValue(validateData.get("valid"), Boolean.class);
                        if (valid == null || !valid)
                        {
                            StringBuilder sb = new StringBuilder("部署失败：表单校验不通过。");
                            List<String> missing = MAPPER.convertValue(
                                    validateData.get("missingFormIds"), new TypeReference<List<String>>() {});
                            List<String> disabled = MAPPER.convertValue(
                                    validateData.get("disabledFormIds"), new TypeReference<List<String>>() {});
                            if (missing != null && !missing.isEmpty())
                            {
                                sb.append(" 不存在的表单ID: ").append(String.join(", ", missing)).append("。");
                            }
                            if (disabled != null && !disabled.isEmpty())
                            {
                                sb.append(" 已禁用的表单ID: ").append(String.join(", ", disabled)).append("。");
                            }
                            return error(sb.toString());
                        }
                    }

                    // 2. 对每个表单调用 syncTable（表单引擎会判断 engineType=table 才真正同步）
                    List<String> syncErrors = new ArrayList<>();
                    for (String formKey : formKeys)
                    {
                        try
                        {
                            Long formId = Long.parseLong(formKey);
                            AjaxResult syncResult = feignClient.syncTable(formId);
                            if (!isCallSuccess(syncResult))
                            {
                                syncErrors.add("表单ID " + formKey + ": " + syncResult.get("msg"));
                            }
                        }
                        catch (NumberFormatException e)
                        {
                            logger.warn("formKey 不是有效的表单ID: {}", formKey);
                        }
                    }
                    if (!syncErrors.isEmpty())
                    {
                        return error("部署失败：物理表同步失败 — " + String.join("; ", syncErrors));
                    }
                }
            }

            // 执行 Flowable 部署
            InputStream inputStream = new java.io.ByteArrayInputStream(fileBytes);
            Deployment deployment = repositoryService.createDeployment()
                    .addInputStream(fileName, inputStream).name(name).deploy();
            return success("部署成功，部署 ID：" + deployment.getId());
        }
        catch (Exception e)
        {
            logger.error("流程定义部署失败", e);
            return error("部署失败：" + e.getMessage());
        }
    }

    /**
     * 获取启动表单
     */
    @GetMapping("/{key}/start-form")
    public AjaxResult getStartForm(@PathVariable String key)
    {
        try
        {
            // 获取最新流程定义
            ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionKey(key).latestVersion().singleResult();
            if (definition == null)
            {
                return error("流程定义不存在: " + key);
            }

            // 解析 BPMN 获取 StartEvent 的 formKey
            BpmnModel bpmnModel = repositoryService.getBpmnModel(definition.getId());
            Process process = bpmnModel.getMainProcess();
            String formKey = null;
            for (FlowElement element : process.getFlowElements())
            {
                if (element instanceof StartEvent)
                {
                    formKey = ((StartEvent) element).getFormKey();
                    break;
                }
            }

            if (formKey == null || formKey.isEmpty())
            {
                return success(null);
            }

            if (feignClient == null)
            {
                return success(null);
            }

            // 调用表单引擎获取表单定义
            AjaxResult formResult = feignClient.getFormDefinition(Long.parseLong(formKey));
            if (!isCallSuccess(formResult))
            {
                return error("获取启动表单失败: " + formResult.get("msg"));
            }
            return success(formResult.get("data"));
        }
        catch (Exception e)
        {
            logger.error("获取启动表单失败, key={}", key, e);
            return error("获取启动表单失败: " + e.getMessage());
        }
    }

    /**
     * 获取流程定义 BPMN XML
     */
    @GetMapping("/{id}/xml")
    public AjaxResult getDefinitionXml(@PathVariable String id)
    {
        try
        {
            String xmlString = processDefinitionService.getDefinitionXml(id);
            if (xmlString == null)
            {
                return error("流程定义不存在");
            }
            return success(xmlString);
        }
        catch (Exception e)
        {
            logger.error("获取流程定义XML失败, definitionId={}", id, e);
            return error("获取流程定义资源失败");
        }
    }

    /**
     * 获取流程定义图片（PNG）
     */
    @GetMapping("/{id}/diagram")
    public void getDefinitionDiagram(@PathVariable String id,
                                     @RequestParam(required = false) String instanceId,
                                     HttpServletResponse response)
    {
        try
        {
            InputStream diagramStream = processDefinitionService.generateDiagram(id, instanceId);
            if (diagramStream == null)
            {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"流程定义不存在\"}");
                return;
            }
            response.setContentType("image/png");
            try (OutputStream out = response.getOutputStream())
            {
                IOUtils.copy(diagramStream, out);
                out.flush();
            }
            finally
            {
                IOUtils.closeQuietly(diagramStream);
            }
        }
        catch (Exception e)
        {
            logger.error("获取流程定义图片失败, definitionId={}", id, e);
            try
            {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"获取流程定义资源失败\"}");
            }
            catch (Exception ex)
            {
                logger.error("写入错误响应失败", ex);
            }
        }
    }

    // ========== 私有方法 ==========

    /**
     * 从 BPMN XML 字节数组中提取所有 formKey
     */
    private Set<String> extractFormKeysFromBpmn(byte[] bpmnBytes)
    {
        Set<String> formKeys = new HashSet<>();
        try
        {
            BpmnXMLConverter converter = new BpmnXMLConverter();
            BpmnModel bpmnModel = converter.convertToBpmnModel(() ->
                    new java.io.ByteArrayInputStream(bpmnBytes), false, false);

            for (Process process : bpmnModel.getProcesses())
            {
                for (FlowElement element : process.getFlowElements())
                {
                    String fk = null;
                    if (element instanceof StartEvent)
                    {
                        fk = ((StartEvent) element).getFormKey();
                    }
                    else if (element instanceof UserTask)
                    {
                        fk = ((UserTask) element).getFormKey();
                    }
                    if (fk != null && !fk.isEmpty())
                    {
                        formKeys.add(fk);
                    }
                }
            }
        }
        catch (Exception e)
        {
            logger.warn("解析 BPMN XML 提取 formKey 失败", e);
        }
        return formKeys;
    }

    /**
     * 判断 Feign 调用是否成功
     */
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
