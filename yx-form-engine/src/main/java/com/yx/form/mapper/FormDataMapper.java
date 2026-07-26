package com.yx.form.mapper;

import com.yx.form.domain.FormData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 表单提交数据 Mapper 接口
 *
 * @author YX
 */
@Mapper
public interface FormDataMapper {

    int insert(FormData formData);

    /**
     * 更新表单数据（审批节点提交时更新，不新增）
     */
    int updateFormData(FormData formData);

    /**
     * 更新当前处理人和处理节点（由 Listener 调用）
     */
    int updateCurrentTask(@Param("processInstanceId") String processInstanceId,
                          @Param("currentAssignee") String currentAssignee,
                          @Param("currentTaskId") String currentTaskId,
                          @Param("currentTaskName") String currentTaskName);

    FormData selectById(Long id);

    /**
     * 按流程实例 ID 查询有效记录（唯一一条）
     */
    List<FormData> selectByProcessInstanceId(String processInstanceId);

    /**
     * 按流程实例 ID 查询单条有效记录
     */
    FormData selectOneByProcessInstanceId(String processInstanceId);

    /**
     * 更新数据状态（用于补偿删除标记 invalid）
     */
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /**
     * 按流程实例 ID 更新状态（补偿时用）
     */
    int updateStatusByProcessInstanceId(@Param("processInstanceId") String processInstanceId,
                                         @Param("status") String status);

    /**
     * 物理删除（表结构引擎补偿用）
     */
    int deleteById(Long id);

    /**
     * 按流程实例 ID 物理删除
     */
    int deleteByProcessInstanceId(String processInstanceId);

    /**
     * 按表单定义 ID 查询所有有效记录（JSON 引擎通用列表查询用）
     */
    List<FormData> selectByFormDefinitionId(Long formDefinitionId);

    /**
     * 按流程实例 ID 更新审批状态
     */
    int updateApprovalStatusByProcessInstanceId(@Param("processInstanceId") String processInstanceId,
                                                 @Param("approvalStatus") String approvalStatus);

    /**
     * 按审批状态和提交人分组统计草稿数量
     *
     * @param submitUser     提交人
     * @param approvalStatus 审批状态
     * @return 分组统计列表，每项包含 process_definition_key 和 count
     */
    List<Map<String, Object>> selectGroupStatsByApprovalStatus(@Param("submitUser") String submitUser,
                                                                @Param("approvalStatus") String approvalStatus);

    /**
     * 按流程定义 Key 统计记录数
     */
    int countByProcessDefinitionKey(@Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 按流程定义 Key 物理删除
     */
    int deleteByProcessDefinitionKey(@Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 按提交人和审批状态分页查询草稿列表
     */
    List<FormData> selectBySubmitUserAndApprovalStatus(@Param("submitUser") String submitUser,
                                                        @Param("approvalStatus") String approvalStatus,
                                                        @Param("processDefinitionKey") String processDefinitionKey,
                                                        @Param("offset") int offset,
                                                        @Param("limit") int limit);

    /**
     * 按提交人和审批状态统计数量
     */
    int countBySubmitUserAndApprovalStatus(@Param("submitUser") String submitUser,
                                            @Param("approvalStatus") String approvalStatus,
                                            @Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 按 ID 物理删除草稿
     */
    int deleteByIdAndSubmitUser(@Param("id") Long id, @Param("submitUser") String submitUser);
}
