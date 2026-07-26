package com.yx.im.domain.vo;

import java.time.LocalDateTime;

/**
 * 群成员视图
 *
 * @author Yx
 */
public class MemberVO
{
    private Long id;
    private Long memberId;
    private String memberName;
    private String memberType;
    private String role;
    private LocalDateTime muteUntil;
    private LocalDateTime joinTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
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

    public String getMemberType()
    {
        return memberType;
    }

    public void setMemberType(String memberType)
    {
        this.memberType = memberType;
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

    public LocalDateTime getJoinTime()
    {
        return joinTime;
    }

    public void setJoinTime(LocalDateTime joinTime)
    {
        this.joinTime = joinTime;
    }
}
