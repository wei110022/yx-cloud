package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 附件 VO
 * 
 * @author YX
 */
public class AttachmentVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 文件名 */
    private String fileName;

    /** 文件下载地址 */
    private String fileUrl;

    public String getFileName()
    {
        return fileName;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    public String getFileUrl()
    {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl)
    {
        this.fileUrl = fileUrl;
    }

    @Override
    public String toString()
    {
        return "AttachmentVO{" +
                "fileName='" + fileName + '\'' +
                ", fileUrl='" + fileUrl + '\'' +
                '}';
    }
}
