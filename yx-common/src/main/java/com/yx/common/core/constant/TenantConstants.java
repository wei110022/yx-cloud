package com.yx.common.core.constant;

/**
 * 多租户相关通用常量
 *
 * @author YX
 */
public class TenantConstants
{
    /**
     * 超级管理员租户ID（平台级，不做租户隔离）
     */
    public static final Long SUPER_TENANT_ID = 0L;

    /**
     * 超级管理员角色标识
     */
    public static final String SUPER_ADMIN_ROLE = "super_admin";

    /**
     * 租户管理员角色标识
     */
    public static final String TENANT_ADMIN_ROLE = "tenant_admin";

    /**
     * 租户正常状态
     */
    public static final String TENANT_STATUS_NORMAL = "0";

    /**
     * 租户禁用状态
     */
    public static final String TENANT_STATUS_DISABLE = "1";

    /**
     * 租户数据列名
     */
    public static final String TENANT_COLUMN = "tenant_id";
}
