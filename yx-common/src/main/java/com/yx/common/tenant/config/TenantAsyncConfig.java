package com.yx.common.tenant.config;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import com.yx.common.core.context.SecurityContextHolder;

/**
 * 多租户异步线程池配置。
 * <p>
 * 仅当 yx.tenant.enable=true 时装配。声明带上下文传递能力的 TaskExecutor Bean，
 * 作为 {@code @Async} 的默认线程池（Bean 名称 taskExecutor）。
 * 通过 TaskDecorator 将提交线程的 SecurityContextHolder 上下文（含 tenant_id、user_id 等）
 * 复制到执行线程，任务结束后清理，避免异步任务丢失租户上下文导致数据不隔离。
 * <p>
 * 不再实现 AsyncConfigurer，避免与其他模块（如 Spring Boot Admin）的 AsyncConfigurer 冲突。
 *
 * @author YX
 */
@Configuration
@ConditionalOnProperty(prefix = "yx.tenant", name = "enable", havingValue = "true")
public class TenantAsyncConfig
{
    /**
     * 注册带租户上下文传递的线程池，名称为 taskExecutor，Spring 默认用它执行 @Async 方法。
     */
    @Bean("taskExecutor")
    public Executor taskExecutor()
    {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(Runtime.getRuntime().availableProcessors());
        executor.setMaxPoolSize(Runtime.getRuntime().availableProcessors() * 2);
        executor.setQueueCapacity(512);
        executor.setThreadNamePrefix("tenant-async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.setTaskDecorator(contextCopyingDecorator());
        return executor;
    }

    /**
     * 复制提交线程的安全上下文到执行线程。
     */
    private TaskDecorator contextCopyingDecorator()
    {
        return runnable ->
        {
            Map<String, Object> context = new ConcurrentHashMap<>(SecurityContextHolder.getLocalMap());
            return () ->
            {
                SecurityContextHolder.setLocalMap(context);
                try
                {
                    runnable.run();
                }
                finally
                {
                    SecurityContextHolder.remove();
                }
            };
        };
    }
}
