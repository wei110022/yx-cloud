package com.yx.flowable.domain.flow;

/**
 * 减签参数
 *
 * @author YX
 */
public class DeleteMultiInstance extends AuthEntity {

    /** 要减签的执行 ID */
    private String executionId;

    public String getExecutionId() { return executionId; }
    public void setExecutionId(String executionId) { this.executionId = executionId; }
}
