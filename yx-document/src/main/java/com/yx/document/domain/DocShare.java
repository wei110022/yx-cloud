package com.yx.document.domain;

import com.yx.common.core.web.domain.BaseEntity;

/**
 * 文档分享记录对象 doc_share
 *
 * @author yx
 */
public class DocShare extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 分享ID */
    private Long id;

    /** 文档ID */
    private Long documentId;

    /** 被分享用户ID */
    private Long userId;

    /** 被分享用户姓名 */
    private String userName;

    /** 权限：1=只读 2=可编辑 */
    private Integer permission;

    /** 分享者ID */
    private Long sharerId;

    /** 分享者姓名 */
    private String sharerName;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getDocumentId()
    {
        return documentId;
    }

    public void setDocumentId(Long documentId)
    {
        this.documentId = documentId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public Integer getPermission()
    {
        return permission;
    }

    public void setPermission(Integer permission)
    {
        this.permission = permission;
    }

    public Long getSharerId()
    {
        return sharerId;
    }

    public void setSharerId(Long sharerId)
    {
        this.sharerId = sharerId;
    }

    public String getSharerName()
    {
        return sharerName;
    }

    public void setSharerName(String sharerName)
    {
        this.sharerName = sharerName;
    }

    @Override
    public String toString()
    {
        return "DocShare{" +
                "id=" + id +
                ", documentId=" + documentId +
                ", userId=" + userId +
                ", permission=" + permission +
                '}';
    }
}
