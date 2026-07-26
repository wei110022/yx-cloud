package com.yx.flowable.domain.approval;

import java.io.Serializable;
import java.util.Date;

/**
 * 审批抄送记录实体
 *
 * @author YX
 */
public class FlowableCc implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 流程实例ID */
    private String processInstanceId;

    /** 流程定义Key */
    private String processDefinitionKey;

    /** 流程名称（冗余存储） */
    private String processName;

    /** 触发抄送的任务ID */
    private String taskId;

    /** 触发抄送的任务名称 */
    private String taskName;

    /** 被抄送人用户ID */
    private String userId;

    /** 抄送发起人（审批人）用户ID */
    private String senderId;

    /** 流程发起人用户ID */
    private String initiatorId;

    /** 抄送标题/摘要 */
    private String title;

    /** 是否已读（0未读 1已读） */
    private Integer isRead;

    /** 已读时间 */
    private Date readTime;

    /** 抄送时间 */
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProcessInstanceId() { return processInstanceId; }
    public void setProcessInstanceId(String processInstanceId) { this.processInstanceId = processInstanceId; }

    public String getProcessDefinitionKey() { return processDefinitionKey; }
    public void setProcessDefinitionKey(String processDefinitionKey) { this.processDefinitionKey = processDefinitionKey; }

    public String getProcessName() { return processName; }
    public void setProcessName(String processName) { this.processName = processName; }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }

    public String getInitiatorId() { return initiatorId; }
    public void setInitiatorId(String initiatorId) { this.initiatorId = initiatorId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Integer getIsRead() { return isRead; }
    public void setIsRead(Integer isRead) { this.isRead = isRead; }

    public Date getReadTime() { return readTime; }
    public void setReadTime(Date readTime) { this.readTime = readTime; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    @Override
    public String toString()
    {
        return "FlowableCc{" +
                "id=" + id +
                ", processInstanceId='" + processInstanceId + '\'' +
                ", userId='" + userId + '\'' +
                ", isRead=" + isRead +
                '}';
    }
}
