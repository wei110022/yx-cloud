package com.yx.im.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import java.util.List;

/**
 * WebSocket STOMP 连接鉴权拦截器
 * 从 CONNECT 帧的 header 中取 token，验证后设置 Principal
 *
 * @author Yx
 */
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor
{
    private static final Logger log = LoggerFactory.getLogger(WebSocketAuthInterceptor.class);
    private static final String TOKEN_KEY_PREFIX = "login_tokens:";

    private final StringRedisTemplate redisTemplate;
    private final OnlineStatusManager onlineStatusManager;

    public WebSocketAuthInterceptor(StringRedisTemplate redisTemplate, OnlineStatusManager onlineStatusManager)
    {
        this.redisTemplate = redisTemplate;
        this.onlineStatusManager = onlineStatusManager;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel)
    {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null)
        {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand()))
        {
            // 从 STOMP header 中获取鉴权信息
            List<String> tokenList = accessor.getNativeHeader("token");
            List<String> userIdList = accessor.getNativeHeader("userId");
            List<String> usernameList = accessor.getNativeHeader("username");
            List<String> tenantIdList = accessor.getNativeHeader("tenantId");

            String token = (tokenList != null && !tokenList.isEmpty()) ? tokenList.get(0) : null;
            String userId = (userIdList != null && !userIdList.isEmpty()) ? userIdList.get(0) : null;
            String username = (usernameList != null && !usernameList.isEmpty()) ? usernameList.get(0) : null;
            String tenantId = (tenantIdList != null && !tenantIdList.isEmpty()) ? tenantIdList.get(0) : "0";

            if (token == null || userId == null)
            {
                log.warn("WebSocket 连接鉴权失败: token或userId为空");
                return null;
            }

            // 验证 token（通过 Redis 查找 login_tokens）
            Boolean exists = redisTemplate.hasKey(TOKEN_KEY_PREFIX + token);
            if (!Boolean.TRUE.equals(exists))
            {
                log.warn("WebSocket token 无效: {}", token);
                return null;
            }

            Long uid = Long.parseLong(userId);
            Long tid = Long.parseLong(tenantId);

            // 设置 Principal
            StompPrincipal principal = new StompPrincipal(uid, username, tid);
            accessor.setUser(principal);

            // 标记在线
            onlineStatusManager.online(tid, uid);
            log.info("WebSocket 用户连接: userId={}, username={}, tenantId={}", uid, username, tid);
        }
        else if (StompCommand.DISCONNECT.equals(accessor.getCommand()))
        {
            if (accessor.getUser() instanceof StompPrincipal principal)
            {
                onlineStatusManager.offline(principal.getTenantId(), principal.getUserId());
                log.info("WebSocket 用户断开: userId={}", principal.getUserId());
            }
        }

        return message;
    }
}
