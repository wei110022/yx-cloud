package com.yx.flowable.domain.flow;

import java.util.List;

/**
 * 加签参数
 *
 * @author YX
 */
public class AddMultiInstance extends AuthEntity {

    /** 加签用户 ID 列表 */
    private List<String> addMultiInstanceUsers;

    public List<String> getAddMultiInstanceUsers() { return addMultiInstanceUsers; }
    public void setAddMultiInstanceUsers(List<String> addMultiInstanceUsers) { this.addMultiInstanceUsers = addMultiInstanceUsers; }
}
