package com.yx.flowable.domain.approval;

import java.io.Serializable;
import java.util.List;

/**
 * 分类统计 VO
 * 
 * @author YX
 */
public class CategoryStatsVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 分类类型：TODO/DONE/CC/MY_STARTED/MY_DRAFT */
    private String type;

    /** 分类名称 */
    private String name;

    /** 总数量 */
    private Long totalCount;

    /** 流程分组列表 */
    private List<ProcessGroupVO> groups;

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public Long getTotalCount()
    {
        return totalCount;
    }

    public void setTotalCount(Long totalCount)
    {
        this.totalCount = totalCount;
    }

    public List<ProcessGroupVO> getGroups()
    {
        return groups;
    }

    public void setGroups(List<ProcessGroupVO> groups)
    {
        this.groups = groups;
    }

    @Override
    public String toString()
    {
        return "CategoryStatsVO{" +
                "type='" + type + '\'' +
                ", name='" + name + '\'' +
                ", totalCount=" + totalCount +
                '}';
    }
}
