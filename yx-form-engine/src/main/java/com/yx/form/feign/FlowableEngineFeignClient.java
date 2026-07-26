package com.yx.form.feign;

import com.yx.form.common.web.domain.AjaxResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 流程引擎 Feign 客户端
 * <p>
 * 表单引擎通过此客户端调用流程引擎的 REST API。
 * </p>
 *
 * @author YX
 */
@FeignClient(name = "yx-flowable-engine", fallbackFactory = FlowableEngineFallbackFactory.class)
public interface FlowableEngineFeignClient {

    /**
     * 查询引用指定表单的流程定义数量（供删除/禁用保护调用）
     *
     * @param formDefinitionId 表单定义 ID
     * @param onlyActive       是否仅统计已激活的流程定义
     * @return 包含引用数量的 AjaxResult
     */
    @GetMapping("/node-config/countByFormId")
    AjaxResult countByFormDefinitionId(@RequestParam("formDefinitionId") Long formDefinitionId,
                                       @RequestParam(value = "onlyActive", defaultValue = "false") boolean onlyActive);
}
