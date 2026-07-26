package org.flowable.ui.common.security;

import org.flowable.common.engine.api.FlowableIllegalStateException;
import org.flowable.idm.api.User;
import org.flowable.ui.common.model.RemoteUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * 重写 Flowable 6.8 的 SecurityUtils
 * <p>
 * 覆盖原始类，始终返回默认管理员用户，绕过登录认证。
 *
 * @author Yx
 */
public class SecurityUtils
{
    private static User assumeUser;
    private static SecurityScopeProvider securityScopeProvider = new FlowableSecurityScopeProvider();

    private SecurityUtils()
    {
    }

    public static String getCurrentUserId()
    {
        User user = getCurrentUserObject();
        if (user != null)
        {
            return user.getId();
        }
        return null;
    }

    public static User getCurrentUserObject()
    {
        if (assumeUser != null)
        {
            return assumeUser;
        }
        return createDefaultAdminUser();
    }

    public static void setSecurityScopeProvider(SecurityScopeProvider securityScopeProvider)
    {
        SecurityUtils.securityScopeProvider = securityScopeProvider;
    }

    public static SecurityScope getCurrentSecurityScope()
    {
        SecurityContext securityContext = SecurityContextHolder.getContext();
        if (securityContext != null && securityContext.getAuthentication() != null)
        {
            return getSecurityScope(securityContext.getAuthentication());
        }
        return null;
    }

    public static SecurityScope getSecurityScope(Authentication authentication)
    {
        return securityScopeProvider.getSecurityScope(authentication);
    }

    public static SecurityScope getAuthenticatedSecurityScope()
    {
        SecurityScope currentSecurityScope = getCurrentSecurityScope();
        if (currentSecurityScope != null)
        {
            return currentSecurityScope;
        }
        throw new FlowableIllegalStateException("User is not authenticated");
    }

    public static void assumeUser(User user)
    {
        assumeUser = user;
    }

    public static void clearAssumeUser()
    {
        assumeUser = null;
    }

    private static RemoteUser createDefaultAdminUser()
    {
        RemoteUser user = new RemoteUser();
        user.setId("admin");
        user.setDisplayName("管理员");
        user.setFirstName("Admin");
        user.setLastName("User");
        user.setEmail("admin@yx.vip");
        user.setPassword("");

        List<String> privileges = new ArrayList<>();
        privileges.add(DefaultPrivileges.ACCESS_MODELER);
        privileges.add(DefaultPrivileges.ACCESS_IDM);
        privileges.add(DefaultPrivileges.ACCESS_ADMIN);
        privileges.add(DefaultPrivileges.ACCESS_TASK);
        privileges.add(DefaultPrivileges.ACCESS_REST_API);
        user.setPrivileges(privileges);

        return user;
    }
}
