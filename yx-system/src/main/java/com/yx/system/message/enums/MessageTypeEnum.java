package com.yx.system.message.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 消息类型枚举
 *
 * @author YX
 */
public enum MessageTypeEnum
{
    /** 待办到达 */
    TODO_ARRIVED("todo_arrived", "待办到达"),

    /** 被退回 */
    REJECTED("rejected", "被退回"),

    /** 审批通过 */
    APPROVED("approved", "审批通过"),

    /** 被抄送 */
    CC_RECEIVED("cc_received", "被抄送"),

    /** 被催办 */
    URGED("urged", "被催办"),

    /** 流程结束 */
    PROCESS_ENDED("process_ended", "流程结束"),

    /** 系统公告 */
    SYSTEM_NOTICE("system_notice", "系统公告");

    /** code → 枚举值 缓存 */
    private static final Map<String, MessageTypeEnum> CODE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MessageTypeEnum::getCode, e -> e));

    /** 消息类型编码 */
    private final String code;

    /** 消息类型标签 */
    private final String label;

    MessageTypeEnum(String code, String label)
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

    /**
     * 根据 code 获取枚举值
     *
     * @param code 消息类型编码
     * @return 对应的枚举值，未匹配返回 null
     */
    public static MessageTypeEnum getByCode(String code)
    {
        if (code == null)
        {
            return null;
        }
        return CODE_MAP.get(code);
    }
}
