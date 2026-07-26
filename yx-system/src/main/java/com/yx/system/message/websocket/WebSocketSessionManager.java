package com.yx.system.message.websocket;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * WebSocket 在线用户会话管理器
 * <p>维护 userId → WebSocketSession 映射，提供消息推送能力</p>
 *
 * @author YX
 */
@Component
public class WebSocketSessionManager
{
    private static final Logger log = LoggerFactory.getLogger(WebSocketSessionManager.class);

    /** userId → WebSocketSession 映射 */
    private final ConcurrentHashMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>(64);

    /**
     * 注册用户会话
     *
     * @param userId  用户ID
     * @param session WebSocket会话
     */
    public void register(String userId, WebSocketSession session)
    {
        WebSocketSession oldSession = sessions.put(userId, session);
        if (oldSession != null && oldSession.isOpen())
        {
            try
            {
                oldSession.close();
            }
            catch (IOException e)
            {
                log.warn("关闭旧WebSocket会话失败, userId={}", userId, e);
            }
        }
        log.info("WebSocket会话注册, userId={}, sessionId={}", userId, session.getId());
    }

    /**
     * 移除用户会话
     *
     * @param userId 用户ID
     */
    public void remove(String userId)
    {
        if (userId != null)
        {
            sessions.remove(userId);
            log.info("WebSocket会话移除, userId={}", userId);
        }
    }

    /**
     * 检查用户是否在线
     *
     * @param userId 用户ID
     * @return true 在线，false 离线
     */
    public boolean isOnline(String userId)
    {
        WebSocketSession session = sessions.get(userId);
        return session != null && session.isOpen();
    }

    /**
     * 向指定用户推送消息
     * <p>推送失败仅记录日志，不抛出异常</p>
     *
     * @param userId      用户ID
     * @param messageJson 消息JSON字符串
     */
    public void pushMessage(String userId, String messageJson)
    {
        WebSocketSession session = sessions.get(userId);
        if (session != null && session.isOpen())
        {
            try
            {
                session.sendMessage(new TextMessage(messageJson));
            }
            catch (IOException e)
            {
                log.warn("WebSocket推送消息失败, userId={}", userId, e);
            }
        }
    }

    /**
     * 向所有在线用户广播消息
     *
     * @param messageJson 消息JSON字符串
     */
    public void broadcast(String messageJson)
    {
        TextMessage textMessage = new TextMessage(messageJson);
        sessions.forEach((userId, session) ->
        {
            if (session.isOpen())
            {
                try
                {
                    session.sendMessage(textMessage);
                }
                catch (IOException e)
                {
                    log.warn("WebSocket广播消息失败, userId={}", userId, e);
                }
            }
        });
    }
}
