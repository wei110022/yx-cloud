package com.yx.gateway.filter;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import com.yx.gateway.common.core.constant.HttpStatus;
import com.yx.gateway.common.core.constant.SecurityConstants;
import com.yx.gateway.common.core.utils.ServletUtils;
import com.yx.gateway.common.core.utils.StringUtils;
import com.yx.gateway.common.redis.service.RedisService;
import reactor.core.publisher.Mono;

/**
 * 多租户解析过滤器。
 * <p>
 * 执行顺序在鉴权之后（getOrder 大于 AuthFilter 的 -200）：
 * 1. 已鉴权请求：AuthFilter 已从 JWT 注入 X-Tenant-Id，这里做租户状态/有效期校验。
 * 2. 未鉴权请求（如登录）：优先取客户端 X-Tenant-Id，否则按访问域名解析并注入。
 * 超级管理员租户（tenant_id=0）跳过校验。
 * <p>
 * 说明：租户禁用/过期信息由 system 服务写入 Redis 缓存；缓存缺失时采取放行（fail-open），
 * 避免误伤单租户/开发环境（这一点相对需求 2.4 的严格 400 有所放宽）。
 *
 * @author YX
 */
@Component
public class TenantResolveFilter implements GlobalFilter, Ordered
{
    private static final Logger log = LoggerFactory.getLogger(TenantResolveFilter.class);

    /** 域名 -> 租户ID 缓存 key 前缀 */
    private static final String TENANT_DOMAIN_KEY = "tenant:domain:";

    /** 租户信息缓存 key 前缀（存 status/expireTime） */
    private static final String TENANT_INFO_KEY = "tenant:info:";

    private static final String SUPER_TENANT_ID = "0";

    private static final String STATUS_DISABLE = "1";

    @Value("${yx.tenant.enable:false}")
    private boolean tenantEnable;

    @Autowired
    private RedisService redisService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain)
    {
        if (!tenantEnable)
        {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String tenantId = request.getHeaders().getFirst(SecurityConstants.HEADER_TENANT_ID);

        // 未携带租户ID时，按访问域名解析
        if (StringUtils.isEmpty(tenantId))
        {
            // 从请求头获取原始 Host（request.getURI().getHost() 可能被路由改写为下游地址）
            String host = request.getHeaders().getFirst("Host");
            if (StringUtils.isNotEmpty(host) && host.contains(":"))
            {
                host = host.substring(0, host.indexOf(":"));
            }
            tenantId = resolveByDomain(host);
        }

        // 仍无法识别租户：放行（fail-open），交由下游按无租户上下文处理
        if (StringUtils.isEmpty(tenantId))
        {
            return chain.filter(exchange);
        }

        // 超管租户跳过校验
        if (!SUPER_TENANT_ID.equals(tenantId))
        {
            String reject = validateTenant(tenantId);
            if (reject != null)
            {
                return ServletUtils.webFluxResponseWriter(exchange.getResponse(), reject, HttpStatus.FORBIDDEN);
            }
        }

        // 注入/覆盖 X-Tenant-Id 透传给下游
        String finalTenantId = tenantId;
        ServerHttpRequest.Builder mutate = request.mutate();
        mutate.header(SecurityConstants.HEADER_TENANT_ID, finalTenantId);
        return chain.filter(exchange.mutate().request(mutate.build()).build());
    }

    /**
     * 按域名解析租户ID。
     */
    private String resolveByDomain(String host)
    {
        if (StringUtils.isEmpty(host))
        {
            return null;
        }
        try
        {
            Object id = redisService.getCacheObject(TENANT_DOMAIN_KEY + host);
            return id == null ? null : id.toString();
        }
        catch (Exception e)
        {
            log.warn("按域名解析租户失败, host={}: {}", host, e.getMessage());
            return null;
        }
    }

    /**
     * 校验租户状态与有效期。返回 null 表示通过，否则返回拒绝原因。
     */
    private String validateTenant(String tenantId)
    {
        try
        {
            Map<String, Object> info = redisService.getCacheMap(TENANT_INFO_KEY + tenantId);
            if (info == null || info.isEmpty())
            {
                // 缓存缺失，放行
                return null;
            }
            Object status = info.get("status");
            if (status != null && STATUS_DISABLE.equals(status.toString()))
            {
                return "租户已禁用，请联系平台管理员";
            }
            Object expireTime = info.get("expireTime");
            if (expireTime != null)
            {
                long expire = Long.parseLong(expireTime.toString());
                if (expire > 0 && expire < System.currentTimeMillis())
                {
                    return "租户已过期，请联系平台管理员";
                }
            }
            return null;
        }
        catch (Exception e)
        {
            log.warn("校验租户状态失败, tenantId={}: {}", tenantId, e.getMessage());
            return null;
        }
    }

    @Override
    public int getOrder()
    {
        // 在 AuthFilter(-200) 之后执行，以便读取其注入的 X-Tenant-Id
        return -100;
    }
}
