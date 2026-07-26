package com.yx.flowable.domain.flow;

/**
 * 委派参数
 *
 * @author YX
 */
public class DelegateTaskEntity extends AuthEntity {

    /** 委派目标用户 ID */
    private String delegateUserId;

    public String getDelegateUserId() { return delegateUserId; }
    public void setDelegateUserId(String delegateUserId) { this.delegateUserId = delegateUserId; }
}
