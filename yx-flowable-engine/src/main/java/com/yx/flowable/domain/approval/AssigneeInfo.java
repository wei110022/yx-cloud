package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 会签处理人信息
 * 
 * @author YX
 */
public class AssigneeInfo implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 系统用户名 */
    private String userName;

    /** 中文名称 */
    private String nickName;

    /** 状态：completed / active */
    private String status;

    /** 处理时间（格式化后） */
    private String endTime;

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public String getNickName()
    {
        return nickName;
    }

    public void setNickName(String nickName)
    {
        this.nickName = nickName;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getEndTime()
    {
        return endTime;
    }

    public void setEndTime(String endTime)
    {
        this.endTime = endTime;
    }

    @Override
    public String toString()
    {
        return "AssigneeInfo{" +
                "userName='" + userName + '\'' +
                ", nickName='" + nickName + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
