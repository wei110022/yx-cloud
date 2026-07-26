package com.yx.flowable.design.common.utils;

/**
 * 字符串工具类
 * 
 * @author YX
 */
public class StringUtils
{
    /**
     * 判断对象是否为非空
     * 
     * @param o 对象
     * @return 结果
     */
    public static boolean isNotNull(Object o)
    {
        return o != null;
    }

    /**
     * 判断对象是否为空
     * 
     * @param o 对象
     * @return 结果
     */
    public static boolean isNull(Object o)
    {
        return o == null;
    }

    /**
     * 判断字符串是否为非空
     * 
     * @param str 字符串
     * @return 结果
     */
    public static boolean isNotEmpty(String str)
    {
        return str != null && !str.isEmpty();
    }

    /**
     * 判断字符串是否为空
     * 
     * @param str 字符串
     * @return 结果
     */
    public static boolean isEmpty(String str)
    {
        return str == null || str.isEmpty();
    }
}
