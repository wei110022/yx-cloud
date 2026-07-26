package com.yx.im.feign;

import com.yx.im.common.web.domain.AjaxResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 系统服务 Feign 客户端
 * <p>
 * 用于 IM 模块调用 yx-system 的部门树和用户列表接口，
 * 支持发起群聊时按部门选人。
 * </p>
 *
 * @author YX
 */
@FeignClient(name = "yx-system", fallbackFactory = SystemFeignFallbackFactory.class)
public interface SystemFeignClient
{
    /**
     * 获取部门树（内部接口，免业务权限）
     */
    @GetMapping("/user/inner/deptTree")
    AjaxResult getDeptTree();

    /**
     * 按部门ID查询用户列表（内部接口，免业务权限）
     *
     * @param deptId 部门ID
     * @return 用户列表
     */
    @GetMapping("/user/inner/listByDept")
    AjaxResult listUsersByDept(@RequestParam(value = "deptId", required = false) Long deptId);
}
