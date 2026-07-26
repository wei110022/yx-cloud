package com.yx.flowable.service;

import java.util.List;
import java.util.Map;

/**
 * Flowable 任务服务接口
 *
 * @author Yx
 */
public interface FlowableTaskService
{
    /**
     * 查询用户待办任务

    /**
     * 查询用户待办任务（按流程分类筛选）
     *
     * @param userId 用户 ID
     * @param categoryId 流程分类 ID（可选，为 null 时查询所有）
     * @return 待办任务列表
     */
    List<Map<String, Object>> listTodoTasks(String userId, Long categoryId, Integer pageNum, Integer pageSize);

    /**
     * 查询待办任务总数
     *
     * @param userId 用户 ID
     * @return 待办任务总数
     */
    long countTodoTasks(String userId);

    /**
     * 查询待办任务总数（按流程分类筛选）
     *
     * @param userId 用户 ID
     * @param categoryId 流程分类 ID（可选，为 null 时查询所有）
     * @return 待办任务总数
     */
    long countTodoTasks(String userId, Long categoryId);

    /**
     * 签收任务
     *
     * @param taskId 任务 ID
     * @param userId 用户 ID
     */
    void claimTask(String taskId, String userId);

    /**
     * 完成任务
     *
     * @param taskId 任务 ID
     * @param variables 流程变量（可选）
     */
    void completeTask(String taskId, Map<String, Object> variables);

    /**
     * 委派任务
     *
     * @param taskId 任务 ID
     * @param userId 用户 ID
     */
    void delegateTask(String taskId, String userId);

    /**
     * 转办任务
     *
     * @param taskId 任务 ID
     * @param userId 用户 ID
     */
    void transferTask(String taskId, String userId);
}
