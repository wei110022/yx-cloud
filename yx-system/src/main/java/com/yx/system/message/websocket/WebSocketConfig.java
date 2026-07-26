package com.yx.system.message.websocket;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import com.yx.common.redis.service.RedisService;

/**
 * WebSocket 配置类
 * <p>注册 MessageWebSocketHandler 到路径 /ws/message</p>
 *
 * @author YX
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer
{
    /** WebSocket 端点路径 */
    private static final String WS_ENDPOINT = "/ws/message";

    @Autowired
    private WebSocketSessionManager sessionManager;

    @Autowired
    private RedisService redisService;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry)
    {
        registry.addHandler(messageWebSocketHandler(), WS_ENDPOINT)
                .setAllowedOriginPatterns("*");
    }

    /**
     * 创建 MessageWebSocketHandler 实例
     *
     * @return MessageWebSocketHandler
     */
    private MessageWebSocketHandler messageWebSocketHandler()
    {
        return new MessageWebSocketHandler(sessionManager, redisService);
    }
}
