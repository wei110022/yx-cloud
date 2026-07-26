package com.yx.form.domain;

import java.util.Date;

/**
 * 表单字段映射实体类（对应 form_field_mapping 表）
 *
 * @author YX
 */
public class FormFieldMapping {

    /** 主键（雪花 ID） */
    private Long id;

    /** 表单定义 ID（最新版本的 ID） */
    private Long formDefinitionId;

    /** 表单标识 */
    private String formKey;

    /** 字段 ID（组件 JSON 中的 vModel） */
    private String fieldId;

    /** 字段名称（组件 JSON 中的 label） */
    private String fieldName;

    /** 字段类型（组件 JSON 中的 tag，如 el-input、el-select 等） */
    private String fieldType;

    /** 字段子类型（组件 JSON 中的 type，如 text、textarea、password 等） */
    private String fieldSubType;

    /** 物理表名 */
    private String tableName;

    /** 物理列名 */
    private String columnName;

    /** 物理列类型（VARCHAR(500)/DECIMAL(18,4) 等） */
    private String columnType;

    /** 是否废弃：false-否 true-是 */
    private Boolean deleted;

    /** 排序号 */
    private Integer sortOrder;

    /** 所属明细标识（主表字段为 NULL） */
    private String detailKey;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFormDefinitionId() {
        return formDefinitionId;
    }

    public void setFormDefinitionId(Long formDefinitionId) {
        this.formDefinitionId = formDefinitionId;
    }

    public String getFormKey() {
        return formKey;
    }

    public void setFormKey(String formKey) {
        this.formKey = formKey;
    }

    public String getFieldId() {
        return fieldId;
    }

    public void setFieldId(String fieldId) {
        this.fieldId = fieldId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getFieldType() {
        return fieldType;
    }

    public void setFieldType(String fieldType) {
        this.fieldType = fieldType;
    }

    public String getFieldSubType() {
        return fieldSubType;
    }

    public void setFieldSubType(String fieldSubType) {
        this.fieldSubType = fieldSubType;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getColumnType() {
        return columnType;
    }

    public void setColumnType(String columnType) {
        this.columnType = columnType;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getDetailKey() {
        return detailKey;
    }

    public void setDetailKey(String detailKey) {
        this.detailKey = detailKey;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
