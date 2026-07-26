package com.yx.im.domain.vo;

import java.time.LocalDateTime;

/**
 * @提醒消息视图（我被@的消息列表）
 *
 * @author Yx
 */
public class AtMessageVO
{
    private Long id;
    private Long messageId;
    private Long sessionId;
    private String sessionName;
    private String atType;
    private Integer replied;
    private Long replyMsgId;

    /** 消息内容 */
    private String content;
    private String senderName;
    private LocalDateTime createTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getMessageId()
    {
        return messageId;
    }

    public void setMessageId(Long messageId)
    {
        this.messageId = messageId;
    }

    public Long getSessionId()
    {
        return sessionId;
    }

    public void setSessionId(Long sessionId)
    {
        this.sessionId = sessionId;
    }

    public String getSessionName()
    {
        return sessionName;
    }

    public void setSessionName(String sessionName)
    {
        this.sessionName = sessionName;
    }

    public String getAtType()
    {
        return atType;
    }

    public void setAtType(String atType)
    {
        this.atType = atType;
    }

    public Integer getReplied()
    {
        return replied;
    }

    public void setReplied(Integer replied)
    {
        this.replied = replied;
    }

    public Long getReplyMsgId()
    {
        return replyMsgId;
    }

    public void setReplyMsgId(Long replyMsgId)
    {
        this.replyMsgId = replyMsgId;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getSenderName()
    {
        return senderName;
    }

    public void setSenderName(String senderName)
    {
        this.senderName = senderName;
    }

    public LocalDateTime getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime)
    {
        this.createTime = createTime;
    }
}
