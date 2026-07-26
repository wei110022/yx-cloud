package com.yx.form.service;

import com.yx.form.domain.FormFieldMapping;
import com.yx.form.domain.vo.FormFieldMappingVO;

import java.util.List;

/**
 * 表单字段映射 Service 接口
 *
 * @author YX
 */
public interface FieldMappingService {

    /**
     * 同步字段映射：解析 formJson，自动生成/更新 Form_Field_Mapping 记录
     *
     * @param formDefinitionId 表单定义 ID（最新版本）
     * @param formKey          表单标识
     * @param formJson         JSON Schema 内容（包含 drawingList 和 formConf）
     */
    void syncMappings(Long formDefinitionId, String formKey, String formJson);

    /**
     * 查询未废弃的字段映射列表
     *
     * @param formDefinitionId 表单定义 ID
     * @return 字段映射 VO 列表
     */
    List<FormFieldMappingVO> listByFormDefinitionId(Long formDefinitionId);

    /**
     * 根据 formKey 查询未废弃的字段映射列表
     *
     * @param formKey 表单标识
     * @return 字段映射实体列表
     */
    List<FormFieldMapping> listByFormKey(String formKey);
}
