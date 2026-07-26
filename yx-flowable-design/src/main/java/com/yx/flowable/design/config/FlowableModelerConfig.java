package com.yx.flowable.design.config;

import org.flowable.ui.common.model.RemoteUser;
import org.flowable.ui.common.security.DefaultPrivileges;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Flowable Modeler 设计器配置
 * <p>
 * 注册过滤器，在每次请求前将默认管理员用户设置到 Spring Security Context 中，
 * 使 Flowable Modeler 的内部鉴权逻辑可以正常通过。
 *
 * @author Yx
 */
@Configuration
public class FlowableModelerConfig
{
    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> flowableSecurityFilter()
    {
        FilterRegistrationBean<OncePerRequestFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new OncePerRequestFilter()
        {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                    FilterChain filterChain) throws ServletException, IOException
            {
                // Always set authentication for every request to ensure it's available
                RemoteUser user = createDefaultAdminUser();
                List<SimpleGrantedAuthority> authorities = user.getPrivileges().stream()
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList());
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(user, null, authorities);
                // Set details to make it look like a real authentication
                auth.setDetails(user);
                SecurityContextHolder.getContext().setAuthentication(auth);
                
                try {
                    filterChain.doFilter(request, response);
                } finally {
                    // Clean up security context after request is processed
                    SecurityContextHolder.clearContext();
                }
            }
        });
        registration.addUrlPatterns("/*");
        registration.setServletNames(java.util.Arrays.asList("dispatcherServlet", "Flowable Modeler App Servlet"));
        registration.setName("flowableSecurityFilter");
        // Set a higher order value to ensure this filter runs early in the chain
        registration.setOrder(Integer.MIN_VALUE);
        return registration;
    }

    private static RemoteUser createDefaultAdminUser()
    {
        RemoteUser user = new RemoteUser();
        user.setId("admin");
        user.setDisplayName("管理员");
        user.setFirstName("Admin");
        user.setLastName("User");
        user.setEmail("admin@yx.vip");
        user.setPassword("");

        List<String> privileges = new ArrayList<>();
        privileges.add(DefaultPrivileges.ACCESS_MODELER);
        privileges.add(DefaultPrivileges.ACCESS_IDM);
        privileges.add(DefaultPrivileges.ACCESS_ADMIN);
        privileges.add(DefaultPrivileges.ACCESS_TASK);
        privileges.add(DefaultPrivileges.ACCESS_REST_API);
        user.setPrivileges(privileges);

        return user;
    }
}
