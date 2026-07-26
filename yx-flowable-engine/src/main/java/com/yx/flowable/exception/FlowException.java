package com.yx.flowable.exception;

/**
 * 流程操作业务异常
 *
 * @author YX
 */
public class FlowException extends RuntimeException {

    public FlowException(String message) {
        super(message);
    }

    public FlowException(String message, Throwable cause) {
        super(message, cause);
    }
}
