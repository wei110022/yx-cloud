package com.yx.gateway.filter;

import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import com.yx.gateway.common.core.constant.CacheConstants;
import com.yx.gateway.common.core.constant.HttpStatus;
import com.yx.gateway.common.core.constant.SecurityConstants;
import com.yx.gateway.common.core.constant.TokenConstants;
import com.yx.gateway.common.core.utils.JwtUtils;
import com.yx.gateway.common.core.utils.ServletUtils;
import com.yx.gateway.common.core.utils.StringUtils;
import com.yx.gateway.common.redis.service.RedisService;
import com.yx.gateway.config.properties.IgnoreWhiteProperties;
import io.jsonwebtoken.Claims;
import reactor.core.publisher.Mono;

/**
 * 网关鉴权
 * 
 * @author yx
 */
@Component
public class AuthFilter implements GlobalFilter, Ordered
{
    private static final Logger log = LoggerFactory.getLogger(AuthFilter.class);

    // 排除过滤的 uri 地址，nacos自行添加
    @Autowired
    private IgnoreWhiteProperties ignoreWhite;

    @Autowired
    private RedisService redisService;


    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain)
    {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpRequest.Builder mutate = request.mutate();

        String url = request.getURI().getPath();
        // 跳过不需要验证的路径
        if (StringUtils.matches(url, ignoreWhite.getWhites()))
        {
            return chain.filter(exchange);
        }
        String token = getToken(request);
        if (StringUtils.isEmpty(token))
        {
            return unauthorizedResponse(exchange, "令牌不能为空");
        }
        Claims claims = JwtUtils.parseToken(token);
        if (claims == null)
        {
            return unauthorizedResponse(exchange, "令牌已过期或验证不正确！");
        }
        String userkey = JwtUtils.getUserKey(claims);
        boolean islogin = redisService.hasKey(getTokenKey(userkey));
        if (!islogin)
        {
            return unauthorizedResponse(exchange, "登录状态已过期");
        }
        String userid = JwtUtils.getUserId(claims);
        String username = JwtUtils.getUserName(claims);
        if (StringUtils.isEmpty(userid) || StringUtils.isEmpty(username))
        {
            return unauthorizedResponse(exchange, "令牌验证失败");
        }

        // 设置用户信息到请求
        addHeader(mutate, SecurityConstants.USER_KEY, userkey);
        addHeader(mutate, SecurityConstants.DETAILS_USER_ID, userid);
        addHeader(mutate, SecurityConstants.DETAILS_USERNAME, username);
        // 多租户：透传 JWT 中的租户ID
        String tenantId = JwtUtils.getValue(claims, SecurityConstants.DETAILS_TENANT_ID);
        if (StringUtils.isNotEmpty(tenantId))
        {
            addHeader(mutate, SecurityConstants.HEADER_TENANT_ID, tenantId);
        }

        // 从 Redis 取完整 LoginUser，提取 deptId/deptName 写入 header
        try
        {
            Object loginUserObj = redisService.getCacheObject(getTokenKey(userkey));
            if (loginUserObj != null)
            {
                // FastJson2 序列化带 @type，用 JSONObject 解析
                JSONObject loginUser = JSONObject.parseObject(JSONObject.toJSONString(loginUserObj));
                JSONObject sysUser = loginUser.getJSONObject("sysUser");
                if (sysUser != null)
                {
                    Object deptId = sysUser.get("deptId");
                    if (deptId != null)
                    {
                        addHeader(mutate, SecurityConstants.DETAILS_DEPT_ID, deptId.toString());
                    }
                    JSONObject dept = sysUser.getJSONObject("dept");
                    if (dept != null)
                    {
                        Object deptName = dept.get("deptName");
                        if (deptName != null)
                        {
                            addHeader(mutate, SecurityConstants.DETAILS_DEPT_NAME, deptName.toString());
                        }
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.warn("从 Redis 获取用户部门信息失败, userkey={}: {}", userkey, e.getMessage());
        }

        // 内部请求来源参数清除
        removeHeader(mutate, SecurityConstants.FROM_SOURCE);
        return chain.filter(exchange.mutate().request(mutate.build()).build());
    }

    private void addHeader(ServerHttpRequest.Builder mutate, String name, Object value)
    {
        if (value == null)
        {
            return;
        }
        String valueStr = value.toString();
        String valueEncode = ServletUtils.urlEncode(valueStr);
        mutate.header(name, valueEncode);
    }

    private void removeHeader(ServerHttpRequest.Builder mutate, String name)
    {
        mutate.headers(httpHeaders -> httpHeaders.remove(name)).build();
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String msg)
    {
        log.error("[鉴权异常处理]请求路径:{},错误信息:{}", exchange.getRequest().getPath(), msg);
        return ServletUtils.webFluxResponseWriter(exchange.getResponse(), msg, HttpStatus.UNAUTHORIZED);
    }

    /**
     * 获取缓存key
     */
    private String getTokenKey(String token)
    {
        return CacheConstants.LOGIN_TOKEN_KEY + token;
    }

    /**
     * 获取请求token
     */
    private String getToken(ServerHttpRequest request)
    {
        String token = request.getHeaders().getFirst(SecurityConstants.AUTHORIZATION_HEADER);
        // 如果前端设置了令牌前缀，则裁剪掉前缀
        if (StringUtils.isNotEmpty(token) && token.startsWith(TokenConstants.PREFIX))
        {
            token = token.replaceFirst(TokenConstants.PREFIX, StringUtils.EMPTY);
        }
        return token;
    }

    @Override
    public int getOrder()
    {
        return -200;
    }
}