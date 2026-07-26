package com.yx.system.message.websocket;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import com.yx.common.core.constant.CacheConstants;
import com.yx.common.core.constant.TokenConstants;
import com.yx.common.core.utils.JwtUtils;
import com.yx.common.core.utils.StringUtils;
import com.yx.common.redis.service.RedisService;
import io.jsonwebtoken.Claims;

/**
 * 消息 WebSocket 处理器
 * <p>处理 WebSocket 连接的建立、关闭和心跳消息</p>
 *
 * @author YX
 */
public class MessageWebSocketHandler extends TextWebSocketHandler
{
    private static final Logger log = LoggerFactory.getLogger(MessageWebSocketHandler.class);

    /** 会话属性中存储 userId 的键 */
    private static final String SESSION_ATTR_USER_ID = "userId";

    /** 心跳请求消息 */
    private static final String HEARTBEAT_PING = "ping";

    /** 心跳响应消息 */
    private static final String HEARTBEAT_PONG = "pong";

    /** 认证失败关闭状态码 */
    private static final int AUTH_FAIL_CODE = 4001;

    /** 认证失败关闭原因 */
    private static final String AUTH_FAIL_REASON = "认证失败";

    private final WebSocketSessionManager sessionManager;

    private final RedisService redisService;

    public MessageWebSocketHandler(WebSocketSessionManager sessionManager, RedisService redisService)
    {
        this.sessionManager = sessionManager;
        this.redisService = redisService;
    }

    /**
     * 连接建立：从 URL 参数提取 Token，验证后注册会话
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception
    {
        String token = extractTokenFromUri(session);
        if (StringUtils.isEmpty(token))
        {
            log.warn("WebSocket连接缺少token参数, sessionId={}", session.getId());
            session.close(new CloseStatus(AUTH_FAIL_CODE, AUTH_FAIL_REASON));
            return;
        }

        String userId = validateTokenAndGetUserId(token);
        if (StringUtils.isEmpty(userId))
        {
            log.warn("WebSocket连接token验证失败, sessionId={}", session.getId());
            session.close(new CloseStatus(AUTH_FAIL_CODE, AUTH_FAIL_REASON));
            return;
        }

        session.getAttributes().put(SESSION_ATTR_USER_ID, userId);
        sessionManager.register(userId, session);
        log.info("WebSocket连接建立, userId={}, sessionId={}", userId, session.getId());
    }

    /**
     * 连接关闭：从会话管理器移除
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception
    {
        String userId = (String) session.getAttributes().get(SESSION_ATTR_USER_ID);
        if (StringUtils.isNotEmpty(userId))
        {
            sessionManager.remove(userId);
            log.info("WebSocket连接关闭, userId={}, status={}", userId, status);
        }
    }

    /**
     * 收到消息：心跳响应（ping/pong）
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception
    {
        String payload = message.getPayload();
        if (HEARTBEAT_PING.equals(payload))
        {
            session.sendMessage(new TextMessage(HEARTBEAT_PONG));
        }
    }

    /**
     * 传输错误处理
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception
    {
        String userId = (String) session.getAttributes().get(SESSION_ATTR_USER_ID);
        log.warn("WebSocket传输错误, userId={}, sessionId={}", userId, session.getId(), exception);
        if (session.isOpen())
        {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }

    /**
     * 从 WebSocket URI 查询参数中提取 token
     * <p>URL 格式：ws://host/ws/message?token=xxx</p>
     *
     * @param session WebSocket会话
     * @return token字符串，提取失败返回null
     */
    private String extractTokenFromUri(WebSocketSession session)
    {
        URI uri = session.getUri();
        if (uri == null)
        {
            return null;
        }
        String query = uri.getQuery();
        if (StringUtils.isEmpty(query))
        {
            return null;
        }
        String[] params = query.split("&");
        for (String param : params)
        {
            String[] keyValue = param.split("=", 2);
            if (keyValue.length == 2 && "token".equals(keyValue[0]))
            {
                return URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    /**
     * 验证 token 并获取用户ID
     * <p>验证流程：解析 JWT → 获取 userkey → 检查 Redis 登录状态 → 提取 userId</p>
     *
     * @param token JWT令牌
     * @return 用户ID，验证失败返回null
     */
    private String validateTokenAndGetUserId(String token)
    {
        try
        {
            // 去除 Bearer 前缀（如果有）
            if (token.startsWith(TokenConstants.PREFIX))
            {
                token = token.substring(TokenConstants.PREFIX.length());
            }

            Claims claims = JwtUtils.parseToken(token);
            if (claims == null)
            {
                return null;
            }

            // 检查 Redis 中是否存在登录状态
            String userkey = JwtUtils.getUserKey(claims);
            boolean isLogin = redisService.hasKey(CacheConstants.LOGIN_TOKEN_KEY + userkey);
            if (!isLogin)
            {
                return null;
            }

            String userId = JwtUtils.getUserId(claims);
            if (StringUtils.isEmpty(userId))
            {
                return null;
            }
            return userId;
        }
        catch (Exception e)
        {
            log.warn("WebSocket token验证异常", e);
            return null;
        }
    }
}
