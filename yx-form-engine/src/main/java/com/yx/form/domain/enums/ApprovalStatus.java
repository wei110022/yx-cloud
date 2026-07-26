package com.yx.form.domain.enums;

/**
 * 审批状态枚举
 * <p>
 * 用于 form_data 表的 approval_status 字段，追踪表单数据的审批生命周期状态。
 * </p>
 */
public enum ApprovalStatus {

    /** 草稿 */
    DRAFT("draft", "草稿"),
    /** 审核中 */
    PROCESSING("processing", "审核中"),
    /** 已通过 */
    APPROVED("approved", "已通过"),
    /** 已撤回 */
    WITHDRAWN("withdrawn", "已撤回"),
    /** 已驳回 */
    REJECTED("rejected", "已驳回");

    /** 状态编码，与数据库存储值对应 */
    private final String code;

    /** 状态中文标签 */
    private final String label;

    ApprovalStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 根据 code 获取枚举实例
     *
     * @param code 状态编码
     * @return 对应的枚举实例，未找到时返回 null
     */
    public static ApprovalStatus getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (ApprovalStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
