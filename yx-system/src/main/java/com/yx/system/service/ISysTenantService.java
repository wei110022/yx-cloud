package com.yx.system.service;

import java.util.List;
import com.yx.system.domain.SysTenant;
import com.yx.system.domain.vo.TenantInitResult;

/**
 * 租户信息 服务层
 *
 * @author YX
 */
public interface ISysTenantService
{
    /**
     * 查询租户信息集合
     *
     * @param tenant 租户信息
     * @return 租户集合
     */
    public List<SysTenant> selectTenantList(SysTenant tenant);

    /**
     * 通过租户ID查询租户信息
     *
     * @param tenantId 租户ID
     * @return 租户信息
     */
    public SysTenant selectTenantById(Long tenantId);

    /**
     * 校验域名是否唯一
     *
     * @param tenant 租户信息
     * @return 结果
     */
    public boolean checkDomainUnique(SysTenant tenant);

    /**
     * 新增租户并初始化基础数据
     *
     * @param tenant 租户信息
     * @return 初始化结果（初始管理员账号）
     */
    public TenantInitResult insertTenant(SysTenant tenant);

    /**
     * 修改租户信息
     *
     * @param tenant 租户信息
     * @return 结果
     */
    public int updateTenant(SysTenant tenant);

    /**
     * 修改租户状态
     *
     * @param tenant 租户信息
     * @return 结果
     */
    public int changeStatus(SysTenant tenant);
}
