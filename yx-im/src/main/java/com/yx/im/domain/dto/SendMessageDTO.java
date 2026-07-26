package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * 发送消息请求
 *
 * @author Yx
 */
public class SendMessageDTO
{
    /** 会话ID */
    @NotNull(message = "会话ID不能为空")
    private Long sessionId;

    /** 内容类型：text/image/file */
    @NotBlank(message = "内容类型不能为空")
    private String contentType;

    /** 消息内容（text 类型必填） */
    private String content;

    /** 扩展数据JSON（image/file 类型存储文件元数据） */
    private String extra;

    /** 引用的消息ID（回复消息时传入） */
    private Long replyMsgId;

    /** @的用户列表 */
    private List<AtInfo> atList;

    public Long getSessionId()
    {
        return sessionId;
    }

    public void setSessionId(Long sessionId)
    {
        this.sessionId = sessionId;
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

    public List<AtInfo> getAtList()
    {
        return atList;
    }

    public void setAtList(List<AtInfo> atList)
    {
        this.atList = atList;
    }

    /**
     * @提醒信息
     */
    public static class AtInfo
    {
        /** 被@的用户ID */
        private Long userId;

        /** 被@的用户名 */
        private String userName;

        /** @类型：normal=普通@, reply_required=需要回复（类似钉钉DING） */
        private String atType;

        public Long getUserId()
        {
            return userId;
        }

        public void setUserId(Long userId)
        {
            this.userId = userId;
        }

        public String getUserName()
        {
            return userName;
        }

        public void setUserName(String userName)
        {
            this.userName = userName;
        }

        public String getAtType()
        {
            return atType;
        }

        public void setAtType(String atType)
        {
            this.atType = atType;
        }
    }
}
