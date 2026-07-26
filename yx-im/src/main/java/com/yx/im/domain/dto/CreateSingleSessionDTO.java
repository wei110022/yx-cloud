package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 创建单聊会话请求
 *
 * @author Yx
 */
public class CreateSingleSessionDTO
{
    /** 对方用户ID */
    @NotNull(message = "对方用户ID不能为空")
    private Long targetUserId;

    /** 对方用户名 */
    private String targetUserName;

    public Long getTargetUserId()
    {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId)
    {
        this.targetUserId = targetUserId;
    }

    public String getTargetUserName()
    {
        return targetUserName;
    }

    public void setTargetUserName(String targetUserName)
    {
        this.targetUserName = targetUserName;
    }
}
