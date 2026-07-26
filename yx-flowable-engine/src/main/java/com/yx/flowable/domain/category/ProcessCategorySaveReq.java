package com.yx.flowable.domain.category;

import jakarta.validation.constraints.NotBlank;

/**
 * 流程分类保存请求
 *
 * @author YX
 */
public class ProcessCategorySaveReq {

    @NotBlank(message = "分类名称不能为空")
    private String categoryName;

    @NotBlank(message = "分类编码不能为空")
    private String categoryCode;

    /** 父分类 ID，默认 0（顶级） */
    private Long parentId;

    private Integer sortOrder;

    /** 状态：normal / disabled */
    private String status;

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
}
