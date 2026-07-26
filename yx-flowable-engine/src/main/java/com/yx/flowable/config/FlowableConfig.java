package com.yx.flowable.config;

import java.util.Collections;
import org.flowable.common.engine.api.delegate.event.FlowableEngineEventType;
import org.flowable.engine.ProcessEngine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;
import com.yx.flowable.listener.ProcessCompletedEventListener;

/**
 * Flowable 引擎配置类
 *
 * @author Yx
 */
@Configuration
public class FlowableConfig
{
    @Autowired
    private ProcessEngine processEngine;

    @Autowired
    private ProcessCompletedEventListener processCompletedEventListener;

    /**
     * 注册全局流程完成事件监听器
     * <p>监听 PROCESS_COMPLETED，触发审批状态更新和消息通知</p>
     */
    @PostConstruct
    public void registerEventListeners()
    {
        processEngine.getRuntimeService()
                .addEventListener(processCompletedEventListener, FlowableEngineEventType.PROCESS_COMPLETED);
    }
}
