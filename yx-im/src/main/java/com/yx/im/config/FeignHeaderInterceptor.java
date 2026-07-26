package com.yx.im.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import feign.RequestInterceptor;

/**
 * Feign 请求头透传配置。
 * 将当前请求中网关注入的公共 header（用户ID/用户名/租户ID等）透传到 Feign 出站请求，
 * 防止跨服务调用时身份信息丢失。
 *
 * @author YX
 */
@Configuration
public class FeignHeaderInterceptor
{
    /** 需要透传的 header 名（与网关契约一致） */
    private static final String[] FORWARD_HEADERS = {
            "user_id", "username", "user_key", "dept_id", "dept_name",
            "X-Tenant-Id", "Authorization", "from-source"
    };

    @Bean
    public RequestInterceptor headerForwardInterceptor()
    {
        return requestTemplate ->
        {
            HttpServletRequest request = getRequest();
            if (request == null)
            {
                return;
            }
            for (String headerName : FORWARD_HEADERS)
            {
                // from-source 由下方统一强制为 inner，跳过入站透传
                if ("from-source".equals(headerName))
                {
                    continue;
                }
                String value = request.getHeader(headerName);
                if (value != null && !value.isEmpty())
                {
                    requestTemplate.header(headerName, value);
                }
            }
            // 标记为内部服务调用，使被调服务的 @InnerAuth 接口放行
            requestTemplate.header("from-source", "inner");
        };
    }

    private HttpServletRequest getRequest()
    {
        try
        {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attrs != null ? attrs.getRequest() : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }
}
