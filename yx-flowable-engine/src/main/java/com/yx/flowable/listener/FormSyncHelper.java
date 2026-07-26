package com.yx.flowable.listener;

import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.yx.flowable.domain.form.BizFieldSyncReq;
import com.yx.flowable.feign.FormEngineFeignClient;

/**
 * 表单同步辅助组件
 * <p>
 * 由 Spring 管理，持有 Feign 客户端引用。
 * TaskListener / ExecutionListener 通过 ApplicationContext 获取此组件来调用表单引擎。
 * </p>
 *
 * @author YX
 */
@Component
public class FormSyncHelper {

    private static final Logger log = LoggerFactory.getLogger(FormSyncHelper.class);

    private static final int MAX_RETRIES = 3;

    @Autowired
    private FormEngineFeignClient feignClient;

    /**
     * 异步同步业务表字段，带重试逻辑
     */
    public void asyncSyncBizField(BizFieldSyncReq req) {
        if (feignClient == null) {
            log.debug("表单引擎未启用，跳过业务表字段同步");
            return;
        }

        CompletableFuture.runAsync(() -> syncWithRetry(req, 0));
    }

    private void syncWithRetry(BizFieldSyncReq req, int attempt) {
        try {
            feignClient.syncBizField(req);
            log.debug("业务表字段同步成功, processInstanceId={}", req.getProcessInstanceId());
        } catch (Exception e) {
            if (attempt < MAX_RETRIES - 1) {
                long delay = (attempt + 1) * 2000L;
                log.warn("业务表字段同步失败，第 {} 次重试, processInstanceId={}, delay={}ms",
                        attempt + 1, req.getProcessInstanceId(), delay, e);
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
                syncWithRetry(req, attempt + 1);
            } else {
                log.error("业务表字段同步最终失败（已重试 {} 次）, processInstanceId={}",
                        MAX_RETRIES, req.getProcessInstanceId(), e);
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
