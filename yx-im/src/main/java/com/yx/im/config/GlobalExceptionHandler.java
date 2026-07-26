package com.yx.im.config;

import com.yx.im.common.exception.BusinessException;
import com.yx.im.common.web.domain.AjaxResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理
 *
 * @author Yx
 */
@RestControllerAdvice
public class GlobalExceptionHandler
{
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public AjaxResult handleValidation(MethodArgumentNotValidException e)
    {
        String message = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return AjaxResult.error(message);
    }

    @ExceptionHandler(BindException.class)
    public AjaxResult handleBind(BindException e)
    {
        String message = e.getAllErrors().get(0).getDefaultMessage();
        return AjaxResult.error(message);
    }

    /**
     * 业务异常（预期内的校验失败），warn 级别、不打堆栈
     */
    @ExceptionHandler(BusinessException.class)
    public AjaxResult handleBusiness(BusinessException e)
    {
        log.warn("业务异常: {}", e.getMessage());
        return AjaxResult.error(e.getMessage());
    }

    @ExceptionHandler(RuntimeException.class)
    public AjaxResult handleRuntime(RuntimeException e)
    {
        log.error("运行时异常: {}", e.getMessage(), e);
        return AjaxResult.error(e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public AjaxResult handleException(Exception e)
    {
        log.error("系统异常: {}", e.getMessage(), e);
        return AjaxResult.error("系统异常，请联系管理员");
    }
}
