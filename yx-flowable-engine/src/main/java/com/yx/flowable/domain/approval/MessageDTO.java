package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 消息传输对象（本地定义，用于 Feign 调用 yx-system 消息服务）
 *
 * @author YX
 */
public class MessageDTO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 消息类型 */
    private String msgType;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 发送人ID */
    private Long senderId;

    /** 发送人姓名 */
    private String senderName;

    /** 接收人ID */
    private Long receiverId;

    /** 关联流程实例ID */
    private String processInstanceId;

    /** 流程名称 */
    private String processName;

    /** 关联任务ID */
    private String taskId;

    public String getMsgType()
    {
        return msgType;
    }

    public void setMsgType(String msgType)
    {
        this.msgType = msgType;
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

    public Long getReceiverId()
    {
        return receiverId;
    }

    public void setReceiverId(Long receiverId)
    {
        this.receiverId = receiverId;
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

    @Override
    public String toString()
    {
        return "MessageDTO{" +
                "msgType='" + msgType + '\'' +
                ", title='" + title + '\'' +
                ", receiverId=" + receiverId +
                ", processInstanceId='" + processInstanceId + '\'' +
                '}';
    }
}
