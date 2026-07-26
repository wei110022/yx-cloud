package com.yx.form.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.yx.form.common.constant.HttpStatus;
import com.yx.form.common.web.controller.BaseController;
import com.yx.form.common.web.domain.AjaxResult;
import com.yx.form.common.web.page.TableDataInfo;
import com.yx.form.domain.req.BizDataListReq;
import com.yx.form.domain.req.BizFieldSyncReq;
import com.yx.form.domain.req.FormDataSaveReq;
import com.yx.form.domain.vo.ApprovalCommentVO;
import com.yx.form.domain.vo.FormDataVO;
import com.yx.form.domain.vo.FormFieldMappingVO;
import com.yx.form.service.FormDataStoreService;

/**
 * 表单数据管理 Controller
 *
 * @author YX
 */
@RestController
@RequestMapping("/data")
public class FormDataController extends BaseController {

    @Autowired
    private FormDataStoreService formDataStoreService;

    @Autowired
    private com.yx.form.mapper.FormDataMapper formDataMapper;

    /**
     * 保存表单数据
     */
    @PostMapping("/save")
    public AjaxResult save(@RequestBody FormDataSaveReq req) {
        FormDataVO vo = formDataStoreService.saveFormData(req);
        return success(vo);
    }

    /**
     * 按流程实例查询提交记录
     */
    @GetMapping("/list")
    public AjaxResult list(@RequestParam String processInstanceId) {
        List<FormDataVO> list = formDataStoreService.listByProcessInstanceId(processInstanceId);
        return success(list);
    }

    /**
     * 查询单条提交记录
     */
    @GetMapping("/detail")
    public AjaxResult detail(@RequestParam String processInstanceId,
                             @RequestParam(required = false) String taskId) {
        FormDataVO vo = formDataStoreService.getDetail(processInstanceId, taskId);
        return success(vo);
    }

    /**
     * 补偿删除表单数据
     */
    @DeleteMapping("/compensate")
    public AjaxResult compensate(@RequestParam String processInstanceId,
                                 @RequestParam(required = false) String taskId) {
        formDataStoreService.compensate(processInstanceId, taskId);
        return success();
    }

    /**
     * 同步业务表字段（current_assignee、current_task_name、status）
     */
    @PutMapping("/biz/sync")
    public AjaxResult syncBizField(@RequestBody BizFieldSyncReq req) {
        formDataStoreService.syncBizField(req);
        return success();
    }

    /**
     * 通用数据列表查询
     */
    @GetMapping("/biz/list")
    public TableDataInfo listBizData(BizDataListReq req) {
        List<Map<String, Object>> data = formDataStoreService.listBizData(req);
        long total = formDataStoreService.countBizData(req);
        TableDataInfo info = new TableDataInfo();
        info.setCode(HttpStatus.SUCCESS);
        info.setMsg("查询成功");
        info.setRows(data);
        info.setTotal(total);
        return info;
    }

    /**
     * 获取列表列定义
     */
    @GetMapping("/biz/columns")
    public AjaxResult getColumns(@RequestParam Long formDefinitionId) {
        List<FormFieldMappingVO> columns = formDataStoreService.getColumns(formDefinitionId);
        return success(columns);
    }

    /**
     * 查询审批意见列表
     */
    @GetMapping("/comments")
    public AjaxResult listComments(@RequestParam String processInstanceId) {
        List<ApprovalCommentVO> comments = formDataStoreService.listComments(processInstanceId);
        return success(comments);
    }

    /**
     * 更新审批状态（供 yx-flowable-engine 回调）
     */
    @PutMapping("/approval-status")
    public AjaxResult updateApprovalStatus(
            @RequestParam String processInstanceId,
            @RequestParam String approvalStatus) {
        int rows = formDataStoreService.updateApprovalStatus(processInstanceId, approvalStatus);
        return toAjax(rows);
    }

    /**
     * 按审批状态分组统计（供 yx-flowable-engine 查询草稿分组）
     */
    @GetMapping("/group-stats")
    public AjaxResult getGroupStats(@RequestParam String submitUser,
                                     @RequestParam String approvalStatus) {
        return success(formDataStoreService.getGroupStatsByApprovalStatus(submitUser, approvalStatus));
    }

    /**
     * 按流程定义 Key 删除表单数据（供流程定义深度删除调用）
     */
    @DeleteMapping("/by-process-key")
    public AjaxResult deleteByProcessDefinitionKey(@RequestParam String processDefinitionKey) {
        int count = formDataMapper.countByProcessDefinitionKey(processDefinitionKey);
        formDataMapper.deleteByProcessDefinitionKey(processDefinitionKey);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("deletedCount", count);
        return success(result);
    }

    /**
     * 按 ID 查询草稿详情（草稿回显用，草稿无 processInstanceId）
     */
    @GetMapping("/draft/detail/{id}")
    public AjaxResult getDraftDetail(@PathVariable Long id) {
        FormDataVO vo = formDataStoreService.getDetailById(id);
        return success(vo);
    }

    /**
     * 按提交人和审批状态分页查询列表（供 yx-flowable-engine 查询草稿卡片）
     */
    @GetMapping("/list-by-status")
    public AjaxResult listByApprovalStatus(@RequestParam String submitUser,
                                            @RequestParam String approvalStatus,
                                            @RequestParam(required = false) String processDefinitionKey,
                                            @RequestParam(defaultValue = "1") Integer pageNum,
                                            @RequestParam(defaultValue = "20") Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<com.yx.form.domain.FormData> rows = formDataMapper.selectBySubmitUserAndApprovalStatus(
                submitUser, approvalStatus, processDefinitionKey, offset, pageSize);
        int total = formDataMapper.countBySubmitUserAndApprovalStatus(
                submitUser, approvalStatus, processDefinitionKey);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("rows", rows);
        result.put("total", total);
        return success(result);
    }

    /**
     * 删除草稿（按 ID + 提交人校验）
     */
    @DeleteMapping("/draft/{id}")
    public AjaxResult deleteDraft(@PathVariable Long id,
                                   @RequestParam String submitUser) {
        int rows = formDataMapper.deleteByIdAndSubmitUser(id, submitUser);
        return rows > 0 ? success("删除成功") : error("草稿不存在或无权删除");
    }

    /**
     * 将流程实例的表单数据复制为草稿（撤回/驳回终止时调用）
     * 将原记录的 approvalStatus 改为 draft
     */
    @PostMapping("/copy-to-draft")
    public AjaxResult copyToDraft(@RequestParam String processInstanceId,
                                   @RequestParam String submitUser) {
        int rows = formDataMapper.updateApprovalStatusByProcessInstanceId(processInstanceId, "draft");
        if (rows > 0) {
            return success("草稿保存成功");
        }
        return error("未找到对应的表单数据");
    }
}
