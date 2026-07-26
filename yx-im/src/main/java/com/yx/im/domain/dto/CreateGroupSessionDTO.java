package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 创建群聊会话请求
 *
 * @author Yx
 */
public class CreateGroupSessionDTO
{
    /** 群名称 */
    @NotBlank(message = "群名称不能为空")
    private String name;

    /** 群成员ID列表 */
    @NotEmpty(message = "群成员不能为空")
    private List<MemberInfo> members;

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public List<MemberInfo> getMembers()
    {
        return members;
    }

    public void setMembers(List<MemberInfo> members)
    {
        this.members = members;
    }

    /**
     * 成员信息
     */
    public static class MemberInfo
    {
        private Long userId;
        private String userName;

        public Long getUserId()
        {
            return userId;
        }

        public void setUserId(Long userId)
        {
            this.userId = userId;
        }

        public String getUserName()
        {
            return userName;
        }

        public void setUserName(String userName)
        {
            this.userName = userName;
        }
    }
}
