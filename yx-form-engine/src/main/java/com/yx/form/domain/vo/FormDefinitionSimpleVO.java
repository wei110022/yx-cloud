package com.yx.form.domain.vo;

/**
 * 表单定义简单列表项（下拉选择用）
 *
 * @author YX
 */
public class FormDefinitionSimpleVO {

    /** 主键 */
    private Long id;

    /** 表单名称 */
    private String name;

    /** 表单标识 */
    private String formKey;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFormKey() {
        return formKey;
    }

    public void setFormKey(String formKey) {
        this.formKey = formKey;
    }
}
