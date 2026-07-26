package com.yx.im.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * IM会话表
 *
 * @author Yx
 */
@TableName("im_session")
public class ImSession
{
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话类型：single/group */
    private String sessionType;

    /** 群名/会话名 */
    private String name;

    /** 会话头像 */
    private String avatar;

    /** 群公告 */
    private String notice;

    /** 创建者/群主ID */
    private Long ownerId;

    /** 租户ID */
    private Long tenantId;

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

    public Long getTenantId()
    {
        return tenantId;
    }

    public void setTenantId(Long tenantId)
    {
        this.tenantId = tenantId;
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

    @Override
    public String toString()
    {
        return "ImSession{id=" + id + ", sessionType='" + sessionType + "', name='" + name + "', tenantId=" + tenantId + "}";
    }
}
