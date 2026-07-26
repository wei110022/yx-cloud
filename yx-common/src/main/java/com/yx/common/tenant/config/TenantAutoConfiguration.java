package com.yx.common.tenant.config;

import org.mybatis.spring.boot.autoconfigure.ConfigurationCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.yx.common.tenant.interceptor.TenantLineInterceptor;

/**
 * 多租户自动配置。
 * 仅当 yx.tenant.enable=true 时装配隔离拦截器。
 *
 * @author YX
 */
@Configuration
@EnableConfigurationProperties(TenantProperties.class)
@ConditionalOnProperty(prefix = "yx.tenant", name = "enable", havingValue = "true")
public class TenantAutoConfiguration
{
    @Bean
    public TenantLineInterceptor tenantLineInterceptor(TenantProperties tenantProperties)
    {
        return new TenantLineInterceptor(tenantProperties);
    }

    /**
     * 将租户拦截器注册到 MyBatis Configuration（覆盖 dynamic-datasource 下所有 SqlSessionFactory）。
     */
    @Bean
    public ConfigurationCustomizer tenantConfigurationCustomizer(TenantLineInterceptor tenantLineInterceptor)
    {
        return configuration -> configuration.addInterceptor(tenantLineInterceptor);
    }
}
