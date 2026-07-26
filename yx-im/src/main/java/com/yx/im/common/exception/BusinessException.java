package com.yx.im.common.exception;

/**
 * 业务异常（预期内的业务校验失败，如权限不足、参数不合法等）。
 * 与 RuntimeException 区分：全局处理器对 BusinessException 只记 warn 且不打堆栈。
 *
 * @author Yx
 */
public class BusinessException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    public BusinessException(String message)
    {
        super(message);
    }

    public BusinessException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
