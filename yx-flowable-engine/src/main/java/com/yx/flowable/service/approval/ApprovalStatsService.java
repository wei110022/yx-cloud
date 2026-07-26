package com.yx.flowable.service.approval;

import com.yx.flowable.domain.approval.ActivityVO;
import com.yx.flowable.domain.approval.CategoryStatsVO;
import com.yx.flowable.domain.approval.ProcessGroupVO;
import com.yx.flowable.domain.approval.TrendPointVO;

import java.util.List;

/**
 * 审批统计 Service
 * 
 * @author YX
 */
public interface ApprovalStatsService
{
    /**
     * 获取分类统计（待办、已办、抄送、我发起的、我的草稿）
     * 
     * @param userId 用户ID
     * @return 分类统计列表
     */
    List<CategoryStatsVO> getCategoryStats(String userId);

    /**
     * 获取指定分类下按流程定义名称分组的统计数据
     *
     * @param userId   用户 ID
     * @param category 一级分类：todo/done/copy/mine/draft
     * @return 分组统计列表，仅包含 count > 0 的分组项
     */
    List<ProcessGroupVO> getGroupStats(String userId, String category);

    /**
     * 获取审批趋势统计（按天聚合审批完成数）
     *
     * @param userId 用户 ID
     * @param days   统计天数（7 或 30）
     * @return 每日审批完成数列表，长度恰好等于 days
     */
    List<TrendPointVO> getTrendStats(String userId, int days);

    /**
     * 获取最近审批动态
     *
     * @param userId 用户 ID
     * @param limit  返回条数上限
     * @return 审批动态列表，按操作时间降序排列
     */
    List<ActivityVO> getRecentActivities(String userId, int limit);
}
