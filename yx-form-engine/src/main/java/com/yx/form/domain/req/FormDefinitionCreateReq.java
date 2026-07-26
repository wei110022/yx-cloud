package com.yx.form.domain.req;

/**
 * 创建表单定义请求
 *
 * @author YX
 */
public class FormDefinitionCreateReq {

    /** 表单名称 */
    private String name;

    /** 表单标识（唯一） */
    private String formKey;

    /** JSON Schema 内容 */
    private String formJson;

    /** 存储引擎：table / json，默认 table */
    private String engineType = "table";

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

    public String getFormJson() {
        return formJson;
    }

    public void setFormJson(String formJson) {
        this.formJson = formJson;
    }

    public String getEngineType() {
        return engineType;
    }

    public void setEngineType(String engineType) {
        this.engineType = engineType;
    }
}
