package com.yx.flowable.domain.approval;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 最近审批动态 VO
 * 
 * @author YX
 */
public class ActivityVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 流程实例 ID */
    private String processInstanceId;

    /** 流程名称 */
    private String processName;

    /** 操作人 ID（Mapper 层返回，Service 层解析为 operatorName） */
    private String operatorId;

    /** 删除原因（Mapper 层返回，Service 层推断 actionType） */
    private String deleteReason;

    /** 操作人姓名 */
    private String operatorName;

    /** 操作类型（approve/reject/start/withdraw） */
    private String actionType;

    /** 审批意见 */
    private String comment;

    /** 操作时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;

    public String getProcessInstanceId()
    {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId)
    {
        this.processInstanceId = processInstanceId;
    }

    public String getProcessName()
    {
        return processName;
    }

    public void setProcessName(String processName)
    {
        this.processName = processName;
    }

    public String getOperatorId()
    {
        return operatorId;
    }

    public void setOperatorId(String operatorId)
    {
        this.operatorId = operatorId;
    }

    public String getDeleteReason()
    {
        return deleteReason;
    }

    public void setDeleteReason(String deleteReason)
    {
        this.deleteReason = deleteReason;
    }

    public String getOperatorName()
    {
        return operatorName;
    }

    public void setOperatorName(String operatorName)
    {
        this.operatorName = operatorName;
    }

    public String getActionType()
    {
        return actionType;
    }

    public void setActionType(String actionType)
    {
        this.actionType = actionType;
    }

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public Date getOperateTime()
    {
        return operateTime;
    }

    public void setOperateTime(Date operateTime)
    {
        this.operateTime = operateTime;
    }

    @Override
    public String toString()
    {
        return "ActivityVO{" +
                "processInstanceId='" + processInstanceId + '\'' +
                ", processName='" + processName + '\'' +
                ", operatorName='" + operatorName + '\'' +
                ", actionType='" + actionType + '\'' +
                '}';
    }
}
