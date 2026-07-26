package com.yx.flowable.design.domain;

/**
 * 流程模型保存请求 DTO
 * 
 * @author YX
 */
public class ModelSaveRequest
{
    /** 模型 ID（更新时传入） */
    private String id;
    
    /** 模型名称 */
    private String name;
    
    /** 模型 Key */
    private String key;
    
    /** 描述 */
    private String description;
    
    /** BPMN 模型 JSON */
    private String editorJson;

    /** 分类 ID（可选） */
    private Long categoryId;

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getKey()
    {
        return key;
    }

    public void setKey(String key)
    {
        this.key = key;
    }

    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public String getEditorJson()
    {
        return editorJson;
    }

    public void setEditorJson(String editorJson)
    {
        this.editorJson = editorJson;
    }

    public Long getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(Long categoryId)
    {
        this.categoryId = categoryId;
    }
}
