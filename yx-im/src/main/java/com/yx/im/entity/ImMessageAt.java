package com.yx.im.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * IM消息@提醒表
 *
 * @author Yx
 */
@TableName("im_message_at")
public class ImMessageAt
{
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 消息ID */
    private Long messageId;

    /** 会话ID */
    private Long sessionId;

    /** 被@的用户ID */
    private Long atUserId;

    /** 被@的用户名 */
    private String atUserName;

    /** @类型：normal=普通@, reply_required=需要回复 */
    private String atType;

    /** 是否已回复：0=未回复 1=已回复 */
    private Integer replied;

    /** 回复的消息ID */
    private Long replyMsgId;

    private LocalDateTime createTime;

    /** 租户ID */
    private Long tenantId;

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

    public Long getAtUserId()
    {
        return atUserId;
    }

    public void setAtUserId(Long atUserId)
    {
        this.atUserId = atUserId;
    }

    public String getAtUserName()
    {
        return atUserName;
    }

    public void setAtUserName(String atUserName)
    {
        this.atUserName = atUserName;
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

    public LocalDateTime getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime)
    {
        this.createTime = createTime;
    }

    public Long getTenantId()
    {
        return tenantId;
    }

    public void setTenantId(Long tenantId)
    {
        this.tenantId = tenantId;
    }

    @Override
    public String toString()
    {
        return "ImMessageAt{id=" + id + ", messageId=" + messageId + ", atUserId=" + atUserId + ", atType='" + atType + "'}";
    }
}
