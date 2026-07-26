package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 审批记录 VO
 * 
 * @author YX
 */
public class CommentVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 评论 ID */
    private String id;

    /** 审批人 */
    private String userId;

    /** 审批人姓名 */
    private String userName;

    /** 审批时间 */
    private String time;
    
    /** 创建时间 */
    private String createTime;

    /** 审批动作：通过/退回/转办等 */
    private String action;

    /** 审批意见 */
    private String message;
    
    /** 审批意见（兼容） */
    private String comment;

    /** 任务 ID */
    private String taskId;

    /** 任务名称 */
    private String taskName;
    
    /** 流程实例 ID */
    private String processInstanceId;

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public String getUserId()
    {
        return userId;
    }

    public void setUserId(String userId)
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

    public String getTime()
    {
        return time;
    }

    public void setTime(String time)
    {
        this.time = time;
    }

    public String getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(String createTime)
    {
        this.createTime = createTime;
    }

    public String getAction()
    {
        return action;
    }

    public void setAction(String action)
    {
        this.action = action;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public String getTaskName()
    {
        return taskName;
    }

    public void setTaskName(String taskName)
    {
        this.taskName = taskName;
    }

    public String getProcessInstanceId()
    {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId)
    {
        this.processInstanceId = processInstanceId;
    }

    @Override
    public String toString()
    {
        return "CommentVO{" +
                "id='" + id + '\'' +
                ", userId='" + userId + '\'' +
                ", action='" + action + '\'' +
                ", comment='" + comment + '\'' +
                ", taskId='" + taskId + '\'' +
                '}';
    }
}
