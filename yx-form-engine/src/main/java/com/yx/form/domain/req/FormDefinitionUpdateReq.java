package com.yx.form.domain.req;

/**
 * 更新表单定义请求
 *
 * @author YX
 */
public class FormDefinitionUpdateReq {

    /** 表单名称 */
    private String name;

    /** JSON Schema 内容 */
    private String formJson;

    /** 存储引擎：table / json */
    private String engineType;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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
