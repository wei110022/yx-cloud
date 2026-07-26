package com.yx.common.core.constant;

/**
 * 缓存常量信息
 * 
 * @author YX
 */
public class CacheConstants
{
    /**
     * 缓存有效期，默认720（分钟）
     */
    public final static long EXPIRATION = 720;

    /**
     * 缓存刷新时间，默认120（分钟）
     */
    public final static long REFRESH_TIME = 120;

    /**
     * 密码最大错误次数
     */
    public final static int PASSWORD_MAX_RETRY_COUNT = 5;

    /**
     * 密码锁定时间，默认10（分钟）
     */
    public final static long PASSWORD_LOCK_TIME = 10;

    /**
     * 权限缓存前缀
     */
    public final static String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * 验证码 redis key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /**
     * 参数管理 cache key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /**
     * 字典管理 cache key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /**
     * 登录账户密码错误次数 redis key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";

    /**
     * 登录IP黑名单 cache key
     */
    public static final String SYS_LOGIN_BLACKIPLIST = SYS_CONFIG_KEY + "sys.login.blackIPList";

    /**
     * 用户名称缓存 cache key（userName → nickName）
     */
    public static final String SYS_USER_NAME_KEY = "sys_user_name:";

    /**
     * 部门名称缓存 cache key（deptId → deptName）
     */
    public static final String SYS_DEPT_NAME_KEY = "sys_dept_name:";

    /**
     * 角色名称缓存 cache key（roleKey → roleName）
     */
    public static final String SYS_ROLE_NAME_KEY = "sys_role_name:";

    /**
     * 岗位名称缓存 cache key（postCode → postName）
     */
    public static final String SYS_POST_NAME_KEY = "sys_post_name:";
}
