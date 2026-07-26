package com.yx.common.tenant.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 多租户配置属性
 *
 * @author YX
 */
@ConfigurationProperties(prefix = "yx.tenant")
public class TenantProperties
{
    /**
     * 是否开启多租户隔离
     */
    private Boolean enable = Boolean.FALSE;

    /**
     * 需要进行租户隔离的业务表白名单（仅改写清单内的表，其余一律放行）
     */
    private List<String> tenantTables = new ArrayList<>();

    /**
     * 忽略租户隔离的表（平台级公共表），优先级高于白名单
     */
    private List<String> ignoreTables = new ArrayList<>();

    public Boolean getEnable()
    {
        return enable;
    }

    public void setEnable(Boolean enable)
    {
        this.enable = enable;
    }

    public List<String> getTenantTables()
    {
        return tenantTables;
    }

    public void setTenantTables(List<String> tenantTables)
    {
        this.tenantTables = tenantTables;
    }

    public List<String> getIgnoreTables()
    {
        return ignoreTables;
    }

    public void setIgnoreTables(List<String> ignoreTables)
    {
        this.ignoreTables = ignoreTables;
    }

    @Override
    public String toString()
    {
        return "TenantProperties{enable=" + enable + ", tenantTables=" + tenantTables
                + ", ignoreTables=" + ignoreTables + "}";
    }
}
