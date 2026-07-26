package com.yx.flowable.domain.enums;

/**
 * 审批分类类型枚举
 *
 * @author YX
 */
public enum CategoryTypeEnum
{
    TODO("todo", "待办"),
    DONE("done", "已办"),
    CC("cc", "抄送我的"),
    MY_STARTED("myStarted", "我发起的"),
    MY_DRAFT("myDraft", "我的草稿");

    private final String code;
    private final String label;

    CategoryTypeEnum(String code, String label)
    {
        this.code = code;
        this.label = label;
    }

    public String getCode()
    {
        return code;
    }

    public String getLabel()
    {
        return label;
    }
}
