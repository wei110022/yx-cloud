package com.yx.system.domain.vo;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 租户初始化结果（返回初始管理员账号）
 *
 * @author YX
 */
public class TenantInitResult
{
    /** 初始管理员账号 */
    private String account;

    /** 初始密码 */
    private String password;

    public TenantInitResult()
    {
    }

    public TenantInitResult(String account, String password)
    {
        this.account = account;
        this.password = password;
    }

    public String getAccount()
    {
        return account;
    }

    public void setAccount(String account)
    {
        this.account = account;
    }

    public String getPassword()
    {
        return password;
    }

    public void setPassword(String password)
    {
        this.password = password;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("account", getAccount())
                .toString();
    }
}
