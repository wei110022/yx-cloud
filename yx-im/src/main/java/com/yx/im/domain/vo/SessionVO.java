package com.yx.im.domain.vo;

import java.time.LocalDateTime;

/**
 * 会话列表视图
 *
 * @author Yx
 */
public class SessionVO
{
    private Long id;
    private String sessionType;
    private String name;
    private String avatar;
    private Long ownerId;

    /** 最后一条消息内容 */
    private String lastMessage;

    /** 最后一条消息时间 */
    private LocalDateTime lastMessageTime;

    /** 最后一条消息的内容类型 */
    private String lastContentType;

    /** 未读数 */
    private Long unreadCount;

    /** 群成员数（单聊为2，群聊为实际人数） */
    private Integer memberCount;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getSessionType()
    {
        return sessionType;
    }

    public void setSessionType(String sessionType)
    {
        this.sessionType = sessionType;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getAvatar()
    {
        return avatar;
    }

    public void setAvatar(String avatar)
    {
        this.avatar = avatar;
    }

    public Long getOwnerId()
    {
        return ownerId;
    }

    public void setOwnerId(Long ownerId)
    {
        this.ownerId = ownerId;
    }

    public String getLastMessage()
    {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage)
    {
        this.lastMessage = lastMessage;
    }

    public LocalDateTime getLastMessageTime()
    {
        return lastMessageTime;
    }

    public void setLastMessageTime(LocalDateTime lastMessageTime)
    {
        this.lastMessageTime = lastMessageTime;
    }

    public String getLastContentType()
    {
        return lastContentType;
    }

    public void setLastContentType(String lastContentType)
    {
        this.lastContentType = lastContentType;
    }

    public Long getUnreadCount()
    {
        return unreadCount;
    }

    public void setUnreadCount(Long unreadCount)
    {
        this.unreadCount = unreadCount;
    }

    public Integer getMemberCount()
    {
        return memberCount;
    }

    public void setMemberCount(Integer memberCount)
    {
        this.memberCount = memberCount;
    }

    public LocalDateTime getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime)
    {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime)
    {
        this.updateTime = updateTime;
    }
}
