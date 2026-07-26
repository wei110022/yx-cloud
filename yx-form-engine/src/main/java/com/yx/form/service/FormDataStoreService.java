package com.yx.form.service;

import com.yx.form.domain.req.BizDataListReq;
import com.yx.form.domain.req.BizFieldSyncReq;
import com.yx.form.domain.req.FormDataSaveReq;
import com.yx.form.domain.vo.ApprovalCommentVO;
import com.yx.form.domain.vo.FormDataVO;
import com.yx.form.domain.vo.FormFieldMappingVO;

import java.util.List;
import java.util.Map;

/**
 * 表单数据存储 Service 接口
 *
 * @author YX
 */
public interface FormDataStoreService {

    /**
     * 保存表单数据
     * <p>
     * 根据 engine_type 严格路由写入目标：
     * <ul>
     *   <li>json 引擎 → 仅写入 form_data 表（form_data_json 存完整 JSON），不写入任何动态业务表</li>
     *   <li>table 引擎 → 写入动态业务表（主表 + 明细表）+ form_data 元数据（form_data_json 为 NULL）</li>
     *   <li>engine_type 为空或未知值 → 抛出异常拒绝写入</li>
     * </ul>
     *
     * @param req 保存请求
     * @return 表单数据 VO
     * @throws RuntimeException 当表单定义不存在、引擎类型未配置或引擎类型未知时
     */
    FormDataVO saveFormData(FormDataSaveReq req);

    /**
     * 按流程实例 ID 查询所有提交记录（按提交时间升序）
     *
     * @param processInstanceId 流程实例 ID
     * @return 表单数据 VO 列表
     */
    List<FormDataVO> listByProcessInstanceId(String processInstanceId);

    /**
     * 按流程实例 ID + 任务 ID 查询单条记录
     *
     * @param processInstanceId 流程实例 ID
     * @param taskId            任务 ID
     * @return 表单数据 VO
     */
    FormDataVO getDetail(String processInstanceId, String taskId);

    /**
     * 补偿删除表单数据
     * <p>
     * 表结构引擎→删除物理表记录 + form_data 记录
     * JSON 引擎→标记 form_data 为 invalid
     *
     * @param processInstanceId 流程实例 ID
     * @param taskId            任务 ID（可选，为空时删除该流程实例所有记录）
     */
    void compensate(String processInstanceId, String taskId);

    /**
     * 同步业务表字段（current_assignee、current_task_name、status）
     *
     * @param req 同步请求
     */
    void syncBizField(BizFieldSyncReq req);

    /**
     * 查询审批意见列表（按流程实例 ID，时间升序）
     *
     * @param processInstanceId 流程实例 ID
     * @return 审批意见 VO 列表
     */
    List<ApprovalCommentVO> listComments(String processInstanceId);

    /**
     * 获取列定义（未废弃的 Form_Field_Mapping）
     *
     * @param formDefinitionId 表单定义 ID
     * @return 字段映射 VO 列表
     */
    List<FormFieldMappingVO> getColumns(Long formDefinitionId);

    /**
     * 通用数据列表查询
     *
     * @param req 查询请求（含分页、排序、筛选）
     * @return 业务数据列表
     */
    List<Map<String, Object>> listBizData(BizDataListReq req);

    /**
     * 通用数据列表总数查询
     *
     * @param req 查询请求（含筛选条件）
     * @return 总记录数
     */
    long countBizData(BizDataListReq req);

    /**
     * 按流程实例 ID 更新审批状态
     *
     * @param processInstanceId 流程实例 ID
     * @param approvalStatus    审批状态编码（draft/processing/approved/withdrawn/rejected）
     * @return 更新的记录数
     */
    int updateApprovalStatus(String processInstanceId, String approvalStatus);

    /**
     * 按审批状态分组统计（用于草稿分组统计）
     *
     * @param submitUser     提交人
     * @param approvalStatus 审批状态
     * @return 分组统计列表，每项包含 processDefinitionKey 和 count
     */
    List<Map<String, Object>> getGroupStatsByApprovalStatus(String submitUser, String approvalStatus);

    /**
     * 按主键 ID 查询表单数据详情（草稿回显用）
     *
     * @param id form_data 表主键
     * @return 表单数据 VO（含 formJson 和业务数据）
     */
    FormDataVO getDetailById(Long id);
}
