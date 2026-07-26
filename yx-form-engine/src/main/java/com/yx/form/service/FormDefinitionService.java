package com.yx.form.service;

import com.yx.form.domain.FormDefinition;
import com.yx.form.domain.req.FormDefinitionCreateReq;
import com.yx.form.domain.req.FormDefinitionUpdateReq;
import com.yx.form.domain.vo.FormDefinitionSimpleVO;
import com.yx.form.domain.vo.FormDefinitionVO;
import com.yx.form.domain.vo.FormValidateResult;

import java.util.List;
import java.util.Map;

/**
 * 表单定义 Service 接口
 *
 * @author YX
 */
public interface FormDefinitionService {

    /**
     * 创建表单定义
     */
    FormDefinitionVO create(FormDefinitionCreateReq req);

    /**
     * 查询单个表单定义
     */
    FormDefinitionVO getById(Long id);

    /**
     * 分页查询表单定义列表
     */
    List<FormDefinition> listPage(String name, String formKey, String status, String syncStatus);

    /**
     * 更新表单定义
     */
    FormDefinitionVO update(Long id, FormDefinitionUpdateReq req);

    /**
     * 删除表单定义
     */
    void delete(Long id);

    /**
     * 复制表单定义
     */
    FormDefinitionVO copy(Long id);

    /**
     * 切换表单定义状态（normal/disabled）
     */
    void updateStatus(Long id, String status);

    /**
     * 查询所有可用表单定义（仅 status=normal，下拉选择用）
     */
    List<FormDefinitionSimpleVO> listAllNormal();

    /**
     * 批量校验表单是否存在且未禁用
     */
    FormValidateResult validateForms(List<String> formIds);

    /**
     * 更新同步状态
     */
    void updateSyncStatus(Long id, String syncStatus);

}
