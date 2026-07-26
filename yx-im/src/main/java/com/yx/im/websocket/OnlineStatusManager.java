package com.yx.im.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 在线状态管理（基于 Redis）
 *
 * @author Yx
 */
@Component
public class OnlineStatusManager
{
    private static final Logger log = LoggerFactory.getLogger(OnlineStatusManager.class);
    private static final String ONLINE_KEY_PREFIX = "im:online:";
    private static final long EXPIRE_SECONDS = 300L;

    private final StringRedisTemplate redisTemplate;

    public OnlineStatusManager(StringRedisTemplate redisTemplate)
    {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 用户上线
     */
    public void online(Long tenantId, Long userId)
    {
        String key = buildKey(tenantId);
        redisTemplate.opsForSet().add(key, String.valueOf(userId));
        redisTemplate.expire(key, EXPIRE_SECONDS, TimeUnit.SECONDS);
        log.debug("用户上线: tenantId={}, userId={}", tenantId, userId);
    }

    /**
     * 用户下线
     */
    public void offline(Long tenantId, Long userId)
    {
        String key = buildKey(tenantId);
        redisTemplate.opsForSet().remove(key, String.valueOf(userId));
        log.debug("用户下线: tenantId={}, userId={}", tenantId, userId);
    }

    /**
     * 检查用户是否在线
     */
    public boolean isOnline(Long tenantId, Long userId)
    {
        String key = buildKey(tenantId);
        Boolean result = redisTemplate.opsForSet().isMember(key, String.valueOf(userId));
        return Boolean.TRUE.equals(result);
    }

    /**
     * 获取租户下在线用户列表
     */
    public Set<String> getOnlineUsers(Long tenantId)
    {
        String key = buildKey(tenantId);
        return redisTemplate.opsForSet().members(key);
    }

    /**
     * 心跳续期
     */
    public void heartbeat(Long tenantId, Long userId)
    {
        String key = buildKey(tenantId);
        redisTemplate.expire(key, EXPIRE_SECONDS, TimeUnit.SECONDS);
    }

    private String buildKey(Long tenantId)
    {
        return ONLINE_KEY_PREFIX + tenantId;
    }
}
