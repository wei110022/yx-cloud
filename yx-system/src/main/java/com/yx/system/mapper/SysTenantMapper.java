package com.yx.system.mapper;

import java.util.List;
import com.yx.system.domain.SysTenant;

/**
 * 租户信息 数据层
 *
 * @author YX
 */
public interface SysTenantMapper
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
     * 通过域名查询租户信息
     *
     * @param domain 绑定域名
     * @return 租户信息
     */
    public SysTenant selectTenantByDomain(String domain);

    /**
     * 校验域名是否唯一
     *
     * @param domain 绑定域名
     * @return 租户信息
     */
    public SysTenant checkDomainUnique(String domain);

    /**
     * 查询默认菜单ID列表（排除租户管理菜单，用于新租户初始化授权）
     *
     * @return 菜单ID列表
     */
    public List<Long> selectDefaultMenuIds();

    /**
     * 新增租户信息
     *
     * @param tenant 租户信息
     * @return 结果
     */
    public int insertTenant(SysTenant tenant);

    /**
     * 修改租户信息
     *
     * @param tenant 租户信息
     * @return 结果
     */
    public int updateTenant(SysTenant tenant);
}
