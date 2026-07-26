package com.yx.system.message.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yx.system.message.domain.MessageDTO;
import com.yx.system.message.domain.MessageVO;
import com.yx.system.message.domain.SysMessage;
import com.yx.system.message.enums.MessageTypeEnum;
import com.yx.system.message.service.IMessageSendService;
import com.yx.system.message.service.ISysMessageService;
import com.yx.system.message.websocket.WebSocketSessionManager;

/**
 * 消息发送 服务层实现
 *
 * @author YX
 */
@Service
public class MessageSendServiceImpl implements IMessageSendService
{
    private static final Logger log = LoggerFactory.getLogger(MessageSendServiceImpl.class);

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private ISysMessageService sysMessageService;

    @Autowired
    private WebSocketSessionManager webSocketSessionManager;

    /**
     * 发送单条消息：持久化 + 异步 WebSocket 推送
     *
     * @param messageDTO 消息传输对象
     */
    @Override
    public void sendMessage(MessageDTO messageDTO)
    {
        SysMessage message = convertToSysMessage(messageDTO);
        sysMessageService.insertMessage(message);
        doAsyncPush(message);
    }

    /**
     * 批量发送消息
     *
     * @param messageDTOList 消息传输对象列表
     */
    @Override
    public void sendBatchMessage(List<MessageDTO> messageDTOList)
    {
        List<SysMessage> messages = new ArrayList<>(messageDTOList.size());
        for (MessageDTO dto : messageDTOList)
        {
            messages.add(convertToSysMessage(dto));
        }
        sysMessageService.batchInsertMessage(messages);
        for (SysMessage message : messages)
        {
            doAsyncPush(message);
        }
    }

    /**
     * 异步推送 WebSocket 消息（使用 CompletableFuture 避免同类 @Async 失效问题）
     * <p>推送失败仅记录日志，不影响消息持久化结果</p>
     *
     * @param message 已持久化的消息
     */
    private void doAsyncPush(SysMessage message)
    {
        CompletableFuture.runAsync(() -> {
            try
            {
                String userId = String.valueOf(message.getReceiverId());
                if (!webSocketSessionManager.isOnline(userId))
                {
                    return;
                }
                MessageVO vo = convertToMessageVO(message);
                String json = MAPPER.writeValueAsString(vo);
                webSocketSessionManager.pushMessage(userId, json);
            }
            catch (JsonProcessingException e)
            {
                log.warn("消息JSON序列化失败, messageId={}", message.getId(), e);
            }
            catch (Exception e)
            {
                log.warn("WebSocket推送消息失败, receiverId={}, messageId={}", message.getReceiverId(), message.getId(), e);
            }
        });
    }

    /**
     * MessageDTO 转换为 SysMessage
     *
     * @param dto 消息传输对象
     * @return SysMessage 实体
     */
    private SysMessage convertToSysMessage(MessageDTO dto)
    {
        SysMessage message = new SysMessage();
        message.setMsgType(dto.getMsgType());
        message.setTitle(dto.getTitle());
        message.setContent(dto.getContent());
        message.setSenderId(dto.getSenderId());
        message.setSenderName(dto.getSenderName());
        message.setReceiverId(dto.getReceiverId());
        message.setProcessInstanceId(dto.getProcessInstanceId());
        message.setProcessName(dto.getProcessName());
        message.setTaskId(dto.getTaskId());
        return message;
    }

    /**
     * SysMessage 转换为 MessageVO（用于 WebSocket 推送给前端）
     *
     * @param message 消息实体
     * @return MessageVO 视图对象
     */
    private MessageVO convertToMessageVO(SysMessage message)
    {
        MessageVO vo = new MessageVO();
        vo.setId(String.valueOf(message.getId()));
        vo.setMsgType(message.getMsgType());
        MessageTypeEnum typeEnum = MessageTypeEnum.getByCode(message.getMsgType());
        vo.setMsgTypeLabel(typeEnum != null ? typeEnum.getLabel() : message.getMsgType());
        vo.setTitle(message.getTitle());
        vo.setContent(message.getContent());
        vo.setSenderId(message.getSenderId());
        vo.setSenderName(message.getSenderName());
        vo.setProcessInstanceId(message.getProcessInstanceId());
        vo.setProcessName(message.getProcessName());
        vo.setTaskId(message.getTaskId());
        vo.setIsRead(message.getIsRead());
        vo.setCreateTime(message.getCreateTime());
        return vo;
    }
}
