package com.yx.im.websocket;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.yx.im.entity.ImMessage;
import com.yx.im.entity.ImSessionMember;
import com.yx.im.mapper.ImSessionMemberMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import java.util.List;

/**
 * IM消息广播器：通过 Redis Pub/Sub 实现多实例消息分发
 *
 * @author Yx
 */
@Component
public class ImMessageBroker
{
    private static final Logger log = LoggerFactory.getLogger(ImMessageBroker.class);
    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    public static final String CHANNEL_IM_MESSAGE = "im:message:broadcast";

    private final StringRedisTemplate redisTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final ImSessionMemberMapper memberMapper;

    public ImMessageBroker(StringRedisTemplate redisTemplate,
                           SimpMessagingTemplate messagingTemplate,
                           ImSessionMemberMapper memberMapper)
    {
        this.redisTemplate = redisTemplate;
        this.messagingTemplate = messagingTemplate;
        this.memberMapper = memberMapper;
    }

    /**
     * 广播消息到所有实例（Redis Pub/Sub）
     */
    public void broadcast(ImMessage message)
    {
        try
        {
            String json = MAPPER.writeValueAsString(message);
            redisTemplate.convertAndSend(CHANNEL_IM_MESSAGE, json);
        }
        catch (JsonProcessingException e)
        {
            log.error("序列化消息失败, messageId={}", message.getId(), e);
        }
    }

    /**
     * 接收 Redis 广播后，推送给本实例连接的 WebSocket 客户端
     * 向会话所有成员的个人队列推送（/user/{userId}/queue/messages）
     */
    public void onReceiveBroadcast(String json)
    {
        try
        {
            ImMessage message = MAPPER.readValue(json, ImMessage.class);

            // 查询该会话的所有成员
            LambdaQueryWrapper<ImSessionMember> qw = new LambdaQueryWrapper<>();
            qw.eq(ImSessionMember::getSessionId, message.getSessionId())
              .eq(ImSessionMember::getTenantId, message.getTenantId());
            List<ImSessionMember> members = memberMapper.selectList(qw);

            // 向每个成员推送（STOMP user destination）
            for (ImSessionMember member : members)
            {
                String userId = String.valueOf(member.getMemberId());
                messagingTemplate.convertAndSendToUser(userId, "/queue/messages", message);
            }
        }
        catch (Exception e)
        {
            log.error("处理广播消息失败", e);
        }
    }

    public static ChannelTopic topic()
    {
        return new ChannelTopic(CHANNEL_IM_MESSAGE);
    }
}
