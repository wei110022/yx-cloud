package com.yx.flowable.service;

import java.util.List;
import java.util.Map;

/**
 * 流程历史服务接口
 *
 * @author Yx
 */
public interface ProcessHistoryService
{
    /**
     * 查询已完成流程实例列表
     *
     * @param processDefinitionKey 流程定义 Key（可选）
     * @param startTimeBegin 开始时间起始（可选）
     * @param startTimeEnd 开始时间结束（可选）
     * @return 已完成流程实例列表
     */
    List<Map<String, Object>> listFinishedInstances(String processDefinitionKey, String startTimeBegin, String startTimeEnd);

    /**
     * 查询已完成流程实例总数
     *
     * @param processDefinitionKey 流程定义 Key（可选）
     * @param startTimeBegin 开始时间起始（可选）
     * @param startTimeEnd 开始时间结束（可选）
     * @return 已完成流程实例总数
     */
    long countFinishedInstances(String processDefinitionKey, String startTimeBegin, String startTimeEnd);

    /**
     * 查询用户已办任务列表
     *
     * @param userId 用户 ID
     * @param startTimeBegin 开始时间起始（可选）
     * @param startTimeEnd 开始时间结束（可选）
     * @return 用户已办任务列表
     */
    List<Map<String, Object>> listDoneTasks(String userId, String startTimeBegin, String startTimeEnd, Integer pageNum, Integer pageSize);

    /**
     * 查询用户已办任务总数
     *
     * @param userId 用户 ID
     * @param startTimeBegin 开始时间起始（可选）
     * @param startTimeEnd 开始时间结束（可选）
     * @return 用户已办任务总数
     */
    long countDoneTasks(String userId, String startTimeBegin, String startTimeEnd);

    /**
     * 查询流程实例审批记录（有序活动列表）
     *
     * @param processInstanceId 流程实例 ID
     * @return 审批记录列表
     */
    List<Map<String, Object>> listActivities(String processInstanceId);
}
