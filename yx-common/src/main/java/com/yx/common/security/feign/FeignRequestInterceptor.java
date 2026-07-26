package com.yx.common.security.feign;

import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import com.yx.common.core.constant.SecurityConstants;
import com.yx.common.core.utils.ServletUtils;
import com.yx.common.core.utils.StringUtils;
import com.yx.common.core.utils.ip.IpUtils;
import feign.RequestInterceptor;
import feign.RequestTemplate;

/**
 * feign 请求拦截器
 * 
 * @author YX
 */
public class FeignRequestInterceptor implements RequestInterceptor
{
    @Override
    public void apply(RequestTemplate requestTemplate)
    {
        HttpServletRequest httpServletRequest = ServletUtils.getRequest();
        if (StringUtils.isNotNull(httpServletRequest))
        {
            Map<String, String> headers = ServletUtils.getHeaders(httpServletRequest);
            // 传递用户信息请求头，防止丢失
            String userId = headers.get(SecurityConstants.DETAILS_USER_ID);
            if (StringUtils.isNotEmpty(userId))
            {
                requestTemplate.header(SecurityConstants.DETAILS_USER_ID, userId);
            }
            String userKey = headers.get(SecurityConstants.USER_KEY);
            if (StringUtils.isNotEmpty(userKey))
            {
                requestTemplate.header(SecurityConstants.USER_KEY, userKey);
            }
            String userName = headers.get(SecurityConstants.DETAILS_USERNAME);
            if (StringUtils.isNotEmpty(userName))
            {
                requestTemplate.header(SecurityConstants.DETAILS_USERNAME, userName);
            }
            String authentication = headers.get(SecurityConstants.AUTHORIZATION_HEADER);
            if (StringUtils.isNotEmpty(authentication))
            {
                requestTemplate.header(SecurityConstants.AUTHORIZATION_HEADER, authentication);
            }

            // 传递租户ID，防止跨服务调用丢失租户上下文（与上方字段一致，直接从请求头透传，
            // 兼容 /login 等被拦截器排除、上下文未填充的匿名接口）
            String tenantId = headers.get(SecurityConstants.HEADER_TENANT_ID);
            if (StringUtils.isNotEmpty(tenantId))
            {
                requestTemplate.header(SecurityConstants.HEADER_TENANT_ID, tenantId);
            }

            // 配置客户端IP
            requestTemplate.header("X-Forwarded-For", IpUtils.getIpAddr());
        }
    }
}