package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 禁言请求
 *
 * @author Yx
 */
public class MuteMemberDTO
{
    /** 被禁言的用户ID */
    @NotNull(message = "用户ID不能为空")
    private Long memberId;

    /** 禁言时长（分钟），0=解除禁言 */
    @NotNull(message = "禁言时长不能为空")
    private Integer duration;

    public Long getMemberId()
    {
        return memberId;
    }

    public void setMemberId(Long memberId)
    {
        this.memberId = memberId;
    }

    public Integer getDuration()
    {
        return duration;
    }

    public void setDuration(Integer duration)
    {
        this.duration = duration;
    }
}
