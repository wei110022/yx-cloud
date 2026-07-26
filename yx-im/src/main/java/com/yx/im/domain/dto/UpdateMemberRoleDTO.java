package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 设置/取消管理员请求
 *
 * @author Yx
 */
public class UpdateMemberRoleDTO
{
    /** 角色：admin / member */
    @NotBlank(message = "角色不能为空")
    private String role;

    public String getRole()
    {
        return role;
    }

    public void setRole(String role)
    {
        this.role = role;
    }
}
