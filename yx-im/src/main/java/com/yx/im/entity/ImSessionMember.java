package com.yx.im.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * IM会话成员表
 *
 * @author Yx
 */
@TableName("im_session_member")
public class ImSessionMember
{
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话ID */
    private Long sessionId;

    /** 成员类型：user/bot/visitor */
    private String memberType;

    /** 成员ID */
    private Long memberId;

    /** 成员显示名 */
    private String memberName;

    /** 角色：owner/admin/member */
    private String role;

    /** 禁言截止时间 */
    private LocalDateTime muteUntil;

    /** 已读消息位置 */
    private Long lastReadMsgId;

    /** 加入时间 */
    private LocalDateTime joinTime;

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

    public String getMemberType()
    {
        return memberType;
    }

    public void setMemberType(String memberType)
    {
        this.memberType = memberType;
    }

    public Long getMemberId()
    {
        return memberId;
    }

    public void setMemberId(Long memberId)
    {
        this.memberId = memberId;
    }

    public String getMemberName()
    {
        return memberName;
    }

    public void setMemberName(String memberName)
    {
        this.memberName = memberName;
    }

    public String getRole()
    {
        return role;
    }

    public void setRole(String role)
    {
        this.role = role;
    }

    public LocalDateTime getMuteUntil()
    {
        return muteUntil;
    }

    public void setMuteUntil(LocalDateTime muteUntil)
    {
        this.muteUntil = muteUntil;
    }

    public Long getLastReadMsgId()
    {
        return lastReadMsgId;
    }

    public void setLastReadMsgId(Long lastReadMsgId)
    {
        this.lastReadMsgId = lastReadMsgId;
    }

    public LocalDateTime getJoinTime()
    {
        return joinTime;
    }

    public void setJoinTime(LocalDateTime joinTime)
    {
        this.joinTime = joinTime;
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
        return "ImSessionMember{id=" + id + ", sessionId=" + sessionId + ", memberId=" + memberId + ", role='" + role + "'}";
    }
}
