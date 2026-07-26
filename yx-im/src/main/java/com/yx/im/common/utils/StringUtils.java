package com.yx.im.common.utils;

/**
 * 字符串工具类
 *
 * @author Yx
 */
public class StringUtils extends org.apache.commons.lang3.StringUtils
{
    public static boolean isNull(Object object)
    {
        return object == null;
    }

    public static boolean isNotNull(Object object)
    {
        return !isNull(object);
    }
}
