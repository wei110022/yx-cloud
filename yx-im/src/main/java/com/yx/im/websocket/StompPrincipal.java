package com.yx.im.websocket;

import java.security.Principal;

/**
 * STOMP 连接的用户身份
 *
 * @author Yx
 */
public class StompPrincipal implements Principal
{
    private final Long userId;
    private final String username;
    private final Long tenantId;

    public StompPrincipal(Long userId, String username, Long tenantId)
    {
        this.userId = userId;
        this.username = username;
        this.tenantId = tenantId;
    }

    @Override
    public String getName()
    {
        return String.valueOf(userId);
    }

    public Long getUserId()
    {
        return userId;
    }

    public String getUsername()
    {
        return username;
    }

    public Long getTenantId()
    {
        return tenantId;
    }
}
