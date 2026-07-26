package com.yx.flowable.service.approval;

import org.springframework.cache.CacheManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 审批缓存服务
 * 
 * @author YX
 */
@Service
public class ApprovalCacheService
{
    @Autowired(required = false)
    private CacheManager cacheManager;

    /**
     * 清除用户统计缓存
     * 
     * @param userId 用户ID
     */
    public void clearUserStatsCache(String userId)
    {
        if (cacheManager != null) {
            var cache = cacheManager.getCache("approval:stats");
            if (cache != null) {
                cache.evict(userId);
            }
        }
    }

    /**
     * 清除所有统计缓存
     */
    public void clearAllStatsCache()
    {
        if (cacheManager != null) {
            var cache = cacheManager.getCache("approval:stats");
            if (cache != null) {
                cache.clear();
            }
        }
    }
}
