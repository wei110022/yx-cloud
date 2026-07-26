package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 趋势统计数据点 VO
 * 
 * @author YX
 */
public class TrendPointVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 日期，格式 yyyy-MM-dd */
    private String date;

    /** 当日审批完成数 */
    private Long count;

    public String getDate()
    {
        return date;
    }

    public void setDate(String date)
    {
        this.date = date;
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
        return "TrendPointVO{" +
                "date='" + date + '\'' +
                ", count=" + count +
                '}';
    }
}
