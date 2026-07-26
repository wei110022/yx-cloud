package com.yx.system.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.yx.common.core.constant.TenantConstants;
import com.yx.common.core.web.controller.BaseController;
import com.yx.common.core.web.domain.AjaxResult;
import com.yx.common.core.web.page.TableDataInfo;
import com.yx.common.log.annotation.Log;
import com.yx.common.log.enums.BusinessType;
import com.yx.common.security.annotation.RequiresPermissions;
import com.yx.common.security.annotation.RequiresRoles;
import com.yx.common.security.utils.SecurityUtils;
import com.yx.system.domain.SysTenant;
import com.yx.system.domain.vo.TenantInitResult;
import com.yx.system.service.ISysTenantService;

/**
 * 租户信息操作处理（仅超级管理员可用）
 *
 * @author YX
 */
@RestController
@RequestMapping("/tenant")
public class SysTenantController extends BaseController
{
    @Autowired
    private ISysTenantService tenantService;

    /**
     * 获取租户列表
     */
    @RequiresRoles(TenantConstants.SUPER_ADMIN_ROLE)
    @RequiresPermissions("system:tenant:list")
    @GetMapping("/list")
    public TableDataInfo list(SysTenant tenant)
    {
        startPage();
        List<SysTenant> list = tenantService.selectTenantList(tenant);
        return getDataTable(list);
    }

    /**
     * 根据租户ID获取详细信息
     */
    @RequiresRoles(TenantConstants.SUPER_ADMIN_ROLE)
    @RequiresPermissions("system:tenant:query")
    @GetMapping(value = "/{tenantId}")
    public AjaxResult getInfo(@PathVariable Long tenantId)
    {
        return success(tenantService.selectTenantById(tenantId));
    }

    /**
     * 新增租户（并初始化基础数据，返回初始管理员账号）
     */
    @RequiresRoles(TenantConstants.SUPER_ADMIN_ROLE)
    @RequiresPermissions("system:tenant:add")
    @Log(title = "租户管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SysTenant tenant)
    {
        if (!tenantService.checkDomainUnique(tenant))
        {
            return error("新增租户'" + tenant.getTenantName() + "'失败，域名已存在");
        }
        tenant.setCreateBy(SecurityUtils.getUsername());
        TenantInitResult result = tenantService.insertTenant(tenant);
        return success(result);
    }

    /**
     * 修改租户
     */
    @RequiresRoles(TenantConstants.SUPER_ADMIN_ROLE)
    @RequiresPermissions("system:tenant:edit")
    @Log(title = "租户管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SysTenant tenant)
    {
        if (!tenantService.checkDomainUnique(tenant))
        {
            return error("修改租户'" + tenant.getTenantName() + "'失败，域名已存在");
        }
        tenant.setUpdateBy(SecurityUtils.getUsername());
        return toAjax(tenantService.updateTenant(tenant));
    }

    /**
     * 修改租户状态
     */
    @RequiresRoles(TenantConstants.SUPER_ADMIN_ROLE)
    @RequiresPermissions("system:tenant:edit")
    @Log(title = "租户管理", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody SysTenant tenant)
    {
        tenant.setUpdateBy(SecurityUtils.getUsername());
        return toAjax(tenantService.changeStatus(tenant));
    }
}
