package com.yx.flowable.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import com.yx.flowable.common.web.controller.BaseController;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.nodeconfig.NodeConfigSaveReq;
import com.yx.flowable.domain.nodeconfig.NodeConfigVO;
import com.yx.flowable.domain.nodeconfig.FormRelationVO;
import com.yx.flowable.domain.nodeconfig.ProcessFormVO;
import com.yx.flowable.service.NodeConfigService;

/**
 * 流程节点配置管理
 *
 * @author YX
 */
@RestController
@RequestMapping("/node-config")
public class NodeConfigController extends BaseController {

    @Autowired
    private NodeConfigService nodeConfigService;

    /** 保存节点配置（upsert） */
    @PostMapping("/save")
    public AjaxResult save(@Validated @RequestBody NodeConfigSaveReq req) {
        nodeConfigService.saveOrUpdate(req);
        return success("保存成功");
    }

    /** 批量保存节点配置 */
    @PostMapping("/batch-save")
    public AjaxResult batchSave(@Validated @RequestBody List<NodeConfigSaveReq> reqList) {
        nodeConfigService.batchSaveOrUpdate(reqList);
        return success("批量保存成功");
    }

    /** 查询单个节点配置 */
    @GetMapping
    public AjaxResult get(@RequestParam String processDefinitionKey,
                          @RequestParam String nodeId) {
        NodeConfigVO vo = nodeConfigService.getByProcessAndNode(processDefinitionKey, nodeId);
        return success(vo);
    }

    /** 查询流程下所有节点配置 */
    @GetMapping("/list")
    public AjaxResult list(@RequestParam String processDefinitionKey) {
        List<NodeConfigVO> list = nodeConfigService.listByProcess(processDefinitionKey);
        return success(list);
    }

    /** 删除流程下所有节点配置 */
    @DeleteMapping
    public AjaxResult deleteByProcess(@RequestParam String processDefinitionKey) {
        nodeConfigService.deleteByProcess(processDefinitionKey);
        return success("删除成功");
    }

    /** 删除单个节点配置 */
    @DeleteMapping("/node")
    public AjaxResult deleteNode(@RequestParam String processDefinitionKey,
                                 @RequestParam String nodeId) {
        nodeConfigService.deleteByProcessAndNode(processDefinitionKey, nodeId);
        return success("删除成功");
    }

    /** 查询引用某表单的流程模型列表 */
    @GetMapping("/form-relations")
    public AjaxResult formRelations(@RequestParam Long formDefinitionId) {
        List<FormRelationVO> list = nodeConfigService.getFormRelations(formDefinitionId);
        return success(list);
    }

    /** 查询流程模型关联的表单列表 */
    @GetMapping("/process-forms")
    public AjaxResult processForms(@RequestParam String processDefinitionKey) {
        List<ProcessFormVO> list = nodeConfigService.getProcessForms(processDefinitionKey);
        return success(list);
    }

    /** 同步节点配置（清理过期节点） */
    @PostMapping("/sync")
    public AjaxResult syncNodes(@RequestParam String processDefinitionKey,
                                @RequestBody List<String> activeNodeIds) {
        nodeConfigService.syncNodes(processDefinitionKey, activeNodeIds);
        return success("同步成功");
    }

    /** 查询引用指定表单的流程定义数量（供 form-engine 删除/禁用保护调用） */
    @GetMapping("/countByFormId")
    public AjaxResult countByFormDefinitionId(
            @RequestParam Long formDefinitionId,
            @RequestParam(defaultValue = "false") boolean onlyActive) {
        int count = nodeConfigService.countByFormDefinitionId(formDefinitionId, onlyActive);
        return success(count);
    }
}
