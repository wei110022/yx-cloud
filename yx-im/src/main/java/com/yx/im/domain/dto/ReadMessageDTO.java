package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 标记已读请求
 *
 * @author Yx
 */
public class ReadMessageDTO
{
    /** 会话ID */
    @NotNull(message = "会话ID不能为空")
    private Long sessionId;

    /** 已读到的消息ID */
    @NotNull(message = "消息ID不能为空")
    private Long messageId;

    public Long getSessionId()
    {
        return sessionId;
    }

    public void setSessionId(Long sessionId)
    {
        this.sessionId = sessionId;
    }

    public Long getMessageId()
    {
        return messageId;
    }

    public void setMessageId(Long messageId)
    {
        this.messageId = messageId;
    }
}
