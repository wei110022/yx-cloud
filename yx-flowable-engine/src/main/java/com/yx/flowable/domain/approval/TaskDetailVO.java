package com.yx.flowable.domain.approval;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 任务详情 VO
 * 
 * @author YX
 */
public class TaskDetailVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 任务 ID */
    private String taskId;

    /** 流程实例 ID */
    private String processInstanceId;

    /** 流程定义 ID */
    private String processDefinitionId;

    /** 流程名称 */
    private String processName;

    /** 发起人 */
    private String initiator;

    /** 发起人中文名称 */
    private String initiatorName;

    /** 发起时间 */
    private String startTime;

    /** 当前状态 */
    private String status;

    /** 当前节点 */
    private String currentTaskName;

    /** 表单 Schema */
    private Map<String, Object> formSchema;

    /** 表单数据 */
    private Map<String, Object> formData;

    /** 字段权限 */
    private Map<String, String> fieldPermissions;

    /** 流程节点列表 */
    private List<ProcessNodeVO> processNodes;

    /** 审批记录 */
    private List<CommentVO> comments;

    /** 按钮配置 */
    private List<ButtonConfigVO> buttons;

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public String getProcessInstanceId()
    {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId)
    {
        this.processInstanceId = processInstanceId;
    }

    public String getProcessDefinitionId()
    {
        return processDefinitionId;
    }

    public void setProcessDefinitionId(String processDefinitionId)
    {
        this.processDefinitionId = processDefinitionId;
    }

    public String getProcessName()
    {
        return processName;
    }

    public void setProcessName(String processName)
    {
        this.processName = processName;
    }

    public String getInitiator()
    {
        return initiator;
    }

    public void setInitiator(String initiator)
    {
        this.initiator = initiator;
    }

    public String getInitiatorName()
    {
        return initiatorName;
    }

    public void setInitiatorName(String initiatorName)
    {
        this.initiatorName = initiatorName;
    }

    public String getStartTime()
    {
        return startTime;
    }

    public void setStartTime(String startTime)
    {
        this.startTime = startTime;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getCurrentTaskName()
    {
        return currentTaskName;
    }

    public void setCurrentTaskName(String currentTaskName)
    {
        this.currentTaskName = currentTaskName;
    }

    public Map<String, Object> getFormSchema()
    {
        return formSchema;
    }

    public void setFormSchema(Map<String, Object> formSchema)
    {
        this.formSchema = formSchema;
    }

    public Map<String, Object> getFormData()
    {
        return formData;
    }

    public void setFormData(Map<String, Object> formData)
    {
        this.formData = formData;
    }

    public Map<String, String> getFieldPermissions()
    {
        return fieldPermissions;
    }

    public void setFieldPermissions(Map<String, String> fieldPermissions)
    {
        this.fieldPermissions = fieldPermissions;
    }

    public List<ProcessNodeVO> getProcessNodes()
    {
        return processNodes;
    }

    public void setProcessNodes(List<ProcessNodeVO> processNodes)
    {
        this.processNodes = processNodes;
    }

    public List<CommentVO> getComments()
    {
        return comments;
    }

    public void setComments(List<CommentVO> comments)
    {
        this.comments = comments;
    }

    public List<ButtonConfigVO> getButtons()
    {
        return buttons;
    }

    public void setButtons(List<ButtonConfigVO> buttons)
    {
        this.buttons = buttons;
    }

    @Override
    public String toString()
    {
        return "TaskDetailVO{" +
                "taskId='" + taskId + '\'' +
                ", processInstanceId='" + processInstanceId + '\'' +
                ", processName='" + processName + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
