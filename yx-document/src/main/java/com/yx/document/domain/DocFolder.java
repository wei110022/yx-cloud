package com.yx.document.domain;

import com.yx.common.core.web.domain.BaseEntity;

/**
 * 文档文件夹对象 doc_folder
 *
 * @author yx
 */
public class DocFolder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 文件夹ID */
    private Long id;

    /** 文件夹名称 */
    private String name;

    /** 父级文件夹ID，0=顶级 */
    private Long parentId;

    /** 排序号 */
    private Integer sortOrder;

    /** 创建者ID */
    private Long creatorId;

    /** 创建者姓名 */
    private String creatorName;

    /** 是否删除：0=否 1=是 */
    private Integer isDeleted;

    /** 可见范围：public=公共 personal=个人 dept=部门 */
    private String scope;

    /** 部门ID（scope=dept时有值） */
    private Long deptId;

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

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public Long getParentId()
    {
        return parentId;
    }

    public void setParentId(Long parentId)
    {
        this.parentId = parentId;
    }

    public Integer getSortOrder()
    {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder)
    {
        this.sortOrder = sortOrder;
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

    public Integer getIsDeleted()
    {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted)
    {
        this.isDeleted = isDeleted;
    }

    public String getScope()
    {
        return scope;
    }

    public void setScope(String scope)
    {
        this.scope = scope;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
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
        return "DocFolder{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", parentId=" + parentId +
                ", sortOrder=" + sortOrder +
                ", creatorId=" + creatorId +
                '}';
    }
}
