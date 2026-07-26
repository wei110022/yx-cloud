package com.yx.common.security.utils;

import java.util.Collection;
import com.yx.common.core.constant.CacheConstants;
import com.yx.common.core.utils.SpringUtils;
import com.yx.common.core.utils.StringUtils;
import com.yx.common.redis.service.RedisService;

/**
 * 组织名称缓存工具类
 * <p>
 * 提供用户、部门、角色、岗位的 ID→名称 缓存操作。
 * 参照 DictUtils 的设计模式，使用 Redis Hash 或 String 存储。
 *
 * @author YX
 */
public class OrgNameCacheUtils
{
    // ==================== 用户名称（userName → nickName）====================

    /** 设置用户名称缓存 */
    public static void setUserName(String userName, String nickName)
    {
        if (StringUtils.isNotEmpty(userName) && StringUtils.isNotEmpty(nickName))
        {
            getRedisService().setCacheObject(CacheConstants.SYS_USER_NAME_KEY + userName, nickName);
        }
    }

    /** 获取用户名称缓存 */
    public static String getUserName(String userName)
    {
        if (StringUtils.isEmpty(userName)) return null;
        return getRedisService().getCacheObject(CacheConstants.SYS_USER_NAME_KEY + userName);
    }

    /** 删除用户名称缓存 */
    public static void removeUserName(String userName)
    {
        if (StringUtils.isNotEmpty(userName))
        {
            getRedisService().deleteObject(CacheConstants.SYS_USER_NAME_KEY + userName);
        }
    }

    /** 清空所有用户名称缓存 */
    public static void clearUserNameCache()
    {
        Collection<String> keys = getRedisService().keys(CacheConstants.SYS_USER_NAME_KEY + "*");
        if (keys != null && !keys.isEmpty()) getRedisService().deleteObject(keys);
    }

    // ==================== 部门名称（deptId → deptName）====================

    public static void setDeptName(Long deptId, String deptName)
    {
        if (deptId != null && StringUtils.isNotEmpty(deptName))
        {
            getRedisService().setCacheObject(CacheConstants.SYS_DEPT_NAME_KEY + deptId, deptName);
        }
    }

    public static String getDeptName(String deptId)
    {
        if (StringUtils.isEmpty(deptId)) return null;
        return getRedisService().getCacheObject(CacheConstants.SYS_DEPT_NAME_KEY + deptId);
    }

    public static void removeDeptName(Long deptId)
    {
        if (deptId != null) getRedisService().deleteObject(CacheConstants.SYS_DEPT_NAME_KEY + deptId);
    }

    public static void clearDeptNameCache()
    {
        Collection<String> keys = getRedisService().keys(CacheConstants.SYS_DEPT_NAME_KEY + "*");
        if (keys != null && !keys.isEmpty()) getRedisService().deleteObject(keys);
    }

    // ==================== 角色名称（roleKey → roleName）====================

    public static void setRoleName(String roleKey, String roleName)
    {
        if (StringUtils.isNotEmpty(roleKey) && StringUtils.isNotEmpty(roleName))
        {
            getRedisService().setCacheObject(CacheConstants.SYS_ROLE_NAME_KEY + roleKey, roleName);
        }
    }

    public static String getRoleName(String roleKey)
    {
        if (StringUtils.isEmpty(roleKey)) return null;
        return getRedisService().getCacheObject(CacheConstants.SYS_ROLE_NAME_KEY + roleKey);
    }

    public static void removeRoleName(String roleKey)
    {
        if (StringUtils.isNotEmpty(roleKey)) getRedisService().deleteObject(CacheConstants.SYS_ROLE_NAME_KEY + roleKey);
    }

    public static void clearRoleNameCache()
    {
        Collection<String> keys = getRedisService().keys(CacheConstants.SYS_ROLE_NAME_KEY + "*");
        if (keys != null && !keys.isEmpty()) getRedisService().deleteObject(keys);
    }

    // ==================== 岗位名称（postCode → postName）====================

    public static void setPostName(String postCode, String postName)
    {
        if (StringUtils.isNotEmpty(postCode) && StringUtils.isNotEmpty(postName))
        {
            getRedisService().setCacheObject(CacheConstants.SYS_POST_NAME_KEY + postCode, postName);
        }
    }

    public static String getPostName(String postCode)
    {
        if (StringUtils.isEmpty(postCode)) return null;
        return getRedisService().getCacheObject(CacheConstants.SYS_POST_NAME_KEY + postCode);
    }

    public static void removePostName(String postCode)
    {
        if (StringUtils.isNotEmpty(postCode)) getRedisService().deleteObject(CacheConstants.SYS_POST_NAME_KEY + postCode);
    }

    public static void clearPostNameCache()
    {
        Collection<String> keys = getRedisService().keys(CacheConstants.SYS_POST_NAME_KEY + "*");
        if (keys != null && !keys.isEmpty()) getRedisService().deleteObject(keys);
    }

    // ==================== 内部方法 ====================

    private static RedisService getRedisService()
    {
        return SpringUtils.getBean(RedisService.class);
    }
}
