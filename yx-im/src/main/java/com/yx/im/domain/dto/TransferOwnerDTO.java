package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 转让群主请求
 *
 * @author Yx
 */
public class TransferOwnerDTO
{
    @NotNull(message = "目标用户ID不能为空")
    private Long targetUserId;

    public Long getTargetUserId()
    {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId)
    {
        this.targetUserId = targetUserId;
    }
}
