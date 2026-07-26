package com.yx.flowable.constants;

/**
 * Flowable 模块通用常量
 *
 * @author YX
 */
public final class FlowableConstants
{
    private FlowableConstants() {}

    /** 日期时间格式 */
    public static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /** 日期格式 */
    public static final String DATE_PATTERN = "yyyy-MM-dd";

    /** 查询成功消息 */
    public static final String MSG_QUERY_SUCCESS = "查询成功";

    /** 流程变量：提交人 */
    public static final String VAR_SUBMIT_USER = "_submitUser";

    /** 一天的毫秒数 */
    public static final long ONE_DAY_MILLIS = 86400000L;
}
