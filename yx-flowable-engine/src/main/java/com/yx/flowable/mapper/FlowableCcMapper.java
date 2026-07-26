package com.yx.flowable.mapper;

import com.yx.flowable.domain.approval.FlowableCc;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 审批抄送 Mapper
 *
 * @author YX
 */
@Mapper
public interface FlowableCcMapper
{
    /**
     * 插入抄送记录
     */
    int insert(FlowableCc cc);

    /**
     * 批量插入抄送记录
     */
    int batchInsert(@Param("list") List<FlowableCc> list);

    /**
     * 分页查询用户的抄送记录
     */
    List<FlowableCc> selectByUserId(@Param("userId") String userId,
                                     @Param("processDefinitionKey") String processDefinitionKey,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    /**
     * 统计用户的抄送记录数
     */
    long countByUserId(@Param("userId") String userId,
                       @Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 标记为已读
     */
    int markAsRead(@Param("id") Long id, @Param("userId") String userId);

    /**
     * 批量标记为已读（按流程实例）
     */
    int markAsReadByProcessInstanceId(@Param("processInstanceId") String processInstanceId,
                                       @Param("userId") String userId);
}
