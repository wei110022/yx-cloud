package com.yx.flowable.mapper;

import com.yx.flowable.domain.approval.ActivityVO;
import com.yx.flowable.domain.approval.ProcessGroupVO;
import com.yx.flowable.domain.approval.TrendPointVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 审批分组统计 Mapper
 *
 * @author YX
 */
@Mapper
public interface ApprovalStatsMapper {

    /**
     * 待办分组统计：按流程定义分组统计当前用户的待办任务数
     *
     * @param userId 用户 ID
     * @return 分组统计列表
     */
    List<ProcessGroupVO> selectTodoGroupStats(@Param("userId") String userId);

    /**
     * 已办分组统计：按流程定义分组统计当前用户已完成的任务数
     *
     * @param userId 用户 ID
     * @return 分组统计列表
     */
    List<ProcessGroupVO> selectDoneGroupStats(@Param("userId") String userId);

    /**
     * 抄送分组统计：按流程定义分组统计当前用户被抄送的记录数
     *
     * @param userId 用户 ID
     * @return 分组统计列表
     */
    List<ProcessGroupVO> selectCopyGroupStats(@Param("userId") String userId);

    /**
     * 我发起的分组统计：按流程定义分组统计当前用户发起的流程实例数
     *
     * @param userId 用户 ID
     * @return 分组统计列表
     */
    List<ProcessGroupVO> selectMineGroupStats(@Param("userId") String userId);

    /**
     * 按天聚合审批完成数（趋势统计）
     *
     * @param userId    用户 ID
     * @param startDate 起始日期（yyyy-MM-dd 格式）
     * @return 每日审批完成数列表
     */
    List<TrendPointVO> selectTrendStats(@Param("userId") String userId, @Param("startDate") String startDate);

    /**
     * 查询最近审批动态
     *
     * @param userId 用户 ID
     * @param limit  返回条数上限
     * @return 审批动态列表
     */
    List<ActivityVO> selectRecentActivities(@Param("userId") String userId, @Param("limit") int limit);
}
