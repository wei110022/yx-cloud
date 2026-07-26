package com.yx.flowable.listener;

import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.yx.flowable.feign.FormEngineFeignClient;

/**
 * 审批状态回调辅助组件
 * <p>
 * 由 Spring 管理，持有 Feign 客户端引用。
 * Controller 和 Listener 通过此组件异步回调 form-engine 更新审批状态，
 * 不影响主流程执行。
 * </p>
 *
 * @author YX
 */
@Component
public class ApprovalStatusHelper {

    private static final Logger log = LoggerFactory.getLogger(ApprovalStatusHelper.class);

    private static final int MAX_RETRIES = 3;

    @Autowired
    private FormEngineFeignClient feignClient;

    /**
     * 异步更新审批状态，带重试逻辑
     *
     * @param processInstanceId 流程实例 ID
     * @param approvalStatus    目标审批状态（processing/approved/withdrawn/rejected）
     */
    public void asyncUpdateApprovalStatus(String processInstanceId, String approvalStatus) {
        if (feignClient == null) {
            log.debug("表单引擎未启用，跳过审批状态更新");
            return;
        }
        if (processInstanceId == null || processInstanceId.isEmpty()) {
            log.warn("processInstanceId 为空，跳过审批状态更新");
            return;
        }

        CompletableFuture.runAsync(() -> updateWithRetry(processInstanceId, approvalStatus, 0));
    }

    private void updateWithRetry(String processInstanceId, String approvalStatus, int attempt) {
        try {
            feignClient.updateApprovalStatus(processInstanceId, approvalStatus);
            log.debug("审批状态更新成功, processInstanceId={}, approvalStatus={}", processInstanceId, approvalStatus);
        } catch (Exception e) {
            if (attempt < MAX_RETRIES - 1) {
                long delay = (attempt + 1) * 2000L;
                log.warn("审批状态更新失败，第 {} 次重试, processInstanceId={}, approvalStatus={}, delay={}ms",
                        attempt + 1, processInstanceId, approvalStatus, delay, e);
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
                updateWithRetry(processInstanceId, approvalStatus, attempt + 1);
            } else {
                log.error("审批状态更新最终失败（已重试 {} 次）, processInstanceId={}, approvalStatus={}",
                        MAX_RETRIES, processInstanceId, approvalStatus, e);
            }
        }
    }

    /**
     * 检查表单引擎是否可用
     */
    public boolean isAvailable() {
        return feignClient != null;
    }
}
