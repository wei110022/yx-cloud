package com.yx.flowable.design.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;

/**
 * Spring Security 配置 - 全部放行
 * <p>
 * Flowable 6.8 Modeler 硬依赖 Spring Security，无法排除。
 * 通过最高优先级配置全部放行所有请求，禁用 CSRF 和 frameOptions。
 *
 * @author Yx
 */
@Configuration
@Order(-1)
public class SecurityConfig extends WebSecurityConfigurerAdapter
{
    @Override
    protected void configure(HttpSecurity http) throws Exception
    {
        http
            .csrf().disable()
            .headers().frameOptions().disable()
            .and()
            .authorizeRequests().anyRequest().permitAll();
    }
}
