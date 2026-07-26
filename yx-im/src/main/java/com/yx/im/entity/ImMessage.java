package com.yx.im.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * IM消息表
 *
 * @author Yx
 */
@TableName("im_message")
public class ImMessage
{
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话ID */
    private Long sessionId;

    /** 发送者类型：user/bot/visitor/system */
    private String senderType;

    /** 发送者ID */
    private Long senderId;

    /** 发送者显示名 */
    private String senderName;

    /** 内容类型：text/image/file/system */
    private String contentType;

    /** 消息文本内容 */
    private String content;

    /** 扩展数据JSON */
    private String extra;

    /** 引用的消息ID（回复消息） */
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

    public Long getSessionId()
    {
        return sessionId;
    }

    public void setSessionId(Long sessionId)
    {
        this.sessionId = sessionId;
    }

    public String getSenderType()
    {
        return senderType;
    }

    public void setSenderType(String senderType)
    {
        this.senderType = senderType;
    }

    public Long getSenderId()
    {
        return senderId;
    }

    public void setSenderId(Long senderId)
    {
        this.senderId = senderId;
    }

    public String getSenderName()
    {
        return senderName;
    }

    public void setSenderName(String senderName)
    {
        this.senderName = senderName;
    }

    public String getContentType()
    {
        return contentType;
    }

    public void setContentType(String contentType)
    {
        this.contentType = contentType;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getExtra()
    {
        return extra;
    }

    public void setExtra(String extra)
    {
        this.extra = extra;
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
        return "ImMessage{id=" + id + ", sessionId=" + sessionId + ", contentType='" + contentType + "', senderId=" + senderId + "}";
    }
}
