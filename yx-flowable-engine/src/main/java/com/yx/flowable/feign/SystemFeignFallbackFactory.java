package com.yx.flowable.feign;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import com.yx.flowable.common.web.domain.AjaxResult;

/**
 * 系统服务 Feign 降级处理工厂
 * <p>
 * 当 yx-system 服务不可用时，记录警告日志并返回错误 AjaxResult，
 * 避免流程引擎因系统服务故障而完全不可用。
 * </p>
 *
 * @author YX
 */
@Component
public class SystemFeignFallbackFactory implements FallbackFactory<SystemFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(SystemFeignFallbackFactory.class);

    @Override
    public SystemFeignClient create(Throwable cause) {
        log.warn("yx-system 服务调用失败: {}", cause.getMessage(), cause);

        return new SystemFeignClient() {

            @Override
            public AjaxResult getUserInfo(String username, String source) {
                log.warn("yx-system 降级 - getUserInfo, username={}", username);
                return AjaxResult.error("yx-system 服务不可用");
            }
        };
    }
}
