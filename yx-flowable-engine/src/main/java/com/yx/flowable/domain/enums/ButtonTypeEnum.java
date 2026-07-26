package com.yx.flowable.domain.enums;

/**
 * 按钮类型枚举
 * <p>
 * 定义流程审批节点（UserTask）可配置的按钮类型。
 * 不包含 submit，发起页的"提交/暂存"是固定按钮，不在此枚举中。
 * </p>
 */
public enum ButtonTypeEnum {

    /** 通过 */
    APPROVE("approve", "通过"),
    /** 退回上一步 */
    REJECT_PREV("rejectPrev", "退回上一步"),
    /** 退回发起人 */
    REJECT_START("rejectStart", "退回发起人"),
    /** 退回指定节点 */
    REJECT_TO("rejectTo", "退回指定节点"),
    /** 撤回 */
    WITHDRAW("withdraw", "撤回"),
    /** 转办 */
    TRANSFER("transfer", "转办"),
    /** 委托 */
    DELEGATE("delegate", "委托"),
    /** 终止 */
    TERMINATE("terminate", "终止"),
    /** 前加签 */
    ADD_SIGN_BEFORE("addSignBefore", "前加签"),
    /** 后加签 */
    ADD_SIGN_AFTER("addSignAfter", "后加签"),
    /** 暂存 */
    SAVE("save", "暂存"),
    /** 签收 */
    CLAIM("claim", "签收"),
    /** 抄送 */
    COPY("copy", "抄送");

    /** 按钮编码，与前端 buttonType 字段对应 */
    private final String code;

    /** 按钮中文标签 */
    private final String label;

    ButtonTypeEnum(String code, String label) {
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
     * @param code 按钮编码
     * @return 对应的枚举实例，未找到时返回 null
     */
    public static ButtonTypeEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (ButtonTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}
