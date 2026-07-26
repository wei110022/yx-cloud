package com.yx.flowable.design.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletResponse;

import com.yx.flowable.design.service.IFlowableModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.yx.flowable.design.common.utils.StringUtils;
import com.yx.flowable.design.common.web.controller.BaseController;
import com.yx.flowable.design.common.web.domain.AjaxResult;
import com.yx.flowable.design.common.web.page.TableDataInfo;
import com.yx.flowable.design.domain.ModelSaveRequest;

/**
 * 流程模型 Controller
 * 
 * @author YX
 */
@RestController
@RequestMapping("/model")
public class ModelController extends BaseController
{
    @Autowired
    private IFlowableModelService flowableModelService;

    /**
     * 查询模型列表
     */
    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String name,
                              @RequestParam(required = false) String key,
                              @RequestParam(required = false) Long categoryId,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "10") Integer pageSize)
    {
        try
        {
            List<Map<String, Object>> models = flowableModelService.listModels(name, key, categoryId);
            
            // 简单分页
            int total = models.size();
            int fromIndex = (pageNum - 1) * pageSize;
            int toIndex = Math.min(fromIndex + pageSize, total);
            
            if (fromIndex >= total)
            {
                return getDataTable(java.util.Collections.emptyList());
            }
            
            List<Map<String, Object>> pageData = models.subList(fromIndex, toIndex);
            TableDataInfo result = getDataTable(pageData);
            result.setTotal(total);
            return result;
        }
        catch (Exception e)
        {
            logger.error("查询模型列表失败", e);
            return getDataTable(java.util.Collections.emptyList());
        }
    }

    /**
     * 保存模型
     */
    @PostMapping("/save")
    public AjaxResult save(@RequestBody ModelSaveRequest request)
    {
        try
        {
            // 参数校验
            if (StringUtils.isEmpty(request.getName()))
            {
                return AjaxResult.error("模型名称不能为空");
            }
            if (StringUtils.isEmpty(request.getKey()))
            {
                return AjaxResult.error("模型 Key 不能为空");
            }

            String modelId = flowableModelService.saveModel(request);
            return AjaxResult.success("保存成功", modelId);
        }
        catch (Exception e)
        {
            logger.error("保存模型失败", e);
            return AjaxResult.error("保存失败：" + e.getMessage());
        }
    }

    /**
     * 删除模型
     */
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable String id)
    {
        try
        {
            flowableModelService.deleteModel(id);
            return AjaxResult.success("删除成功");
        }
        catch (Exception e)
        {
            logger.error("删除模型失败", e);
            return AjaxResult.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 导入 BPMN XML 文件
     */
    @PostMapping("/import")
    public AjaxResult importModel(@RequestParam("file") MultipartFile file)
    {
        try
        {
            if (file == null || file.isEmpty())
            {
                return AjaxResult.error("上传文件为空");
            }

            String modelId = flowableModelService.importModel(file);
            return AjaxResult.success("导入成功", modelId);
        }
        catch (Exception e)
        {
            logger.error("导入模型失败", e);
            return AjaxResult.error("导入失败：" + e.getMessage());
        }
    }

    /**
     * 导出模型为 BPMN XML 文件
     */
    @GetMapping("/{id}/export")
    public void export(@PathVariable String id, HttpServletResponse response)
    {
        try
        {
            byte[] bpmnBytes = flowableModelService.exportModel(id);
            
            // 设置响应头
            response.setContentType("application/xml");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentLength(bpmnBytes.length);
            response.setHeader("Content-Disposition", "attachment; filename=\"process_" + id + ".bpmn20.xml\"");
            
            // 写入响应
            response.getOutputStream().write(bpmnBytes);
            response.getOutputStream().flush();
        }
        catch (Exception e)
        {
            logger.error("导出模型失败", e);
            try
            {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "导出失败：" + e.getMessage());
            }
            catch (Exception ex)
            {
                logger.error("发送错误响应失败", ex);
            }
        }
    }

    // ===== bpmn-js 自研设计器专用接口 =====

    /**
     * 新建模型并保存 BPMN XML（自研设计器）
     */
    @PostMapping("/save-xml")
    public AjaxResult saveXml(@RequestBody java.util.Map<String, String> body)
    {
        try
        {
            String name = body.get("name");
            String key = body.get("key");
            String description = body.getOrDefault("description", "");
            String xmlBase64 = body.get("xml");
            Long categoryId = null;
            if (body.containsKey("categoryId") && body.get("categoryId") != null) {
                categoryId = Long.parseLong(body.get("categoryId"));
            }
            if (StringUtils.isEmpty(name)) return AjaxResult.error("模型名称不能为空");
            if (StringUtils.isEmpty(key)) return AjaxResult.error("模型 Key 不能为空");
            if (StringUtils.isEmpty(xmlBase64)) return AjaxResult.error("BPMN XML 不能为空");
            // base64 解码
            String xml = new String(java.util.Base64.getDecoder().decode(xmlBase64), java.nio.charset.StandardCharsets.UTF_8);
            String modelId = flowableModelService.saveModelXml(name, key, description, xml, categoryId);
            return AjaxResult.success("保存成功", modelId);
        }
        catch (Exception e)
        {
            logger.error("保存模型 XML 失败", e);
            return AjaxResult.error("保存失败：" + e.getMessage());
        }
    }

    /**
     * 更新模型的 BPMN XML（自研设计器）
     */
    @PutMapping("/{id}/save-xml")
    public AjaxResult updateXml(@PathVariable String id, @RequestBody java.util.Map<String, String> body)
    {
        try
        {
            String xmlBase64 = body.get("xml");
            if (StringUtils.isEmpty(xmlBase64)) return AjaxResult.error("BPMN XML 不能为空");
            // 前端 base64 编码，后端解码（避免 SQL 注入过滤器截断 XML）
            String xml = new String(java.util.Base64.getDecoder().decode(xmlBase64), java.nio.charset.StandardCharsets.UTF_8);
            flowableModelService.updateModelXml(id, xml);
            return AjaxResult.success("更新成功");
        }
        catch (Exception e)
        {
            logger.error("更新模型 XML 失败", e);
            return AjaxResult.error("更新失败：" + e.getMessage());
        }
    }

    /**
     * 获取模型的 BPMN XML（自研设计器编辑时回显）
     */
    @GetMapping("/{id}/xml")
    public AjaxResult getXml(@PathVariable String id)
    {
        try
        {
            String xml = flowableModelService.getModelXml(id);
            return AjaxResult.success(xml);
        }
        catch (Exception e)
        {
            logger.error("获取模型 XML 失败", e);
            return AjaxResult.error("获取失败：" + e.getMessage());
        }
    }
}
