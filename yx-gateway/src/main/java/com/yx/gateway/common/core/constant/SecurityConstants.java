package com.yx.gateway.common.core.constant;

/**
 * 权限相关通用常量
 * 
 * @author YX
 */
public class SecurityConstants
{
    /**
     * 用户ID字段
     */
    public static final String DETAILS_USER_ID = "user_id";

    /**
     * 用户名字段
     */
    public static final String DETAILS_USERNAME = "username";

    /**
     * 授权信息字段
     */
    public static final String AUTHORIZATION_HEADER = "Authorization";

    /**
     * 请求来源
     */
    public static final String FROM_SOURCE = "from-source";

    /**
     * 内部请求
     */
    public static final String INNER = "inner";

    /**
     * 用户标识
     */
    public static final String USER_KEY = "user_key";

    /**
     * 用户部门ID
     */
    public static final String DETAILS_DEPT_ID = "dept_id";

    /**
     * 用户部门名称
     */
    public static final String DETAILS_DEPT_NAME = "dept_name";

    /**
     * 登录用户
     */
    public static final String LOGIN_USER = "login_user";

    /**
     * 角色权限
     */
    public static final String ROLE_PERMISSION = "role_permission";

    /**
     * 租户ID字段（JWT claim / 上下文 key）
     */
    public static final String DETAILS_TENANT_ID = "tenant_id";

    /**
     * 租户ID请求头
     */
    public static final String HEADER_TENANT_ID = "X-Tenant-Id";
}
