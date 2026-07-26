package com.yx.flowable.domain.approval;

import java.io.Serializable;
import java.util.List;

/**
 * 流程节点 VO
 * 
 * @author YX
 */
public class ProcessNodeVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 节点 ID */
    private String nodeId;

    /** 节点名称 */
    private String nodeName;

    /** 节点类型：startTask/end/userTask */
    private String nodeType;

    /** 处理人 */
    private String assignee;

    /** 处理人中文名称 */
    private String assigneeName;

    /** 审批附言 */
    private String comment;

    /** 审批动作 */
    private String action;

    /** 会签处理人列表 */
    private List<AssigneeInfo> assigneeList;

    /** 附件列表 */
    private List<AttachmentVO> attachments;

    /** 开始时间 */
    private String startTime;

    /** 处理时间 */
    private String endTime;

    /** 耗时 */
    private String duration;

    /** 节点状态：completed/active/pending */
    private String status;

    /** 审批记录列表（同一节点多次审批时有多条） */
    private List<ApprovalRecordVO> approvalRecords;

    public String getNodeId()
    {
        return nodeId;
    }

    public void setNodeId(String nodeId)
    {
        this.nodeId = nodeId;
    }

    public String getNodeName()
    {
        return nodeName;
    }

    public void setNodeName(String nodeName)
    {
        this.nodeName = nodeName;
    }

    public String getNodeType()
    {
        return nodeType;
    }

    public void setNodeType(String nodeType)
    {
        this.nodeType = nodeType;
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

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public String getAction()
    {
        return action;
    }

    public void setAction(String action)
    {
        this.action = action;
    }

    public List<AssigneeInfo> getAssigneeList()
    {
        return assigneeList;
    }

    public void setAssigneeList(List<AssigneeInfo> assigneeList)
    {
        this.assigneeList = assigneeList;
    }

    public List<AttachmentVO> getAttachments()
    {
        return attachments;
    }

    public void setAttachments(List<AttachmentVO> attachments)
    {
        this.attachments = attachments;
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

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public List<ApprovalRecordVO> getApprovalRecords()
    {
        return approvalRecords;
    }

    public void setApprovalRecords(List<ApprovalRecordVO> approvalRecords)
    {
        this.approvalRecords = approvalRecords;
    }

    @Override
    public String toString()
    {
        return "ProcessNodeVO{" +
                "nodeId='" + nodeId + '\'' +
                ", nodeName='" + nodeName + '\'' +
                ", nodeType='" + nodeType + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
