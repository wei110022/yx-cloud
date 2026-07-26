package com.yx.flowable.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import com.yx.flowable.common.web.domain.AjaxResult;

/**
 * 系统服务 Feign 客户端
 * <p>
 * 流程引擎通过此客户端调用 yx-system 的 REST API，
 * 获取用户信息（userName → nickName 转换）。
 * 返回值统一使用 AjaxResult（HashMap 结构），调用方需自行提取 data 字段。
 * </p>
 *
 * @author YX
 */
@FeignClient(name = "yx-system", fallbackFactory = SystemFeignFallbackFactory.class)
public interface SystemFeignClient {

    /**
     * 通过用户名查询用户信息（内部调用）
     * <p>
     * 对应 yx-system 的 @InnerAuth @GetMapping("/user/info/{username}")
     * 返回 AjaxResult 包装的 LoginUser 结构，需从 data.sysUser.nickName 提取中文名称。
     * </p>
     *
     * @param username 系统用户名
     * @param source 请求来源标识，传 "inner" 表示内部调用
     * @return AjaxResult 包装的用户信息
     */
    @GetMapping("/user/info/{username}")
    AjaxResult getUserInfo(@PathVariable("username") String username,
                           @RequestHeader("from-source") String source);
}
