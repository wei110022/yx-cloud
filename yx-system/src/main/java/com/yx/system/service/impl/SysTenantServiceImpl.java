package com.yx.system.service.impl;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yx.common.core.utils.StringUtils;
import com.yx.common.redis.service.RedisService;
import com.yx.system.domain.SysTenant;
import com.yx.system.domain.vo.TenantInitResult;
import com.yx.system.mapper.SysTenantMapper;
import com.yx.system.service.ISysTenantInitService;
import com.yx.system.service.ISysTenantService;

/**
 * 租户信息 服务实现
 *
 * @author YX
 */
@Service
public class SysTenantServiceImpl implements ISysTenantService
{
    /** 域名 -> 租户ID 缓存 key 前缀（供网关解析） */
    private static final String TENANT_DOMAIN_KEY = "tenant:domain:";

    /** 租户信息缓存 key 前缀（status/expireTime，供网关校验） */
    private static final String TENANT_INFO_KEY = "tenant:info:";

    @Autowired
    private SysTenantMapper tenantMapper;

    @Autowired
    private ISysTenantInitService tenantInitService;

    @Autowired
    private RedisService redisService;

    @Override
    public List<SysTenant> selectTenantList(SysTenant tenant)
    {
        return tenantMapper.selectTenantList(tenant);
    }

    @Override
    public SysTenant selectTenantById(Long tenantId)
    {
        return tenantMapper.selectTenantById(tenantId);
    }

    @Override
    public boolean checkDomainUnique(SysTenant tenant)
    {
        Long tenantId = tenant.getTenantId() == null ? -1L : tenant.getTenantId();
        SysTenant info = tenantMapper.checkDomainUnique(tenant.getDomain());
        if (StringUtils.isNotNull(info) && info.getTenantId().longValue() != tenantId.longValue())
        {
            return false;
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TenantInitResult insertTenant(SysTenant tenant)
    {
        if (StringUtils.isNull(tenant.getStatus()))
        {
            tenant.setStatus("0");
        }
        tenantMapper.insertTenant(tenant);
        // 新建成功后初始化基础数据（默认角色、菜单授权、初始管理员账号）
        TenantInitResult result = tenantInitService.initTenant(tenant.getTenantId());
        refreshTenantCache(tenant.getTenantId());
        return result;
    }

    @Override
    public int updateTenant(SysTenant tenant)
    {
        int rows = tenantMapper.updateTenant(tenant);
        refreshTenantCache(tenant.getTenantId());
        return rows;
    }

    @Override
    public int changeStatus(SysTenant tenant)
    {
        int rows = tenantMapper.updateTenant(tenant);
        refreshTenantCache(tenant.getTenantId());
        return rows;
    }

    /**
     * 刷新租户在 Redis 的缓存（域名映射 + 状态/有效期），供网关解析与校验使用。
     */
    private void refreshTenantCache(Long tenantId)
    {
        if (tenantId == null)
        {
            return;
        }
        SysTenant tenant = tenantMapper.selectTenantById(tenantId);
        if (tenant == null)
        {
            return;
        }
        if (StringUtils.isNotEmpty(tenant.getDomain()))
        {
            redisService.setCacheObject(TENANT_DOMAIN_KEY + tenant.getDomain(), String.valueOf(tenantId));
        }
        Map<String, Object> info = new HashMap<>(4);
        info.put("status", tenant.getStatus());
        Date expireTime = tenant.getExpireTime();
        info.put("expireTime", expireTime == null ? 0L : expireTime.getTime());
        redisService.setCacheMap(TENANT_INFO_KEY + tenantId, info);
    }
}
