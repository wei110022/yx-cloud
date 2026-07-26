package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 流程分组统计 VO
 * 
 * @author YX
 */
public class ProcessGroupVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 流程定义 Key */
    private String processDefinitionKey;

    /** 流程名称 */
    private String processName;

    /** 分类 ID */
    private String categoryId;

    /** 任务数量 */
    private Long count;

    public String getProcessDefinitionKey()
    {
        return processDefinitionKey;
    }

    public void setProcessDefinitionKey(String processDefinitionKey)
    {
        this.processDefinitionKey = processDefinitionKey;
    }

    public String getProcessName()
    {
        return processName;
    }

    public void setProcessName(String processName)
    {
        this.processName = processName;
    }

    public String getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(String categoryId)
    {
        this.categoryId = categoryId;
    }

    public Long getCount()
    {
        return count;
    }

    public void setCount(Long count)
    {
        this.count = count;
    }

    @Override
    public String toString()
    {
        return "ProcessGroupVO{" +
                "processDefinitionKey='" + processDefinitionKey + '\'' +
                ", processName='" + processName + '\'' +
                ", count=" + count +
                '}';
    }
}
