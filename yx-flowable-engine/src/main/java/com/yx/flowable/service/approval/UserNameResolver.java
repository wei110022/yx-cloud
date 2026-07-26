package com.yx.flowable.service.approval;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.feign.SystemFeignClient;

/**
 * 用户名称解析器
 * <p>
 * 封装通过 SystemFeignClient 将系统用户名（userName）转换为中文名称（nickName）的逻辑。
 * 内部维护 ConcurrentHashMap 本地缓存，避免重复 Feign 调用。
 * </p>
 *
 * @author YX
 */
@Component
public class UserNameResolver {

    private static final Logger log = LoggerFactory.getLogger(UserNameResolver.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Autowired
    private SystemFeignClient systemFeignClient;

    /** 本地缓存：userName → nickName */
    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    /**
     * 批量将 userName 转换为 nickName
     */
    public Map<String, String> resolve(Collection<String> userNames) {
        Map<String, String> result = new HashMap<>();
        if (userNames == null || userNames.isEmpty()) return result;

        Set<String> uniqueNames = new HashSet<>(userNames);
        uniqueNames.removeIf(name -> name == null || name.trim().isEmpty());

        for (String userName : uniqueNames) {
            result.put(userName, resolveOne(userName));
        }
        return result;
    }

    /**
     * 单个用户名转换
     */
    public String resolveOne(String userName) {
        if (userName == null || userName.trim().isEmpty()) return userName;

        String cached = cache.get(userName);
        if (cached != null) return cached;

        try {
            AjaxResult ajaxResult = systemFeignClient.getUserInfo(userName, "inner");
            if (ajaxResult != null && ajaxResult.isSuccess()) {
                // 用 Jackson 直接转换，不手动 instanceof
                Map<String, Object> data = MAPPER.convertValue(
                        ajaxResult.get(AjaxResult.DATA_TAG), new TypeReference<Map<String, Object>>() {});
                if (data != null) {
                    Map<String, Object> sysUser = MAPPER.convertValue(
                            data.get("sysUser"), new TypeReference<Map<String, Object>>() {});
                    if (sysUser != null) {
                        Object nickName = sysUser.get("nickName");
                        if (nickName != null && !nickName.toString().isEmpty()) {
                            String nick = nickName.toString();
                            cache.put(userName, nick);
                            return nick;
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[UserNameResolver] 获取用户中文名称异常, userName={}", userName, e);
        }
        return userName;
    }
}
