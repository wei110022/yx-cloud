package com.yx.im.common.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.yx.im.common.constant.HeaderConstants;
import com.yx.im.common.web.domain.AjaxResult;

/**
 * Web层通用数据处理（身份信息从请求头读取，不用 ThreadLocal）
 *
 * @author Yx
 */
public class BaseController
{
    protected final Logger logger = LoggerFactory.getLogger(this.getClass());

    /**
     * 从网关写入的 header 中获取当前用户ID
     */
    protected Long getCurrentUserId()
    {
        String value = getHeaderValue(HeaderConstants.USER_ID);
        if (value != null)
        {
            try
            {
                return Long.parseLong(value);
            }
            catch (NumberFormatException e)
            {
                logger.warn("解析 user_id 失败: {}", value);
            }
        }
        return null;
    }

    /**
     * 从网关写入的 header 中获取当前用户名
     */
    protected String getCurrentUsername()
    {
        return getHeaderValue(HeaderConstants.USERNAME);
    }

    /**
     * 从网关写入的 header 中获取当前租户ID
     */
    protected Long getCurrentTenantId()
    {
        String value = getHeaderValue(HeaderConstants.TENANT_ID);
        if (value != null)
        {
            try
            {
                return Long.parseLong(value);
            }
            catch (NumberFormatException e)
            {
                logger.warn("解析 X-Tenant-Id 失败: {}", value);
            }
        }
        return 0L;
    }

    /**
     * 从网关写入的 header 中获取当前部门ID
     */
    protected Long getCurrentDeptId()
    {
        String value = getHeaderValue(HeaderConstants.DEPT_ID);
        if (value != null)
        {
            try
            {
                return Long.parseLong(value);
            }
            catch (NumberFormatException e)
            {
                logger.warn("解析 dept_id 失败: {}", value);
            }
        }
        return null;
    }

    /**
     * 从网关写入的 header 中获取当前部门名称
     */
    protected String getCurrentDeptName()
    {
        return getHeaderValue(HeaderConstants.DEPT_NAME);
    }

    /**
     * 从请求头中获取指定值
     */
    protected String getHeaderValue(String headerName)
    {
        try
        {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null)
            {
                HttpServletRequest request = attrs.getRequest();
                String value = request.getHeader(headerName);
                return (value != null && !value.isEmpty()) ? value : null;
            }
        }
        catch (Exception e)
        {
            logger.warn("获取 header [{}] 失败: {}", headerName, e.getMessage());
        }
        return null;
    }

    public AjaxResult success()
    {
        return AjaxResult.success();
    }

    public AjaxResult success(Object data)
    {
        return AjaxResult.success(data);
    }

    public AjaxResult success(String message)
    {
        return AjaxResult.success(message);
    }

    public AjaxResult error()
    {
        return AjaxResult.error();
    }

    public AjaxResult error(String message)
    {
        return AjaxResult.error(message);
    }

    protected AjaxResult toAjax(boolean result)
    {
        return result ? success() : error();
    }
}
