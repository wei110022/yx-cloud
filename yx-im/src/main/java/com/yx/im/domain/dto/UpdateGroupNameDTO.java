package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 修改群名请求
 *
 * @author Yx
 */
public class UpdateGroupNameDTO
{
    @NotBlank(message = "群名称不能为空")
    private String name;

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }
}
