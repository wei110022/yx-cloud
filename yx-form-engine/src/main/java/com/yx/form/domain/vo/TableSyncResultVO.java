package com.yx.form.domain.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 表结构同步结果
 *
 * @author YX
 */
public class TableSyncResultVO {

    /** 是否成功 */
    private boolean success;

    /** 错误信息列表（不兼容字段等） */
    private List<String> errors;

    /** 执行的 DDL 操作描述 */
    private List<String> operations;

    public TableSyncResultVO() {
        this.success = true;
        this.errors = new ArrayList<>();
        this.operations = new ArrayList<>();
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }

    public List<String> getOperations() {
        return operations;
    }

    public void setOperations(List<String> operations) {
        this.operations = operations;
    }

    public void addError(String error) {
        this.errors.add(error);
        this.success = false;
    }

    public void addOperation(String operation) {
        this.operations.add(operation);
    }
}
