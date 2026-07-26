package com.yx.im.common.constant;

/**
 * 网关请求头常量（与网关 AuthFilter/TenantResolveFilter 契约一致）
 *
 * @author Yx
 */
public class HeaderConstants
{
    /** 用户ID */
    public static final String USER_ID = "user_id";

    /** 用户名 */
    public static final String USERNAME = "username";

    /** 用户标识 */
    public static final String USER_KEY = "user_key";

    /** 部门ID */
    public static final String DEPT_ID = "dept_id";

    /** 部门名称 */
    public static final String DEPT_NAME = "dept_name";

    /** 租户ID */
    public static final String TENANT_ID = "X-Tenant-Id";

    /** 授权信息 */
    public static final String AUTHORIZATION = "Authorization";

    /** 请求来源（内部请求值为 inner） */
    public static final String FROM_SOURCE = "from-source";

    /** 内部请求来源标识 */
    public static final String INNER = "inner";

    private HeaderConstants() {}
}
