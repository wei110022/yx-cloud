package com.yx.flowable.domain.enums;

/**
 * 审批状态枚举（卡片展示用）
 *
 * @author YX
 */
public enum ApprovalStatusEnum
{
    /** 审批中 */
    IN_PROGRESS("审批中"),
    /** 已完成 */
    COMPLETED("已完成"),
    /** 草稿 */
    DRAFT("草稿"),
    /** 已结束 */
    ENDED("已结束"),
    /** 已挂起 */
    SUSPENDED("已挂起");

    private final String label;

    ApprovalStatusEnum(String label)
    {
        this.label = label;
    }

    public String getLabel()
    {
        return label;
    }
}
