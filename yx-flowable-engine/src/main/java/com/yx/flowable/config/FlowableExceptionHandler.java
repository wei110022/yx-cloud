package com.yx.flowable.config;

import jakarta.servlet.http.HttpServletRequest;
import org.flowable.common.engine.api.FlowableException;
import org.flowable.common.engine.api.FlowableObjectNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.yx.flowable.common.constant.HttpStatus;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.exception.FlowException;

/**
 * Flowable 全局异常处理器
 *
 * @author Yx
 */
@RestControllerAdvice
public class FlowableExceptionHandler
{
    private static final Logger log = LoggerFactory.getLogger(FlowableExceptionHandler.class);

    @ExceptionHandler(FlowableException.class)
    public AjaxResult handleFlowableException(FlowableException e, HttpServletRequest request)
    {
        log.error("请求地址'{}',发生Flowable异常.", request.getRequestURI(), e);
        return AjaxResult.error(e.getMessage());
    }

    @ExceptionHandler(FlowableObjectNotFoundException.class)
    public AjaxResult handleNotFoundException(FlowableObjectNotFoundException e, HttpServletRequest request)
    {
        log.error("请求地址'{}',Flowable对象未找到.", request.getRequestURI(), e);
        return AjaxResult.error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(FlowException.class)
    public AjaxResult handleFlowException(FlowException e, HttpServletRequest request)
    {
        log.error("请求地址'{}',流程操作异常.", request.getRequestURI(), e);
        return AjaxResult.error(e.getMessage());
    }
}
