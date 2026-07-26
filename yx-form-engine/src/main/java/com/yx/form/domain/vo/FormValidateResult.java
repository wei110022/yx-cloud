package com.yx.form.domain.vo;

import java.util.List;

/**
 * 表单校验结果
 *
 * @author YX
 */
public class FormValidateResult {

    /** 是否全部有效 */
    private boolean valid;

    /** 不存在的表单 ID 列表 */
    private List<String> missingFormIds;

    /** 已禁用的表单 ID 列表 */
    private List<String> disabledFormIds;

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public List<String> getMissingFormIds() {
        return missingFormIds;
    }

    public void setMissingFormIds(List<String> missingFormIds) {
        this.missingFormIds = missingFormIds;
    }

    public List<String> getDisabledFormIds() {
        return disabledFormIds;
    }

    public void setDisabledFormIds(List<String> disabledFormIds) {
        this.disabledFormIds = disabledFormIds;
    }
}
