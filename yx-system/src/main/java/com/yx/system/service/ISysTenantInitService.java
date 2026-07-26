package com.yx.system.service;

import com.yx.system.domain.vo.TenantInitResult;

/**
 * 租户初始化 服务层
 *
 * @author YX
 */
public interface ISysTenantInitService
{
    /**
     * 为新租户初始化基础数据（默认角色、菜单授权、初始管理员账号）。
     *
     * @param tenantId 新租户ID
     * @return 初始化结果（初始管理员账号/密码）
     */
    public TenantInitResult initTenant(Long tenantId);
}
