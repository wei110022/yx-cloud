package com.yx.flowable.domain.category;

import java.util.List;

/**
 * 流程分类响应对象（树形结构）
 *
 * @author YX
 */
public class ProcessCategoryVO {

    private Long id;
    private String categoryName;
    private String categoryCode;
    private Long parentId;
    private Integer sortOrder;
    private String status;
    private String createBy;
    private Long deptId;
    private String createTime;
    private Integer processCount;
    private List<ProcessCategoryVO> children;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public Integer getProcessCount() { return processCount; }
    public void setProcessCount(Integer processCount) { this.processCount = processCount; }

    public List<ProcessCategoryVO> getChildren() { return children; }
    public void setChildren(List<ProcessCategoryVO> children) { this.children = children; }
}
