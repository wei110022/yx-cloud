package com.yx.flowable.design.service;

import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;
import com.yx.flowable.design.domain.ModelSaveRequest;

/**
 * 流程模型 Service 接口
 *
 * @author Yx
 */
public interface IFlowableModelService
{
    /** 查询模型列表 */
    List<Map<String, Object>> listModels(String name, String key, Long categoryId);

    /** 保存模型（创建或更新） */
    String saveModel(ModelSaveRequest request);

    /** 删除模型 */
    void deleteModel(String modelId);

    /** 导入 BPMN XML 为模型 */
    String importModel(MultipartFile file);

    /** 导出模型为 BPMN XML 字节数组 */
    byte[] exportModel(String modelId);

    /** 新建模型并保存 BPMN XML（自研设计器） */
    String saveModelXml(String name, String key, String description, String xml, Long categoryId);

    /** 更新模型的 BPMN XML（自研设计器） */
    void updateModelXml(String modelId, String xml);

    /** 获取模型的 BPMN XML（自研设计器编辑时回显） */
    String getModelXml(String modelId);
}
