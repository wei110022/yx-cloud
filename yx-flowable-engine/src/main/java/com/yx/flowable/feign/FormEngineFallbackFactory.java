package com.yx.flowable.feign;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.form.BizFieldSyncReq;
import com.yx.flowable.domain.form.FormDataSaveReq;

/**
 * 表单引擎 Feign 降级处理工厂
 * <p>
 * 当表单引擎不可用时，记录错误日志并返回错误 AjaxResult，
 * 避免流程引擎因表单引擎故障而完全不可用。
 * </p>
 *
 * @author YX
 */
@Component
public class FormEngineFallbackFactory implements FallbackFactory<FormEngineFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(FormEngineFallbackFactory.class);

    @Override
    public FormEngineFeignClient create(Throwable cause) {
        log.error("表单引擎服务调用失败: {}", cause.getMessage(), cause);

        return new FormEngineFeignClient() {

            @Override
            public AjaxResult saveFormData(FormDataSaveReq req) {
                log.error("表单引擎降级 - saveFormData, processInstanceId={}", req.getProcessInstanceId());
                return AjaxResult.error("表单引擎服务不可用，保存表单数据失败");
            }

            @Override
            public AjaxResult compensateFormData(String processInstanceId, String taskId) {
                log.error("表单引擎降级 - compensateFormData, processInstanceId={}, taskId={}", processInstanceId, taskId);
                return AjaxResult.error("表单引擎服务不可用，补偿删除失败");
            }

            @Override
            public AjaxResult getFormDefinition(Long id) {
                log.error("表单引擎降级 - getFormDefinition, id={}", id);
                return AjaxResult.error("表单引擎服务不可用，查询表单定义失败");
            }

            @Override
            public AjaxResult validateForms(List<String> formIds) {
                log.error("表单引擎降级 - validateForms, formIds={}", formIds);
                return AjaxResult.error("表单引擎服务不可用，校验表单失败");
            }

            @Override
            public AjaxResult syncTable(Long id) {
                log.error("表单引擎降级 - syncTable, id={}", id);
                return AjaxResult.error("表单引擎服务不可用，同步表结构失败");
            }

            @Override
            public AjaxResult updateFormStatus(Long id, String status) {
                log.error("表单引擎降级 - updateFormStatus, id={}, status={}", id, status);
                return AjaxResult.error("表单引擎服务不可用，更新表单状态失败");
            }

            @Override
            public AjaxResult listFormData(String processInstanceId) {
                log.error("表单引擎降级 - listFormData, processInstanceId={}", processInstanceId);
                return AjaxResult.error("表单引擎服务不可用，查询表单数据失败");
            }

            @Override
            public AjaxResult getFormDataDetail(String processInstanceId, String taskId) {
                log.error("表单引擎降级 - getFormDataDetail, processInstanceId={}, taskId={}", processInstanceId, taskId);
                return AjaxResult.error("表单引擎服务不可用，查询表单数据详情失败");
            }

            @Override
            public AjaxResult syncBizField(BizFieldSyncReq req) {
                log.error("表单引擎降级 - syncBizField, processInstanceId={}", req.getProcessInstanceId());
                return AjaxResult.error("表单引擎服务不可用，同步业务表字段失败");
            }

            @Override
            public AjaxResult updateApprovalStatus(String processInstanceId, String approvalStatus) {
                log.error("表单引擎降级 - updateApprovalStatus, processInstanceId={}, approvalStatus={}", processInstanceId, approvalStatus);
                return AjaxResult.error("表单引擎服务不可用，更新审批状态失败");
            }

            @Override
            public AjaxResult getGroupStatsByApprovalStatus(String submitUser, String approvalStatus) {
                log.error("表单引擎降级 - getGroupStatsByApprovalStatus, submitUser={}, approvalStatus={}", submitUser, approvalStatus);
                return AjaxResult.error("表单引擎服务不可用，查询草稿分组统计失败");
            }

            @Override
            public AjaxResult deleteFormDataByProcessKey(String processDefinitionKey) {
                log.error("表单引擎降级 - deleteFormDataByProcessKey, key={}", processDefinitionKey);
                return AjaxResult.error("表单引擎服务不可用，删除表单数据失败");
            }

            @Override
            public AjaxResult listByApprovalStatus(String submitUser, String approvalStatus,
                                                    String processDefinitionKey, Integer pageNum, Integer pageSize) {
                log.error("表单引擎降级 - listByApprovalStatus, submitUser={}, approvalStatus={}", submitUser, approvalStatus);
                return AjaxResult.error("表单引擎服务不可用，查询草稿列表失败");
            }

            @Override
            public AjaxResult deleteDraft(Long id, String submitUser) {
                log.error("表单引擎降级 - deleteDraft, id={}, submitUser={}", id, submitUser);
                return AjaxResult.error("表单引擎服务不可用，删除草稿失败");
            }

            @Override
            public AjaxResult copyToDraft(String processInstanceId, String submitUser) {
                log.error("表单引擎降级 - copyToDraft, processInstanceId={}, submitUser={}", processInstanceId, submitUser);
                return AjaxResult.error("表单引擎服务不可用，复制草稿失败");
            }
        };
    }
}
