package com.yx.system.message.domain;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 消息视图对象
 *
 * @author YX
 */
public class MessageVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 消息ID（Long→String，避免前端精度丢失） */
    private String id;

    /** 消息类型编码 */
    private String msgType;

    /** 消息类型中文标签 */
    private String msgTypeLabel;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 发送人ID */
    private Long senderId;

    /** 发送人姓名 */
    private String senderName;

    /** 关联流程实例ID */
    private String processInstanceId;

    /** 流程名称 */
    private String processName;

    /** 关联任务ID */
    private String taskId;

    /** 是否已读（0未读 1已读） */
    private Integer isRead;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public String getMsgType()
    {
        return msgType;
    }

    public void setMsgType(String msgType)
    {
        this.msgType = msgType;
    }

    public String getMsgTypeLabel()
    {
        return msgTypeLabel;
    }

    public void setMsgTypeLabel(String msgTypeLabel)
    {
        this.msgTypeLabel = msgTypeLabel;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public Long getSenderId()
    {
        return senderId;
    }

    public void setSenderId(Long senderId)
    {
        this.senderId = senderId;
    }

    public String getSenderName()
    {
        return senderName;
    }

    public void setSenderName(String senderName)
    {
        this.senderName = senderName;
    }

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

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public Integer getIsRead()
    {
        return isRead;
    }

    public void setIsRead(Integer isRead)
    {
        this.isRead = isRead;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    @Override
    public String toString()
    {
        return "MessageVO{" +
                "id='" + id + '\'' +
                ", msgType='" + msgType + '\'' +
                ", msgTypeLabel='" + msgTypeLabel + '\'' +
                ", title='" + title + '\'' +
                ", isRead=" + isRead +
                ", createTime=" + createTime +
                '}';
    }
}
