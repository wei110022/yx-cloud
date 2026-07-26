package com.yx.flowable.domain.flow;

/**
 * 转办参数
 *
 * @author YX
 */
public class TransferEntity extends AuthEntity {

    /** 目标用户 ID */
    private String transferUserId;

    public String getTransferUserId() { return transferUserId; }
    public void setTransferUserId(String transferUserId) { this.transferUserId = transferUserId; }
}
