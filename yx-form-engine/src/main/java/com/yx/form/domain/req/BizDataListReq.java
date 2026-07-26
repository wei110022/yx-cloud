package com.yx.form.domain.req;

import java.util.Map;

/**
 * 通用数据列表查询请求
 *
 * @author YX
 */
public class BizDataListReq {

    /** 表单定义 ID */
    private Long formDefinitionId;

    /** 页码 */
    private Integer pageNum;

    /** 每页条数 */
    private Integer pageSize;

    /** 排序字段 */
    private String sortField;

    /** 排序方向：asc / desc */
    private String sortOrder;

    /** 筛选条件（fieldId: value） */
    private Map<String, String> filters;

    public Long getFormDefinitionId() {
        return formDefinitionId;
    }

    public void setFormDefinitionId(Long formDefinitionId) {
        this.formDefinitionId = formDefinitionId;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public String getSortField() {
        return sortField;
    }

    public void setSortField(String sortField) {
        this.sortField = sortField;
    }

    public String getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Map<String, String> getFilters() {
        return filters;
    }

    public void setFilters(Map<String, String> filters) {
        this.filters = filters;
    }
}
