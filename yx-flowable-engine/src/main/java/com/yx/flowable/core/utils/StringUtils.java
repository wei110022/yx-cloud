package com.yx.flowable.core.utils;

/**
 * 字符串工具类
 * 
 * @author YX
 */
public class StringUtils
{
    /**
     * 判断对象是否为null
     * 
     * @param object 对象
     * @return true：是null false：不是null
     */
    public static boolean isNull(Object object)
    {
        return object == null;
    }

    /**
     * 判断对象是否不为null
     * 
     * @param object 对象
     * @return true：不是null false：是null
     */
    public static boolean isNotNull(Object object)
    {
        return !isNull(object);
    }
}
