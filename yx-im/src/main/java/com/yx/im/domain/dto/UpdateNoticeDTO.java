package com.yx.im.domain.dto;

/**
 * 修改群公告请求
 *
 * @author Yx
 */
public class UpdateNoticeDTO
{
    /** 群公告内容（允许为空，表示清除公告） */
    private String notice;

    public String getNotice()
    {
        return notice;
    }

    public void setNotice(String notice)
    {
        this.notice = notice;
    }
}
