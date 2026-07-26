package com.yx.form.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.github.pagehelper.PageHelper;
import com.yx.form.common.constant.HttpStatus;
import com.yx.form.common.web.controller.BaseController;
import com.yx.form.common.web.domain.AjaxResult;
import com.yx.form.common.web.page.TableDataInfo;
import com.yx.form.domain.FormDefinition;
import com.yx.form.domain.req.FormDefinitionCreateReq;
import com.yx.form.domain.req.FormDefinitionUpdateReq;
import com.yx.form.domain.vo.FormDefinitionSimpleVO;
import com.yx.form.domain.vo.FormDefinitionVO;
import com.yx.form.domain.vo.FormValidateResult;
import com.yx.form.domain.vo.TablePreviewVO;
import com.yx.form.domain.vo.TableSyncResultVO;
import com.yx.form.domain.FormFieldMapping;
import com.yx.form.service.FormDefinitionService;
import com.yx.form.service.FieldMappingService;
import com.yx.form.service.impl.BizTableManager;

/**
 * 表单定义管理 Controller
 *
 * @author YX
 */
@RestController
@RequestMapping("/definition")
public class FormDefinitionController extends BaseController {

    @Autowired
    private FormDefinitionService formDefinitionService;

    @Autowired
    private FieldMappingService fieldMappingService;

    @Autowired
    private BizTableManager bizTableManager;

    /**
     * 创建表单定义
     */
    @PostMapping
    public AjaxResult create(@RequestBody FormDefinitionCreateReq req) {
        FormDefinitionVO vo = formDefinitionService.create(req);
        return success(vo);
    }

    /**
     * 查询单个表单定义
     */
    @GetMapping("/{id}")
    public AjaxResult getById(@PathVariable Long id) {
        FormDefinitionVO vo = formDefinitionService.getById(id);
        return success(vo);
    }

    /**
     * 分页查询表单定义列表
     */
    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String name,
                              @RequestParam(required = false) String formKey,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String syncStatus,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "10") Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<FormDefinition> list = formDefinitionService.listPage(name, formKey, status, syncStatus);
        return getDataTable(list);
    }

    /**
     * 更新表单定义
     */
    @PutMapping("/{id}")
    public AjaxResult update(@PathVariable Long id,
                             @RequestBody FormDefinitionUpdateReq req) {
        FormDefinitionVO vo = formDefinitionService.update(id, req);
        return success(vo);
    }

    /**
     * 删除表单定义
     */
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id) {
        try {
            formDefinitionService.delete(id);
            return success();
        } catch (RuntimeException e) {
            String msg = e.getMessage();
            // 引用冲突时返回 409 Conflict
            if (msg != null && msg.contains("无法删除")) {
                return AjaxResult.error(HttpStatus.CONFLICT, msg);
            }
            return error(msg);
        }
    }

    /**
     * 复制表单定义
     */
    @PostMapping("/{id}/copy")
    public AjaxResult copy(@PathVariable Long id) {
        FormDefinitionVO vo = formDefinitionService.copy(id);
        return success(vo);
    }

    /**
     * 查询字段映射
     */
    @GetMapping("/{id}/mappings")
    public AjaxResult getMappings(@PathVariable Long id) {
        return success(fieldMappingService.listByFormDefinitionId(id));
    }

    /**
     * 批量校验表单是否存在且未禁用
     */
    @PostMapping("/validate")
    public AjaxResult validate(@RequestBody List<String> formIds) {
        FormValidateResult result = formDefinitionService.validateForms(formIds);
        return success(result);
    }

    /**
     * 同步物理表结构
     */
    @PostMapping("/{id}/sync-table")
    public AjaxResult syncTable(@PathVariable Long id) {
        FormDefinitionVO vo = formDefinitionService.getById(id);
        if (vo == null) {
            return error("表单定义不存在，id=" + id);
        }
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(vo.getFormKey());
        TableSyncResultVO result = bizTableManager.syncTable(vo.getFormKey(), vo.getEngineType(), mappings);
        if (result.isSuccess()) {
            formDefinitionService.updateSyncStatus(id, "synced");
            return success(result);
        } else {
            return error("表结构同步失败: " + String.join("; ", result.getErrors()));
        }
    }

    /**
     * 预览表结构
     */
    @GetMapping("/{id}/preview-table")
    public AjaxResult previewTable(@PathVariable Long id) {
        FormDefinitionVO vo = formDefinitionService.getById(id);
        if (vo == null) {
            return error("表单定义不存在，id=" + id);
        }
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(vo.getFormKey());
        TablePreviewVO preview = bizTableManager.previewTable(vo.getFormKey(), vo.getEngineType(), mappings);
        return success(preview);
    }

    /**
     * 查询所有可用表单定义（下拉选择用，仅 status=normal）
     */
    @GetMapping("/all")
    public AjaxResult listAll() {
        List<FormDefinitionSimpleVO> list = formDefinitionService.listAllNormal();
        return success(list);
    }

    /**
     * 切换表单定义状态（normal/disabled）
     */
    @PutMapping("/{id}/status")
    public AjaxResult updateStatus(@PathVariable Long id,
                                   @RequestParam String status) {
        try {
            formDefinitionService.updateStatus(id, status);
            return success();
        } catch (RuntimeException e) {
            String msg = e.getMessage();
            // 引用冲突时返回 409 Conflict
            if (msg != null && msg.contains("无法禁用")) {
                return AjaxResult.error(HttpStatus.CONFLICT, msg);
            }
            return error(msg);
        }
    }
}
