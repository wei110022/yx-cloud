package com.yx.system.service.impl;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yx.common.api.domain.SysRole;
import com.yx.common.api.domain.SysUser;
import com.yx.common.core.constant.TenantConstants;
import com.yx.common.core.context.SecurityContextHolder;
import com.yx.common.core.utils.StringUtils;
import com.yx.common.security.utils.SecurityUtils;
import com.yx.system.domain.vo.TenantInitResult;
import com.yx.system.mapper.SysTenantMapper;
import com.yx.system.service.ISysConfigService;
import com.yx.system.service.ISysRoleService;
import com.yx.system.service.ISysTenantInitService;
import com.yx.system.service.ISysUserService;

/**
 * 租户初始化 服务实现。
 * <p>
 * 说明：初始化由超级管理员（tenant_id=0）触发，此时租户拦截器对当前线程放行。
 * 为使新建的角色/用户正确落入新租户，初始化期间临时将上下文租户切换为新租户ID，
 * 借助 MyBatis 租户拦截器自动为 sys_role / sys_user 的 INSERT 注入 tenant_id。
 * 菜单为共享平台定义，仅通过 role_menu 授权，不做每租户复制。
 *
 * @author YX
 */
@Service
public class SysTenantInitServiceImpl implements ISysTenantInitService
{
    private static final Logger log = LoggerFactory.getLogger(SysTenantInitServiceImpl.class);

    /** 初始密码配置键 */
    private static final String INIT_PASSWORD_KEY = "sys.user.initPassword";

    /** 初始密码兜底值 */
    private static final String DEFAULT_INIT_PASSWORD = "123456";

    /** 初始管理员账号 */
    private static final String INIT_ADMIN_ACCOUNT = "admin";

    @Autowired
    private SysTenantMapper tenantMapper;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysConfigService configService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TenantInitResult initTenant(Long tenantId)
    {
        String operator = SecurityUtils.getUsername();
        // 在超管上下文下先取默认菜单（共享菜单，不受租户过滤影响）
        List<Long> menuIds = tenantMapper.selectDefaultMenuIds();
        String initPassword = resolveInitPassword();

        Long originTenantId = null; // 不再使用 ThreadLocal 获取租户
        try
        {
            // 临时切换到新租户上下文，使 INSERT 自动注入正确的 tenant_id
            com.yx.common.tenant.interceptor.TenantLineInterceptor.setTenantOverride(tenantId);

            Long roleId = createTenantAdminRole(menuIds, operator);
            createTenantAdminUser(roleId, initPassword, operator);
        }
        finally
        {
            com.yx.common.tenant.interceptor.TenantLineInterceptor.clearTenantOverride();
        }

        log.info("租户初始化完成, tenantId={}, adminAccount={}", tenantId, INIT_ADMIN_ACCOUNT);
        return new TenantInitResult(INIT_ADMIN_ACCOUNT, initPassword);
    }

    /**
     * 创建租户管理员角色并关联默认菜单。
     */
    private Long createTenantAdminRole(List<Long> menuIds, String operator)
    {
        SysRole role = new SysRole();
        role.setRoleName("租户管理员");
        role.setRoleKey(TenantConstants.TENANT_ADMIN_ROLE);
        role.setRoleSort(1);
        role.setStatus("0");
        role.setDataScope("1");
        role.setMenuCheckStrictly(true);
        role.setDeptCheckStrictly(true);
        role.setCreateBy(operator);
        if (menuIds != null && !menuIds.isEmpty())
        {
            role.setMenuIds(menuIds.toArray(new Long[0]));
        }
        roleService.insertRole(role);
        return role.getRoleId();
    }

    /**
     * 创建租户初始管理员账号。
     */
    private void createTenantAdminUser(Long roleId, String initPassword, String operator)
    {
        SysUser user = new SysUser();
        user.setUserName(INIT_ADMIN_ACCOUNT);
        user.setNickName("租户管理员");
        user.setStatus("0");
        user.setPassword(SecurityUtils.encryptPassword(initPassword));
        user.setCreateBy(operator);
        user.setRoleIds(new Long[] {roleId});
        userService.insertUser(user);
    }

    /**
     * 读取系统配置的初始密码。
     */
    private String resolveInitPassword()
    {
        String password = configService.selectConfigByKey(INIT_PASSWORD_KEY);
        return StringUtils.isNotEmpty(password) ? password : DEFAULT_INIT_PASSWORD;
    }
}
