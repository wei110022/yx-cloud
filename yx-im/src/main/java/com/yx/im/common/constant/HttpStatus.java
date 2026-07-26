package com.yx.im.common.constant;

/**
 * 返回状态码
 *
 * @author Yx
 */
public class HttpStatus
{
    /** 操作成功 */
    public static final int SUCCESS = 200;

    /** 参数列表错误 */
    public static final int BAD_REQUEST = 400;

    /** 未授权 */
    public static final int UNAUTHORIZED = 401;

    /** 访问受限 */
    public static final int FORBIDDEN = 403;

    /** 资源未找到 */
    public static final int NOT_FOUND = 404;

    /** 系统内部错误 */
    public static final int ERROR = 500;

    /** 系统警告消息 */
    public static final int WARN = 601;

    private HttpStatus() {}
}
