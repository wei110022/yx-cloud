package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 添加成员请求
 *
 * @author Yx
 */
public class AddMemberDTO
{
    /** 成员列表 */
    @NotEmpty(message = "成员列表不能为空")
    private List<CreateGroupSessionDTO.MemberInfo> members;

    public List<CreateGroupSessionDTO.MemberInfo> getMembers()
    {
        return members;
    }

    public void setMembers(List<CreateGroupSessionDTO.MemberInfo> members)
    {
        this.members = members;
    }
}
