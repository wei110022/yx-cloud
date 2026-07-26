package com.yx.common.tenant;

import java.util.concurrent.Callable;
import com.yx.common.core.constant.TenantConstants;
import com.yx.common.core.context.SecurityContextHolder;

/**
 * 租户上下文辅助工具。
 * <p>
 * 提供在异步线程、flowable 监听器/Job、消息消费等脱离原请求线程的场景中，
 * 显式设置/传递租户上下文的能力。
 *
 * @author YX
 */
public class TenantHelper
{
    /**
     * 获取当前租户ID
     */
    public static Long getTenantId()
    {
        return SecurityContextHolder.getTenantId();
    }

    /**
     * 设置当前线程租户ID
     */
    public static void setTenantId(Long tenantId)
    {
        SecurityContextHolder.setTenantId(tenantId == null ? null : String.valueOf(tenantId));
    }

    /**
     * 是否为超级管理员租户（平台级，跳过隔离）
     */
    public static boolean isSuperTenant()
    {
        Long tenantId = getTenantId();
        return tenantId != null && TenantConstants.SUPER_TENANT_ID.equals(tenantId);
    }

    /**
     * 在指定租户上下文中执行（执行后恢复原租户），适用于异步/Job/监听器场景。
     *
     * @param tenantId 目标租户ID
     * @param runnable 任务
     */
    public static void runWithTenant(Long tenantId, Runnable runnable)
    {
        Long origin = getTenantId();
        try
        {
            setTenantId(tenantId);
            runnable.run();
        }
        finally
        {
            restore(origin);
        }
    }

    /**
     * 在指定租户上下文中执行并返回结果（执行后恢复原租户）。
     *
     * @param tenantId 目标租户ID
     * @param callable 任务
     * @return 结果
     */
    public static <T> T callWithTenant(Long tenantId, Callable<T> callable) throws Exception
    {
        Long origin = getTenantId();
        try
        {
            setTenantId(tenantId);
            return callable.call();
        }
        finally
        {
            restore(origin);
        }
    }

    private static void restore(Long origin)
    {
        if (origin == null)
        {
            SecurityContextHolder.set(com.yx.common.core.constant.SecurityConstants.DETAILS_TENANT_ID, null);
        }
        else
        {
            setTenantId(origin);
        }
    }
}
