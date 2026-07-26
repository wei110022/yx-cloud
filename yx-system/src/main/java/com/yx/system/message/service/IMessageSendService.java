package com.yx.system.message.service;

import java.util.List;
import com.yx.system.message.domain.MessageDTO;

/**
 * 消息发送 服务层
 *
 * @author YX
 */
public interface IMessageSendService
{
    /**
     * 发送单条消息：持久化 + 异步 WebSocket 推送
     *
     * @param messageDTO 消息传输对象
     */
    public void sendMessage(MessageDTO messageDTO);

    /**
     * 批量发送消息
     *
     * @param messageDTOList 消息传输对象列表
     */
    public void sendBatchMessage(List<MessageDTO> messageDTOList);
}
