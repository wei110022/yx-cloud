package com.yx.flowable.domain.approval;

import java.io.Serializable;

/**
 * 按钮配置 VO
 * 
 * @author YX
 */
public class ButtonConfigVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 按钮 ID */
    private String id;

    /** 按钮编码 */
    private String buttonCode;

    /** 按钮名称 */
    private String label;
    
    /** 按钮名称（兼容） */
    private String buttonName;

    /** 按钮类型：submit/back/transfer/delegate/addSign/copy/terminate/save */
    private String type;
    
    /** 按钮类型（兼容） */
    private String buttonType;

    /** 按钮样式：primary/warning/danger/info/success */
    private String variant;

    /** 是否可见 */
    private Boolean visible;

    /** 是否可用 */
    private Boolean enabled;

    /** 排序 */
    private Integer order;

    /** 是否需要审批意见 */
    private Boolean requireComment;

    /** 是否需要选择用户 */
    private Boolean requireUser;

    /** 禁用原因提示 */
    private String disableReason;

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public String getButtonCode()
    {
        return buttonCode;
    }

    public void setButtonCode(String buttonCode)
    {
        this.buttonCode = buttonCode;
    }

    public String getLabel()
    {
        return label;
    }

    public void setLabel(String label)
    {
        this.label = label;
    }

    public String getButtonName()
    {
        return buttonName;
    }

    public void setButtonName(String buttonName)
    {
        this.buttonName = buttonName;
    }

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public String getButtonType()
    {
        return buttonType;
    }

    public void setButtonType(String buttonType)
    {
        this.buttonType = buttonType;
    }

    public String getVariant()
    {
        return variant;
    }

    public void setVariant(String variant)
    {
        this.variant = variant;
    }

    public Boolean getVisible()
    {
        return visible;
    }

    public void setVisible(Boolean visible)
    {
        this.visible = visible;
    }

    public Boolean getEnabled()
    {
        return enabled;
    }

    public void setEnabled(Boolean enabled)
    {
        this.enabled = enabled;
    }

    public Integer getOrder()
    {
        return order;
    }

    public void setOrder(Integer order)
    {
        this.order = order;
    }

    public Boolean getRequireComment()
    {
        return requireComment;
    }

    public void setRequireComment(Boolean requireComment)
    {
        this.requireComment = requireComment;
    }

    public Boolean getRequireUser()
    {
        return requireUser;
    }

    public void setRequireUser(Boolean requireUser)
    {
        this.requireUser = requireUser;
    }

    public String getDisableReason()
    {
        return disableReason;
    }

    public void setDisableReason(String disableReason)
    {
        this.disableReason = disableReason;
    }

    @Override
    public String toString()
    {
        return "ButtonConfigVO{" +
                "buttonCode='" + buttonCode + '\'' +
                ", buttonName='" + buttonName + '\'' +
                ", enabled=" + enabled +
                ", visible=" + visible +
                '}';
    }
}
