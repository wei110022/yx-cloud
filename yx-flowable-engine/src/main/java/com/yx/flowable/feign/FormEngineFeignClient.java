package com.yx.flowable.feign;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.form.BizFieldSyncReq;
import com.yx.flowable.domain.form.FormDataSaveReq;

/**
 * 表单引擎 Feign 客户端
 * <p>
 * 流程引擎通过此客户端调用表单引擎的 REST API。
 * 返回值统一使用 AjaxResult（HashMap 结构），调用方需自行提取 data 字段。
 * </p>
 *
 * @author YX
 */
@FeignClient(name = "yx-form-engine", fallbackFactory = FormEngineFallbackFactory.class)
public interface FormEngineFeignClient {

    /**
     * 保存表单数据
     */
    @PostMapping("/data/save")
    AjaxResult saveFormData(@RequestBody FormDataSaveReq req);

    /**
     * 补偿删除表单数据（分布式事务回滚用）
     */
    @DeleteMapping("/data/compensate")
    AjaxResult compensateFormData(@RequestParam("processInstanceId") String processInstanceId,
                                   @RequestParam(value = "taskId", required = false) String taskId);

    /**
     * 查询单个表单定义
     */
    @GetMapping("/definition/{id}")
    AjaxResult getFormDefinition(@PathVariable("id") Long id);

    /**
     * 批量校验表单是否存在且未禁用
     */
    @PostMapping("/definition/validate")
    AjaxResult validateForms(@RequestBody List<String> formIds);

    /**
     * 同步物理表结构
     */
    @PostMapping("/definition/{id}/sync-table")
    AjaxResult syncTable(@PathVariable("id") Long id);

    /**
     * 切换表单定义状态
     */
    @PutMapping("/definition/{id}/status")
    AjaxResult updateFormStatus(@PathVariable("id") Long id,
                                 @RequestParam("status") String status);

    /**
     * 按流程实例查询所有表单提交记录
     */
    @GetMapping("/data/list")
    AjaxResult listFormData(@RequestParam("processInstanceId") String processInstanceId);

    /**
     * 查询单条表单提交记录
     */
    @GetMapping("/data/detail")
    AjaxResult getFormDataDetail(@RequestParam("processInstanceId") String processInstanceId,
                                  @RequestParam(value = "taskId", required = false) String taskId);

    /**
     * 同步业务表字段（TaskListener / ExecutionListener 调用）
     */
    @PutMapping("/data/biz/sync")
    AjaxResult syncBizField(@RequestBody BizFieldSyncReq req);

    /**
     * 更新审批状态（流程状态变更时回调）
     */
    @PutMapping("/data/approval-status")
    AjaxResult updateApprovalStatus(@RequestParam("processInstanceId") String processInstanceId,
                                     @RequestParam("approvalStatus") String approvalStatus);

    /**
     * 按审批状态分组统计（查询草稿分组）
     */
    @GetMapping("/data/group-stats")
    AjaxResult getGroupStatsByApprovalStatus(@RequestParam("submitUser") String submitUser,
                                              @RequestParam("approvalStatus") String approvalStatus);

    /**
     * 按流程定义 Key 删除表单数据
     */
    @DeleteMapping("/data/by-process-key")
    AjaxResult deleteFormDataByProcessKey(@RequestParam("processDefinitionKey") String processDefinitionKey);

    /**
     * 按提交人和审批状态分页查询列表（草稿卡片查询）
     */
    @GetMapping("/data/list-by-status")
    AjaxResult listByApprovalStatus(@RequestParam("submitUser") String submitUser,
                                     @RequestParam("approvalStatus") String approvalStatus,
                                     @RequestParam(value = "processDefinitionKey", required = false) String processDefinitionKey,
                                     @RequestParam("pageNum") Integer pageNum,
                                     @RequestParam("pageSize") Integer pageSize);

    /**
     * 删除草稿
     */
    @DeleteMapping("/data/draft/{id}")
    AjaxResult deleteDraft(@PathVariable("id") Long id,
                            @RequestParam("submitUser") String submitUser);

    /**
     * 将流程实例的表单数据复制为草稿（驳回终止/发起人撤回时调用）
     */
    @PostMapping("/data/copy-to-draft")
    AjaxResult copyToDraft(@RequestParam("processInstanceId") String processInstanceId,
                            @RequestParam("submitUser") String submitUser);
}
