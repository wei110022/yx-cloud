package com.yx.form.domain.vo;

/**
 * 审批意见响应对象
 * <p>
 * 审批意见从 ACT_HI_COMMENT 查询，不再依赖 form_data 表。
 *
 * @author YX
 */
public class ApprovalCommentVO {

    /** 用户 ID */
    private String userId;

    /** 用户名称 */
    private String userName;

    /** 审批时间 */
    private String time;

    /** 审批动作：approve / reject */
    private String action;

    /** 审批意见 */
    private String comment;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
