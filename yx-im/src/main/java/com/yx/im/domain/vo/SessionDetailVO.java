package com.yx.im.domain.vo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 群聊详情视图
 *
 * @author Yx
 */
public class SessionDetailVO
{
    private Long id;
    private String sessionType;
    private String name;
    private String avatar;
    private String notice;
    private Long ownerId;
    private String ownerName;
    private Integer memberCount;
    private List<MemberVO> members;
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

    public String getNotice()
    {
        return notice;
    }

    public void setNotice(String notice)
    {
        this.notice = notice;
    }

    public Long getOwnerId()
    {
        return ownerId;
    }

    public void setOwnerId(Long ownerId)
    {
        this.ownerId = ownerId;
    }

    public String getOwnerName()
    {
        return ownerName;
    }

    public void setOwnerName(String ownerName)
    {
        this.ownerName = ownerName;
    }

    public Integer getMemberCount()
    {
        return memberCount;
    }

    public void setMemberCount(Integer memberCount)
    {
        this.memberCount = memberCount;
    }

    public List<MemberVO> getMembers()
    {
        return members;
    }

    public void setMembers(List<MemberVO> members)
    {
        this.members = members;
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
