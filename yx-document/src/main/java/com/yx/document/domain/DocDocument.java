package com.yx.document.domain;

import com.yx.common.core.web.domain.BaseEntity;

/**
 * 云文档对象 doc_document
 *
 * @author yx
 */
public class DocDocument extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 文档ID */
    private Long id;

    /** 文档标题 */
    private String title;

    /** 文档类型：1=文档 2=表格 3=演示 */
    private Integer docType;

    /** 所属文件夹ID，0=根目录 */
    private Long folderId;

    /** MinIO中文档内容存储key */
    private String contentKey;

    /** 文档大小（字节） */
    private Long fileSize;

    /** 创建者ID */
    private Long creatorId;

    /** 创建者姓名 */
    private String creatorName;

    /** 最后修改者ID */
    private Long updaterId;

    /** 最后修改者姓名 */
    private String updaterName;

    /** 是否收藏：0=否 1=是 */
    private Integer isStar;

    /** 是否删除：0=否 1=是 */
    private Integer isDeleted;

    /** 租户ID */
    private Long tenantId;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public Integer getDocType()
    {
        return docType;
    }

    public void setDocType(Integer docType)
    {
        this.docType = docType;
    }

    public Long getFolderId()
    {
        return folderId;
    }

    public void setFolderId(Long folderId)
    {
        this.folderId = folderId;
    }

    public String getContentKey()
    {
        return contentKey;
    }

    public void setContentKey(String contentKey)
    {
        this.contentKey = contentKey;
    }

    public Long getFileSize()
    {
        return fileSize;
    }

    public void setFileSize(Long fileSize)
    {
        this.fileSize = fileSize;
    }

    public Long getCreatorId()
    {
        return creatorId;
    }

    public void setCreatorId(Long creatorId)
    {
        this.creatorId = creatorId;
    }

    public String getCreatorName()
    {
        return creatorName;
    }

    public void setCreatorName(String creatorName)
    {
        this.creatorName = creatorName;
    }

    public Long getUpdaterId()
    {
        return updaterId;
    }

    public void setUpdaterId(Long updaterId)
    {
        this.updaterId = updaterId;
    }

    public String getUpdaterName()
    {
        return updaterName;
    }

    public void setUpdaterName(String updaterName)
    {
        this.updaterName = updaterName;
    }

    public Integer getIsStar()
    {
        return isStar;
    }

    public void setIsStar(Integer isStar)
    {
        this.isStar = isStar;
    }

    public Integer getIsDeleted()
    {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted)
    {
        this.isDeleted = isDeleted;
    }

    public Long getTenantId()
    {
        return tenantId;
    }

    public void setTenantId(Long tenantId)
    {
        this.tenantId = tenantId;
    }

    @Override
    public String toString()
    {
        return "DocDocument{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", docType=" + docType +
                ", folderId=" + folderId +
                ", contentKey='" + contentKey + '\'' +
                ", fileSize=" + fileSize +
                ", creatorId=" + creatorId +
                ", creatorName='" + creatorName + '\'' +
                ", isDeleted=" + isDeleted +
                '}';
    }
}
