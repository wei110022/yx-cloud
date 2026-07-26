package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 修改本人在群内昵称请求
 *
 * @author Yx
 */
public class UpdateMemberNicknameDTO
{
    @NotBlank(message = "群昵称不能为空")
    private String nickname;

    public String getNickname()
    {
        return nickname;
    }

    public void setNickname(String nickname)
    {
        this.nickname = nickname;
    }
}
