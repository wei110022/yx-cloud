package com.yx.flowable.common.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.yx.flowable.common.constant.HttpStatus;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.common.web.page.TableDataInfo;

/**
 * web 层通用数据处理
 * 
 * @author YX
 */
public class BaseController
{
    protected final Logger logger = LoggerFactory.getLogger(this.getClass());

    /**
     * 从网关写入的 header 中获取当前用户名（username）
     */
    protected String getCurrentUsername()
    {
        return getHeaderValue("username");
    }

    /**
     * 从网关写入的 header 中获取当前用户 ID
     */
    protected String getCurrentUserId()
    {
        return getHeaderValue("user_id");
    }

    /**
     * 从网关写入的 header 中获取当前用户部门 ID
     */
    protected String getCurrentDeptId()
    {
        return getHeaderValue("dept_id");
    }

    /**
     * 从网关写入的 header 中获取当前用户部门名称
     */
    protected String getCurrentDeptName()
    {
        try
        {
            String value = getHeaderValue("dept_name");
            if (value != null && !value.isEmpty())
            {
                return java.net.URLDecoder.decode(value, "UTF-8");
            }
            return value;
        }
        catch (Exception e)
        {
            return getHeaderValue("dept_name");
        }
    }

    private String getHeaderValue(String headerName)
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

    /**
     * 响应请求分页数据
     */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    protected TableDataInfo getDataTable(java.util.List<?> list)
    {
        TableDataInfo rspData = new TableDataInfo();
        rspData.setCode(HttpStatus.SUCCESS);
        rspData.setRows(list);
        rspData.setMsg("查询成功");
        rspData.setTotal(list.size());
        return rspData;
    }

    /**
     * 返回成功
     */
    public AjaxResult success()
    {
        return AjaxResult.success();
    }

    /**
     * 返回成功消息
     */
    public AjaxResult success(String message)
    {
        return AjaxResult.success(message);
    }

    /**
     * 返回成功消息
     */
    public AjaxResult success(Object data)
    {
        return AjaxResult.success(data);
    }

    /**
     * 返回失败消息
     */
    public AjaxResult error()
    {
        return AjaxResult.error();
    }

    /**
     * 返回失败消息
     */
    public AjaxResult error(String message)
    {
        return AjaxResult.error(message);
    }

    /**
     * 返回警告消息
     */
    public AjaxResult warn(String message)
    {
        return AjaxResult.warn(message);
    }

    /**
     * 响应返回结果
     * 
     * @param rows 影响行数
     * @return 操作结果
     */
    protected AjaxResult toAjax(int rows)
    {
        return rows > 0 ? AjaxResult.success() : AjaxResult.error();
    }

    /**
     * 响应返回结果
     * 
     * @param result 结果
     * @return 操作结果
     */
    protected AjaxResult toAjax(boolean result)
    {
        return result ? success() : error();
    }
}
