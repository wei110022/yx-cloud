package com.yx.im.feign;

import com.yx.im.common.web.domain.AjaxResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 系统服务 Feign 降级工厂
 *
 * @author YX
 */
@Component
public class SystemFeignFallbackFactory implements FallbackFactory<SystemFeignClient>
{
    private static final Logger log = LoggerFactory.getLogger(SystemFeignFallbackFactory.class);

    @Override
    public SystemFeignClient create(Throwable cause)
    {
        log.error("调用 yx-system 服务失败: {}", cause.getMessage(), cause);
        return new SystemFeignClient()
        {
            @Override
            public AjaxResult getDeptTree()
            {
                return AjaxResult.error("获取部门树失败: " + cause.getMessage());
            }

            @Override
            public AjaxResult listUsersByDept(Long deptId)
            {
                return AjaxResult.error("获取用户列表失败: " + cause.getMessage());
            }
        };
    }
}
