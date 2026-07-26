package com.yx.flowable.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * 表单引擎集成配置
 * <p>
 * 仅在 form.engine.enabled=true 时激活。
 * Feign 客户端由启动类 @EnableFeignClients(basePackages) 统一扫描注册。
 * </p>
 *
 * @author YX
 */
@Configuration
@ConditionalOnProperty(name = "form.engine.enabled", havingValue = "true", matchIfMissing = false)
public class FormEngineIntegrationConfig {

}
