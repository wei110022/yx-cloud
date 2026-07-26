package com.yx.flowable.service.approval;

import com.yx.flowable.domain.approval.TaskCardVO;

import java.util.List;

/**
 * 审批卡片 Service
 * 
 * @author YX
 */
public interface ApprovalCardService
{
    /**
     * 获取待办卡片列表
     * 
     * @param userId 用户ID
     * @param processDefinitionKey 流程定义Key（可选）
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 卡片列表
     */
    List<TaskCardVO> getTodoCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize);

    /**
     * 获取待办卡片总数
     * 
     * @param userId 用户ID
     * @param processDefinitionKey 流程定义Key（可选）
     * @return 总数
     */
    long countTodoCards(String userId, String processDefinitionKey);

    /**
     * 获取已办卡片列表
     * 
     * @param userId 用户ID
     * @param processDefinitionKey 流程定义Key（可选）
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 卡片列表
     */
    List<TaskCardVO> getDoneCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize);

    /**
     * 获取已办卡片总数
     * 
     * @param userId 用户ID
     * @param processDefinitionKey 流程定义Key（可选）
     * @return 总数
     */
    long countDoneCards(String userId, String processDefinitionKey);

    /**
     * 获取我发起的卡片列表
     * 
     * @param userId 用户ID
     * @param processDefinitionKey 流程定义Key（可选）
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 卡片列表
     */
    List<TaskCardVO> getMyStartedCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize);

    /**
     * 获取我发起的卡片总数
     * 
     * @param userId 用户ID
     * @param processDefinitionKey 流程定义Key（可选）
     * @return 总数
     */
    long countMyStartedCards(String userId, String processDefinitionKey);
    
    /**
     * 获取抄送卡片列表
     */
    List<TaskCardVO> getCcCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize);
    
    /**
     * 统计抄送卡片数量
     */
    long countCcCards(String userId, String processDefinitionKey);
    
    /**
     * 获取草稿卡片列表
     */
    List<TaskCardVO> getDraftCards(String userId, String processDefinitionKey, Integer pageNum, Integer pageSize);
    
    /**
     * 统计草稿卡片数量
     */
    long countDraftCards(String userId, String processDefinitionKey);
    
    /**
     * 获取待办卡片列表（带筛选条件）
     */
    List<TaskCardVO> getTodoCardsWithFilter(String userId, String processDefinitionKey, 
                                             String status, String startUserName, 
                                             String startTime, String endTime,
                                             Integer pageNum, Integer pageSize);
    
    /**
     * 获取已办卡片列表（带筛选条件）
     */
    List<TaskCardVO> getDoneCardsWithFilter(String userId, String processDefinitionKey, 
                                             String status, String startUserName, 
                                             String startTime, String endTime,
                                             Integer pageNum, Integer pageSize);
}
