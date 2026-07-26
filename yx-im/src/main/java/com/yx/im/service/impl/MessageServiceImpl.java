package com.yx.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yx.im.common.exception.BusinessException;
import com.yx.im.domain.dto.ReadMessageDTO;
import com.yx.im.domain.dto.SendMessageDTO;
import com.yx.im.domain.vo.AtMessageVO;
import com.yx.im.entity.ImMessage;
import com.yx.im.entity.ImMessageAt;
import com.yx.im.entity.ImSession;
import com.yx.im.entity.ImSessionMember;
import com.yx.im.mapper.ImMessageAtMapper;
import com.yx.im.mapper.ImMessageMapper;
import com.yx.im.mapper.ImSessionMapper;
import com.yx.im.mapper.ImSessionMemberMapper;
import com.yx.im.service.MessageService;
import com.yx.im.websocket.ImMessageBroker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息服务实现
 *
 * @author Yx
 */
@Service
public class MessageServiceImpl implements MessageService
{
    private static final Logger log = LoggerFactory.getLogger(MessageServiceImpl.class);

    private final ImMessageMapper messageMapper;
    private final ImSessionMemberMapper memberMapper;
    private final ImMessageAtMapper messageAtMapper;
    private final ImSessionMapper sessionMapper;
    private final ImMessageBroker messageBroker;

    public MessageServiceImpl(ImMessageMapper messageMapper,
                              ImSessionMemberMapper memberMapper,
                              ImMessageAtMapper messageAtMapper,
                              ImSessionMapper sessionMapper,
                              ImMessageBroker messageBroker)
    {
        this.messageMapper = messageMapper;
        this.memberMapper = memberMapper;
        this.messageAtMapper = messageAtMapper;
        this.sessionMapper = sessionMapper;
        this.messageBroker = messageBroker;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImMessage sendMessage(Long senderId, String senderName, Long tenantId, SendMessageDTO dto)
    {
        // 成员+禁言检查
        LambdaQueryWrapper<ImSessionMember> muteCheck = new LambdaQueryWrapper<>();
        muteCheck.eq(ImSessionMember::getSessionId, dto.getSessionId())
                 .eq(ImSessionMember::getMemberId, senderId)
                 .eq(ImSessionMember::getTenantId, tenantId);
        ImSessionMember senderMember = memberMapper.selectOne(muteCheck);
        if (senderMember == null)
        {
            throw new BusinessException("您不是该会话成员，无法发送消息");
        }
        if (senderMember.getMuteUntil() != null
                && senderMember.getMuteUntil().isAfter(LocalDateTime.now()))
        {
            throw new BusinessException("您已被禁言至 " + senderMember.getMuteUntil());
        }

        // 使用群内昵称（memberName）作为发送者显示名，优先于请求头中的 username
        String displayName = (senderMember.getMemberName() != null && !senderMember.getMemberName().isEmpty())
                ? senderMember.getMemberName() : senderName;

        // 持久化消息
        ImMessage message = new ImMessage();
        message.setSessionId(dto.getSessionId());
        message.setSenderType("user");
        message.setSenderId(senderId);
        message.setSenderName(displayName);
        message.setContentType(dto.getContentType());
        message.setContent(dto.getContent());
        message.setExtra(dto.getExtra());
        message.setReplyMsgId(dto.getReplyMsgId());
        message.setCreateTime(LocalDateTime.now());
        message.setTenantId(tenantId);
        messageMapper.insert(message);

        // 处理 @提醒
        if (dto.getAtList() != null && !dto.getAtList().isEmpty())
        {
            for (SendMessageDTO.AtInfo atInfo : dto.getAtList())
            {
                ImMessageAt at = new ImMessageAt();
                at.setMessageId(message.getId());
                at.setSessionId(dto.getSessionId());
                at.setAtUserId(atInfo.getUserId());
                at.setAtUserName(atInfo.getUserName());
                at.setAtType(atInfo.getAtType() != null ? atInfo.getAtType() : "normal");
                at.setReplied(0);
                at.setCreateTime(LocalDateTime.now());
                at.setTenantId(tenantId);
                messageAtMapper.insert(at);
            }
        }

        // 如果本条消息是对某个 reply_required @的回复，则标记为已回复
        if (dto.getReplyMsgId() != null)
        {
            markAtReplied(dto.getSessionId(), senderId, tenantId, message.getId());
        }

        // 通过 Redis Pub/Sub 广播给所有实例
        messageBroker.broadcast(message);

        return message;
    }

    @Override
    public List<ImMessage> getHistory(Long sessionId, Long tenantId, Long beforeId, Integer size)
    {
        if (size == null || size <= 0)
        {
            size = 20;
        }
        if (size > 100)
        {
            size = 100;
        }

        LambdaQueryWrapper<ImMessage> query = new LambdaQueryWrapper<>();
        query.eq(ImMessage::getSessionId, sessionId)
             .eq(ImMessage::getTenantId, tenantId);
        if (beforeId != null)
        {
            query.lt(ImMessage::getId, beforeId);
        }
        query.orderByDesc(ImMessage::getId)
             .last("LIMIT " + size);

        return messageMapper.selectList(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long userId, Long tenantId, ReadMessageDTO dto)
    {
        LambdaUpdateWrapper<ImSessionMember> update = new LambdaUpdateWrapper<>();
        update.eq(ImSessionMember::getSessionId, dto.getSessionId())
              .eq(ImSessionMember::getMemberId, userId)
              .eq(ImSessionMember::getTenantId, tenantId)
              .set(ImSessionMember::getLastReadMsgId, dto.getMessageId());
        memberMapper.update(null, update);
    }

    @Override
    public List<AtMessageVO> listMyAtMessages(Long userId, Long tenantId, boolean onlyUnreplied)
    {
        LambdaQueryWrapper<ImMessageAt> query = new LambdaQueryWrapper<>();
        query.eq(ImMessageAt::getAtUserId, userId)
             .eq(ImMessageAt::getTenantId, tenantId);
        if (onlyUnreplied)
        {
            query.eq(ImMessageAt::getAtType, "reply_required")
                 .eq(ImMessageAt::getReplied, 0);
        }
        query.orderByDesc(ImMessageAt::getCreateTime)
             .last("LIMIT 50");

        List<ImMessageAt> atList = messageAtMapper.selectList(query);
        if (atList.isEmpty())
        {
            return new ArrayList<>();
        }

        // 批量查询消息（避免 N+1）
        List<Long> msgIds = new ArrayList<>(atList.size());
        List<Long> sessionIds = new ArrayList<>(atList.size());
        for (ImMessageAt at : atList)
        {
            msgIds.add(at.getMessageId());
            sessionIds.add(at.getSessionId());
        }

        List<ImMessage> messages = messageMapper.selectBatchIds(msgIds);
        Map<Long, ImMessage> msgMap = new HashMap<>(messages.size());
        for (ImMessage msg : messages)
        {
            msgMap.put(msg.getId(), msg);
        }

        // 批量查询会话
        List<ImSession> sessions = sessionMapper.selectBatchIds(sessionIds);
        Map<Long, ImSession> sessionMap = new HashMap<>(sessions.size());
        for (ImSession s : sessions)
        {
            sessionMap.put(s.getId(), s);
        }

        // 组装结果
        List<AtMessageVO> result = new ArrayList<>(atList.size());
        for (ImMessageAt at : atList)
        {
            AtMessageVO vo = new AtMessageVO();
            vo.setId(at.getId());
            vo.setMessageId(at.getMessageId());
            vo.setSessionId(at.getSessionId());
            vo.setAtType(at.getAtType());
            vo.setReplied(at.getReplied());
            vo.setReplyMsgId(at.getReplyMsgId());
            vo.setCreateTime(at.getCreateTime());

            ImMessage msg = msgMap.get(at.getMessageId());
            if (msg != null)
            {
                vo.setContent(msg.getContent());
                vo.setSenderName(msg.getSenderName());
            }

            ImSession session = sessionMap.get(at.getSessionId());
            if (session != null)
            {
                vo.setSessionName(session.getName());
            }

            result.add(vo);
        }
        return result;
    }

    @Override
    public Long countSessionAtUnread(Long sessionId, Long userId, Long tenantId)
    {
        LambdaQueryWrapper<ImMessageAt> query = new LambdaQueryWrapper<>();
        query.eq(ImMessageAt::getSessionId, sessionId)
             .eq(ImMessageAt::getAtUserId, userId)
             .eq(ImMessageAt::getTenantId, tenantId)
             .eq(ImMessageAt::getReplied, 0)
             .eq(ImMessageAt::getAtType, "reply_required");
        return messageAtMapper.selectCount(query);
    }

    /**
     * 当用户在会话中回复消息时，标记该会话中对该用户的 reply_required @为已回复
     */
    private void markAtReplied(Long sessionId, Long userId, Long tenantId, Long replyMsgId)
    {
        LambdaUpdateWrapper<ImMessageAt> update = new LambdaUpdateWrapper<>();
        update.eq(ImMessageAt::getSessionId, sessionId)
              .eq(ImMessageAt::getAtUserId, userId)
              .eq(ImMessageAt::getTenantId, tenantId)
              .eq(ImMessageAt::getAtType, "reply_required")
              .eq(ImMessageAt::getReplied, 0)
              .set(ImMessageAt::getReplied, 1)
              .set(ImMessageAt::getReplyMsgId, replyMsgId);
        messageAtMapper.update(null, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recallMessage(Long messageId, Long userId, Long tenantId)
    {
        ImMessage message = messageMapper.selectById(messageId);
        if (message == null)
        {
            throw new BusinessException("消息不存在");
        }
        if (!message.getSenderId().equals(userId))
        {
            throw new BusinessException("只能撤回自己发送的消息");
        }
        if (!message.getTenantId().equals(tenantId))
        {
            throw new BusinessException("租户不匹配");
        }
        // 2分钟限制
        LocalDateTime twoMinutesAgo = LocalDateTime.now().minusMinutes(2L);
        if (message.getCreateTime().isBefore(twoMinutesAgo))
        {
            throw new BusinessException("超过2分钟，无法撤回");
        }

        // 更新数据库：标记为已撤回
        LambdaUpdateWrapper<ImMessage> update = new LambdaUpdateWrapper<>();
        update.eq(ImMessage::getId, messageId)
              .set(ImMessage::getContentType, "recall")
              .set(ImMessage::getContent, message.getSenderName() + " 撤回了一条消息");
        messageMapper.update(null, update);

        // 构造撤回通知消息，通过 WebSocket 广播给会话所有成员
        ImMessage recallNotify = new ImMessage();
        recallNotify.setId(messageId);
        recallNotify.setSessionId(message.getSessionId());
        recallNotify.setSenderType("system");
        recallNotify.setSenderId(userId);
        recallNotify.setSenderName(message.getSenderName());
        recallNotify.setContentType("recall");
        recallNotify.setContent(message.getSenderName() + " 撤回了一条消息");
        recallNotify.setCreateTime(LocalDateTime.now());
        recallNotify.setTenantId(tenantId);
        messageBroker.broadcast(recallNotify);
    }

    @Override
    public List<ImMessage> searchMessages(Long sessionId, Long userId, Long tenantId, String keyword)
    {
        LambdaQueryWrapper<ImSessionMember> memberCheck = new LambdaQueryWrapper<>();
        memberCheck.eq(ImSessionMember::getSessionId, sessionId)
                   .eq(ImSessionMember::getMemberId, userId)
                   .eq(ImSessionMember::getTenantId, tenantId);
        if (memberMapper.selectCount(memberCheck) == 0)
        {
            throw new BusinessException("您不是该会话成员，无权搜索");
        }

        if (keyword == null || keyword.trim().isEmpty())
        {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<ImMessage> query = new LambdaQueryWrapper<>();
        query.eq(ImMessage::getSessionId, sessionId)
             .eq(ImMessage::getTenantId, tenantId)
             .eq(ImMessage::getContentType, "text")
             .like(ImMessage::getContent, keyword.trim())
             .orderByDesc(ImMessage::getId)
             .last("LIMIT 50");
        return messageMapper.selectList(query);
    }
}
