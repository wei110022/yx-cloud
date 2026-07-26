package com.yx.form.feign;

import com.yx.form.common.web.domain.AjaxResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 流程引擎 Feign 降级处理工厂
 * <p>
 * 当流程引擎不可用时，记录警告日志并返回错误 AjaxResult，
 * 不影响表单引擎主流程。
 * </p>
 *
 * @author YX
 */
@Component
public class FlowableEngineFallbackFactory implements FallbackFactory<FlowableEngineFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(FlowableEngineFallbackFactory.class);

    @Override
    public FlowableEngineFeignClient create(Throwable cause) {
        log.warn("流程引擎服务调用失败: {}", cause.getMessage());

        return new FlowableEngineFeignClient() {
            @Override
            public AjaxResult countByFormDefinitionId(Long formDefinitionId, boolean onlyActive) {
                log.warn("流程引擎降级 - countByFormDefinitionId, formDefinitionId={}, onlyActive={}",
                        formDefinitionId, onlyActive);
                return AjaxResult.error("流程引擎服务不可用，表单引用检查跳过");
            }
        };
    }
}
