package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 审批记录 VO（同一节点多次审批时有多条）
 *
 * @author YX
 */
public class ApprovalRecordVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 任务 ID */
    private String taskId;

    /** 审批人用户名 */
    private String assignee;

    /** 审批人中文名称 */
    private String assigneeName;

    /** 审批动作：approve/reject/withdraw/transfer/delegate/terminate/submit */
    private String action;

    /** 审批意见 */
    private String comment;

    /** 开始时间 */
    private String startTime;

    /** 结束时间 */
    private String endTime;

    /** 耗时（人类可读格式） */
    private String duration;

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public String getAssignee()
    {
        return assignee;
    }

    public void setAssignee(String assignee)
    {
        this.assignee = assignee;
    }

    public String getAssigneeName()
    {
        return assigneeName;
    }

    public void setAssigneeName(String assigneeName)
    {
        this.assigneeName = assigneeName;
    }

    public String getAction()
    {
        return action;
    }

    public void setAction(String action)
    {
        this.action = action;
    }

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public String getStartTime()
    {
        return startTime;
    }

    public void setStartTime(String startTime)
    {
        this.startTime = startTime;
    }

    public String getEndTime()
    {
        return endTime;
    }

    public void setEndTime(String endTime)
    {
        this.endTime = endTime;
    }

    public String getDuration()
    {
        return duration;
    }

    public void setDuration(String duration)
    {
        this.duration = duration;
    }

    @Override
    public String toString()
    {
        return "ApprovalRecordVO{" +
                "taskId='" + taskId + '\'' +
                ", assignee='" + assignee + '\'' +
                ", action='" + action + '\'' +
                ", comment='" + comment + '\'' +
                '}';
    }
}
