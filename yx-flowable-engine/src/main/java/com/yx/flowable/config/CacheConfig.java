package com.yx.flowable.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 缓存配置
 * 
 * @author YX
 */
@Configuration
@EnableCaching
public class CacheConfig
{
    /**
     * 使用内存缓存（ConcurrentMap）
     * 如果需要Redis缓存，可以替换为RedisCacheManager
     */
    @Bean
    public CacheManager cacheManager()
    {
        return new ConcurrentMapCacheManager(
            "approval:stats",      // 审批统计缓存
            "approval:process"     // 流程定义缓存
        );
    }
}
