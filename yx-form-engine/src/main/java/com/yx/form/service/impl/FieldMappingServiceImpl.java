package com.yx.form.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.yx.form.common.utils.SnowflakeIdGenerator;
import com.yx.form.domain.FormFieldMapping;
import com.yx.form.domain.vo.FormFieldMappingVO;
import com.yx.form.mapper.FormFieldMappingMapper;
import com.yx.form.service.FieldMappingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 表单字段映射 Service 实现
 *
 * @author YX
 */
@Service
public class FieldMappingServiceImpl implements FieldMappingService {

    private static final Logger log = LoggerFactory.getLogger(FieldMappingServiceImpl.class);

    @Autowired
    private FormFieldMappingMapper formFieldMappingMapper;

    @Override
    public void syncMappings(Long formDefinitionId, String formKey, String formJson) {
        // 1. 解析 formJson 提取字段列表
        List<FieldInfo> parsedFields = parseFormJson(formJson, formKey);

        // 2. 查询该 formKey 下所有已有映射（含已删除的）
        List<FormFieldMapping> existingMappings = formFieldMappingMapper.selectAllByFormKey(formKey);

        // 按 fieldId + detailKey 建立索引（用于快速查找）
        Map<String, FormFieldMapping> existingMap = new HashMap<>();
        for (FormFieldMapping m : existingMappings) {
            String key = buildFieldKey(m.getFieldId(), m.getDetailKey());
            existingMap.put(key, m);
        }

        // 3. 构建当前 formJson 中的字段 key 集合
        Set<String> currentFieldKeys = new HashSet<>();
        for (FieldInfo fi : parsedFields) {
            currentFieldKeys.add(buildFieldKey(fi.fieldId, fi.detailKey));
        }

        // 4. 处理新增和类型变更
        List<FormFieldMapping> toInsert = new ArrayList<>();
        int sortOrder = 0;
        for (FieldInfo fi : parsedFields) {
            String key = buildFieldKey(fi.fieldId, fi.detailKey);
            FormFieldMapping existing = existingMap.get(key);

            if (existing == null) {
                // 新增字段
                FormFieldMapping mapping = new FormFieldMapping();
                mapping.setId(SnowflakeIdGenerator.nextId());
                mapping.setFormDefinitionId(formDefinitionId);
                mapping.setFormKey(formKey);
                mapping.setFieldId(fi.fieldId);
                mapping.setFieldName(fi.fieldName);
                mapping.setFieldType(fi.fieldType);
                mapping.setFieldSubType(fi.fieldSubType);
                mapping.setTableName(fi.tableName);
                mapping.setColumnName(camelToSnake(fi.fieldId));
                mapping.setColumnType(resolveColumnType(fi.fieldType, fi.fieldSubType));
                mapping.setDeleted(false);
                mapping.setSortOrder(sortOrder);
                mapping.setDetailKey(fi.detailKey);
                Date now = new Date();
                mapping.setCreateTime(now);
                mapping.setUpdateTime(now);
                toInsert.add(mapping);
            } else {
                // 已存在：检查是否需要恢复（之前被删除的字段重新出现）
                if (existing.getDeleted() != null && existing.getDeleted()) {
                    formFieldMappingMapper.updateDeleted(existing.getId(), false);
                }
                // 检查类型是否变更
                boolean typeChanged = !Objects.equals(existing.getFieldType(), fi.fieldType)
                        || !Objects.equals(existing.getFieldSubType(), fi.fieldSubType);
                if (typeChanged) {
                    String newColumnType = resolveColumnType(fi.fieldType, fi.fieldSubType);
                    formFieldMappingMapper.updateFieldType(existing.getId(), fi.fieldType, fi.fieldSubType, newColumnType);
                }
            }
            sortOrder++;
        }

        // 5. 处理删除的字段（标记 deleted=true）
        for (Map.Entry<String, FormFieldMapping> entry : existingMap.entrySet()) {
            if (!currentFieldKeys.contains(entry.getKey())) {
                FormFieldMapping m = entry.getValue();
                if (m.getDeleted() == null || !m.getDeleted()) {
                    formFieldMappingMapper.updateDeleted(m.getId(), true);
                }
            }
        }

        // 6. 批量插入新增映射
        if (!toInsert.isEmpty()) {
            formFieldMappingMapper.batchInsert(toInsert);
        }
    }

    @Override
    public List<FormFieldMappingVO> listByFormDefinitionId(Long formDefinitionId) {
        List<FormFieldMapping> mappings = formFieldMappingMapper.selectByFormDefinitionId(formDefinitionId);
        return mappings.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<FormFieldMapping> listByFormKey(String formKey) {
        return formFieldMappingMapper.selectNonDeletedByFormKey(formKey);
    }

    /**
     * 解析 formJson，提取所有字段信息
     */
    private List<FieldInfo> parseFormJson(String formJson, String formKey) {
        List<FieldInfo> fields = new ArrayList<>();
        JSONObject root = JSON.parseObject(formJson);
        JSONArray drawingList = root.getJSONArray("drawingList");
        if (drawingList == null) {
            return fields;
        }

        String mainTableName = "form_biz_" + formKey;

        for (int i = 0; i < drawingList.size(); i++) {
            JSONObject item = drawingList.getJSONObject(i);
            String layout = item.getString("layout");

            if ("colFormItem".equals(layout)) {
                // 主表字段
                FieldInfo fi = extractFieldInfo(item);
                fi.tableName = mainTableName;
                fi.detailKey = null;
                fields.add(fi);
            } else if ("rowFormItem".equals(layout)) {
                String type = item.getString("type");
                if ("detail".equals(type)) {
                    // 明细表字段
                    String detailKey = item.getString("detailKey");
                    String detailTableName = "form_biz_" + formKey + "_detail_" + detailKey;
                    JSONArray children = item.getJSONArray("children");
                    if (children != null) {
                        for (int j = 0; j < children.size(); j++) {
                            JSONObject child = children.getJSONObject(j);
                            FieldInfo fi = extractFieldInfo(child);
                            fi.tableName = detailTableName;
                            fi.detailKey = detailKey;
                            fields.add(fi);
                        }
                    }
                }
            }
        }
        return fields;
    }

    /**
     * 从组件 JSON 中提取字段信息
     */
    private FieldInfo extractFieldInfo(JSONObject item) {
        FieldInfo fi = new FieldInfo();
        fi.fieldId = item.getString("vModel");
        fi.fieldName = item.getString("label");
        fi.fieldType = item.getString("tag");
        fi.fieldSubType = item.getString("type");
        return fi;
    }

    /**
     * camelCase 转 snake_case
     * 例如：leaveType → leave_type, startDate → start_date, amount → amount
     */
    public static String camelToSnake(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) {
            return camelCase;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camelCase.length(); i++) {
            char c = camelCase.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    sb.append('_');
                }
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 根据组件 tag + subType 映射到数据库列类型
     */
    public static String resolveColumnType(String tag, String subType) {
        if (tag == null) {
            return "VARCHAR(500)";
        }
        switch (tag) {
            case "el-input":
                if ("textarea".equals(subType)) {
                    return "TEXT";
                }
                // text, password, 或无 subType 默认
                return "VARCHAR(500)";
            case "el-input-number":
                return "DECIMAL(18,4)";
            case "el-select":
                return "VARCHAR(200)";
            case "el-cascader":
                return "VARCHAR(500)";
            case "el-radio-group":
                return "VARCHAR(200)";
            case "el-checkbox-group":
                return "VARCHAR(1000)";
            case "el-switch":
                return "TINYINT(1)";
            case "el-slider":
                return "INT";
            case "el-time-picker":
                return "VARCHAR(50)";
            case "el-date-picker":
                if ("daterange".equals(subType)) {
                    return "VARCHAR(100)";
                }
                return "DATETIME";
            case "el-rate":
                return "DECIMAL(3,1)";
            case "el-color-picker":
                return "VARCHAR(20)";
            case "el-upload":
                return "TEXT";
            default:
                return "VARCHAR(500)";
        }
    }

    /**
     * 构建字段唯一 key（fieldId + detailKey 组合）
     */
    private String buildFieldKey(String fieldId, String detailKey) {
        return (detailKey != null ? detailKey + ":" : "") + fieldId;
    }

    /**
     * 实体转 VO
     */
    private FormFieldMappingVO convertToVO(FormFieldMapping entity) {
        FormFieldMappingVO vo = new FormFieldMappingVO();
        vo.setId(entity.getId());
        vo.setFormDefinitionId(entity.getFormDefinitionId());
        vo.setFormKey(entity.getFormKey());
        vo.setFieldId(entity.getFieldId());
        vo.setFieldName(entity.getFieldName());
        vo.setFieldType(entity.getFieldType());
        vo.setFieldSubType(entity.getFieldSubType());
        vo.setTableName(entity.getTableName());
        vo.setColumnName(entity.getColumnName());
        vo.setColumnType(entity.getColumnType());
        vo.setDeleted(entity.getDeleted());
        vo.setSortOrder(entity.getSortOrder());
        vo.setDetailKey(entity.getDetailKey());
        return vo;
    }

    /**
     * 内部字段信息 DTO
     */
    private static class FieldInfo {
        String fieldId;
        String fieldName;
        String fieldType;
        String fieldSubType;
        String tableName;
        String detailKey;
    }
}
