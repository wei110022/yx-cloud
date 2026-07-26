package com.yx.document.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import com.yx.common.security.config.WebMvcConfig;

/**
 * 文档模块 WebMvc 配置
 * <p>
 * 继承通用 {@link WebMvcConfig}，仅在本模块额外放行 OnlyOffice 回调路径。
 * OnlyOffice Document Server 访问 /document/file/** 与 /document/callback/** 时
 * 携带的是 OnlyOffice 自身秘钥签名的 JWT，不应由系统 Token 拦截器校验。
 * <p>
 * 需配合 nacos 配置 spring.autoconfigure.exclude 排除通用 WebMvcConfig 的自动装配，
 * 避免两个拦截器同时注册。
 *
 * @author yx
 */
@Configuration
public class DocumentWebMvcConfig extends WebMvcConfig
{
    /** 本模块额外放行的路径（OnlyOffice 回调） */
    private static final String[] ONLYOFFICE_EXCLUDE_URLS = {
        "/login", "/logout", "/refresh",
        "/document/file/**",
        "/document/callback/**"
    };

    @Override
    public void addInterceptors(InterceptorRegistry registry)
    {
        registry.addInterceptor(getHeaderInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns(ONLYOFFICE_EXCLUDE_URLS)
                .order(-10);
    }
}
