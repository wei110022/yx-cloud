package com.yx.flowable.domain.enums;

/**
 * 流程跳转类型枚举
 *
 * @author YX
 */
public enum JumpTypeEnum
{
    /** 退回上一步 */
    REJECT_PREV("0"),
    /** 退回发起人 */
    REJECT_START("1"),
    /** 退回到指定节点 */
    REJECT_TO("2");

    private final String code;

    JumpTypeEnum(String code)
    {
        this.code = code;
    }

    public String getCode()
    {
        return code;
    }
}
