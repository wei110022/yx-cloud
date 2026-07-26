package com.yx.form.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.yx.form.common.utils.SnowflakeIdGenerator;
import com.yx.form.domain.FormData;
import com.yx.form.domain.FormDefinition;
import com.yx.form.domain.FormFieldMapping;
import com.yx.form.domain.enums.ApprovalStatus;
import com.yx.form.domain.req.BizFieldSyncReq;
import com.yx.form.domain.req.FormDataSaveReq;
import com.yx.form.domain.req.BizDataListReq;
import com.yx.form.domain.vo.ApprovalCommentVO;
import com.yx.form.domain.vo.FormDataVO;
import com.yx.form.domain.vo.FormFieldMappingVO;
import com.yx.form.mapper.FormDataMapper;
import com.yx.form.mapper.FormDefinitionMapper;
import com.yx.form.service.FieldMappingService;
import com.yx.form.service.FormDataStoreService;
import com.yx.form.common.utils.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 表单数据存储 Service 实现
 *
 * @author YX
 */
@Service
public class FormDataStoreServiceImpl implements FormDataStoreService {

    private static final Logger log = LoggerFactory.getLogger(FormDataStoreServiceImpl.class);

    private static final java.time.format.DateTimeFormatter DATE_FORMAT = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private FormDataMapper formDataMapper;

    @Autowired
    private FormDefinitionMapper formDefinitionMapper;

    @Autowired
    private FieldMappingService fieldMappingService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ==================== 保存表单数据 ====================

    @Override
    public FormDataVO saveFormData(FormDataSaveReq req) {
        // 1. 查询表单定义，获取 formKey 和 engineType
        FormDefinition formDef = formDefinitionMapper.selectById(req.getFormDefinitionId());
        if (formDef == null) {
            throw new RuntimeException("表单定义不存在，id=" + req.getFormDefinitionId());
        }

        String engineType = formDef.getEngineType();

        // 2. 校验引擎类型：为空时拒绝写入
        if (StringUtils.isBlank(engineType)) {
            throw new RuntimeException("表单引擎类型未配置，无法保存数据");
        }

        String formKey = formDef.getFormKey();

        // 3. 判断是首次提交（INSERT）还是审批节点更新（UPDATE）
        FormData existing = formDataMapper.selectOneByProcessInstanceId(req.getProcessInstanceId());

        if (existing == null) {
            // 首次提交（发起申请）：INSERT
            Date now = new Date();
            FormData formData = new FormData();
            formData.setId(SnowflakeIdGenerator.nextId());
            formData.setProcessInstanceId(req.getProcessInstanceId());
            formData.setProcessDefinitionKey(req.getProcessDefinitionKey());
            formData.setFormDefinitionId(req.getFormDefinitionId());
            formData.setSubmitUser(req.getSubmitUser());
            formData.setSubmitTime(now);
            formData.setDeptId(req.getDeptId());
            formData.setDeptName(req.getDeptName());
            formData.setCreateBy(req.getSubmitUser());
            formData.setStatus("valid");
            formData.setCreateTime(now);
            // 发起时直接写入当前处理人和节点（由 Controller 同步查询后传入）
            formData.setCurrentAssignee(req.getCurrentAssignee());
            formData.setCurrentTaskId(req.getCurrentTaskId());
            formData.setCurrentTaskName(req.getCurrentTaskName());

            // 暂存时设置审批状态为草稿
            if ("draft".equals(req.getStatus())) {
                formData.setApprovalStatus(ApprovalStatus.DRAFT.getCode());
            }

            switch (engineType) {
                case "json":
                    return insertToFormDataTable(req, formDef, formData);
                case "table":
                    return insertToBizTable(req, formDef, formData, formKey);
                default:
                    throw new RuntimeException("未知的引擎类型: " + engineType);
            }
        } else {
            // 审批节点提交：UPDATE（只更新表单数据，不新增记录）
            switch (engineType) {
                case "json":
                    return updateFormDataTable(req, formDef, existing);
                case "table":
                    return updateBizTable(req, formDef, existing, formKey);
                default:
                    throw new RuntimeException("未知的引擎类型: " + engineType);
            }
        }
    }

    /**
     * JSON 引擎：首次提交，INSERT form_data 表
     */
    private FormDataVO insertToFormDataTable(FormDataSaveReq req, FormDefinition formDef, FormData formData) {
        JSONObject jsonObj = new JSONObject();
        jsonObj.put("formData", req.getFormData());
        jsonObj.put("detailData", req.getDetailData());
        formData.setFormDataJson(jsonObj.toJSONString());
        formDataMapper.insert(formData);
        return convertToVO(formData, formDef.getFormJson(), req.getFormData(), req.getDetailData());
    }

    /**
     * JSON 引擎：审批节点提交，UPDATE form_data 表（合并而非覆盖）
     */
    private FormDataVO updateFormDataTable(FormDataSaveReq req, FormDefinition formDef, FormData existing) {
        // 读取原有 JSON 数据
        JSONObject existingJson = null;
        if (existing.getFormDataJson() != null && !existing.getFormDataJson().isEmpty()) {
            existingJson = JSON.parseObject(existing.getFormDataJson());
        }
        if (existingJson == null) {
            existingJson = new JSONObject();
        }

        // 合并主表数据：只覆盖本次传入的字段，保留原有字段
        JSONObject existingFormData = existingJson.getJSONObject("formData");
        if (existingFormData == null) {
            existingFormData = new JSONObject();
        }
        if (req.getFormData() != null) {
            existingFormData.putAll(req.getFormData());
        }

        // 合并明细表数据：传入的 key 覆盖，未传入的 key 保留
        JSONObject existingDetailData = existingJson.getJSONObject("detailData");
        if (existingDetailData == null) {
            existingDetailData = new JSONObject();
        }
        if (req.getDetailData() != null) {
            existingDetailData.putAll(req.getDetailData());
        }

        JSONObject jsonObj = new JSONObject();
        jsonObj.put("formData", existingFormData);
        jsonObj.put("detailData", existingDetailData);
        existing.setFormDataJson(jsonObj.toJSONString());
        existing.setUpdateBy(req.getSubmitUser());
        existing.setUpdateTime(new Date());
        formDataMapper.updateFormData(existing);
        return convertToVO(existing, formDef.getFormJson(), existingFormData, req.getDetailData());
    }

    /**
     * 表结构引擎：首次提交，INSERT form_data 元数据 + 物理主表
     */
    private FormDataVO insertToBizTable(FormDataSaveReq req, FormDefinition formDef, FormData formData, String formKey) {
        formData.setFormDataJson(null);
        formDataMapper.insert(formData);

        // 写入主表
        Long mainId = insertMainTableData(formKey, req, formData.getId());

        // 写入明细表
        if (req.getDetailData() != null && !req.getDetailData().isEmpty()) {
            for (Map.Entry<String, List<Map<String, Object>>> entry : req.getDetailData().entrySet()) {
                insertDetailTableData(formKey, entry.getKey(), mainId, entry.getValue());
            }
        }

        return convertToVO(formData, formDef.getFormJson(), req.getFormData(), req.getDetailData());
    }

    /**
     * 表结构引擎：审批节点提交，UPDATE 物理主表 + 明细表
     */
    private FormDataVO updateBizTable(FormDataSaveReq req, FormDefinition formDef, FormData existing, String formKey) {
        // 更新主表业务字段
        updateMainTableData(formKey, req);

        // 更新明细表：先删后插
        if (req.getDetailData() != null && !req.getDetailData().isEmpty()) {
            // 查主表 id
            Map<String, Object> mainRow = loadMainTableRow(formKey, req.getProcessInstanceId());
            if (mainRow != null) {
                Object mainId = getValueIgnoreCase(mainRow, "id");
                if (mainId != null) {
                    for (Map.Entry<String, List<Map<String, Object>>> entry : req.getDetailData().entrySet()) {
                        deleteDetailTableDataByMainId(formKey, entry.getKey(), ((Number) mainId).longValue());
                        insertDetailTableData(formKey, entry.getKey(), ((Number) mainId).longValue(), entry.getValue());
                    }
                }
            }
        }

        // 更新 form_data 元数据的 update_time
        existing.setUpdateBy(req.getSubmitUser());
        existing.setUpdateTime(new Date());
        formDataMapper.updateFormData(existing);

        return convertToVO(existing, formDef.getFormJson(), req.getFormData(), req.getDetailData());
    }

    // ==================== 查询表单数据 ====================

    @Override
    public List<FormDataVO> listByProcessInstanceId(String processInstanceId) {
        List<FormData> records = formDataMapper.selectByProcessInstanceId(processInstanceId);
        return records.stream().map(this::loadFormDataVO).collect(Collectors.toList());
    }

    @Override
    public FormDataVO getDetail(String processInstanceId, String taskId) {
        // taskId 参数已废弃，一个流程实例只有一条 form_data 记录
        FormData record = formDataMapper.selectOneByProcessInstanceId(processInstanceId);
        if (record == null) {
            return null;
        }
        return loadFormDataVO(record);
    }

    /**
     * 加载完整的 FormDataVO（含 formJson 和业务数据）
     */
    private FormDataVO loadFormDataVO(FormData record) {
        // 加载 FormDefinition 获取 formJson
        FormDefinition formDef = formDefinitionMapper.selectById(record.getFormDefinitionId());
        String formJson = null;
        String engineType = null;
        String formKey = null;

        if (formDef != null) {
            formJson = formDef.getFormJson();
            engineType = formDef.getEngineType();
            formKey = formDef.getFormKey();
        }

        Map<String, Object> formDataMap = null;
        Map<String, List<Map<String, Object>>> detailDataMap = null;

        if ("table".equals(engineType) && formKey != null) {
            // 表结构引擎：从物理表读取数据
            Map<String, Object> mainRow = loadMainTableRow(formKey, record.getProcessInstanceId());
            if (mainRow != null) {
                formDataMap = convertRowToFormData(mainRow, formKey, null);
                Object mainId = getValueIgnoreCase(mainRow, "id");
                if (mainId != null) {
                    detailDataMap = loadDetailTableData(formKey, ((Number) mainId).longValue());
                }
            }
        } else if (record.getFormDataJson() != null && !record.getFormDataJson().isEmpty()) {
            // JSON 引擎：从 form_data_json 解析
            JSONObject jsonObj = JSON.parseObject(record.getFormDataJson());
            if (jsonObj != null) {
                formDataMap = jsonObj.getJSONObject("formData");
                JSONObject detailObj = jsonObj.getJSONObject("detailData");
                if (detailObj != null) {
                    detailDataMap = new LinkedHashMap<>();
                    for (String key : detailObj.keySet()) {
                        detailDataMap.put(key, (List<Map<String, Object>>) detailObj.get(key));
                    }
                }
            }
        }

        return convertToVO(record, formJson, formDataMap, detailDataMap);
    }

    // ==================== 补偿删除 ====================

    @Override
    public void compensate(String processInstanceId, String taskId) {
        // taskId 参数已废弃，按 processInstanceId 操作唯一记录
        FormData record = formDataMapper.selectOneByProcessInstanceId(processInstanceId);
        if (record == null) {
            return;
        }

        FormDefinition formDef = formDefinitionMapper.selectById(record.getFormDefinitionId());
        String engineType = formDef != null ? formDef.getEngineType() : "json";

        if ("table".equals(engineType) && formDef != null) {
            String formKey = formDef.getFormKey();
            try {
                deleteDetailTableData(formKey, processInstanceId);
                deleteMainTableData(formKey, processInstanceId);
            } catch (Exception e) {
                log.error("补偿删除物理表数据失败, processInstanceId={}, formKey={}: {}",
                        processInstanceId, formKey, e.getMessage(), e);
            }
            formDataMapper.deleteById(record.getId());
        } else {
            // JSON 引擎：标记 form_data 为 invalid
            formDataMapper.updateStatus(record.getId(), "invalid");
        }
    }

    // ==================== 同步业务表字段 ====================

    @Override
    public void syncBizField(BizFieldSyncReq req) {
        // 1. 更新 form_data 表的 current_assignee / current_task_name
        formDataMapper.updateCurrentTask(
                req.getProcessInstanceId(),
                req.getCurrentAssignee(),
                req.getCurrentTaskId(),
                req.getCurrentTaskName()
        );

        // 2. 如果是 table 引擎，同步更新物理业务表
        List<FormData> records = formDataMapper.selectByProcessInstanceId(req.getProcessInstanceId());
        if (records.isEmpty()) {
            return;
        }

        FormData firstRecord = records.get(0);
        FormDefinition formDef = formDefinitionMapper.selectById(firstRecord.getFormDefinitionId());
        if (formDef == null || !"table".equals(formDef.getEngineType())) {
            return;
        }

        String tableName = "form_biz_" + formDef.getFormKey();
        List<String> setClauses = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        if (req.getCurrentAssignee() != null) {
            setClauses.add("current_assignee = ?");
            params.add(req.getCurrentAssignee());
        }
        if (req.getCurrentTaskName() != null) {
            setClauses.add("current_task_name = ?");
            params.add(req.getCurrentTaskName());
        }
        if (req.getStatus() != null) {
            setClauses.add("status = ?");
            params.add(req.getStatus());
        }

        if (setClauses.isEmpty()) {
            return;
        }

        String sql = "UPDATE `" + tableName + "` SET " + String.join(", ", setClauses)
                + " WHERE process_instance_id = ?";
        params.add(req.getProcessInstanceId());

        try {
            jdbcTemplate.update(sql, params.toArray());
        } catch (Exception e) {
            log.error("同步业务表字段失败, table={}, processInstanceId={}: {}",
                    tableName, req.getProcessInstanceId(), e.getMessage(), e);
        }
    }

    // ==================== 审批意见查询 ====================

    @Override
    public List<ApprovalCommentVO> listComments(String processInstanceId) {
        // 审批意见从 ACT_HI_COMMENT 查询，此方法已废弃，返回空列表
        // 时间线由 ApprovalDetailServiceImpl.buildComments 负责
        return Collections.emptyList();
    }

    // ==================== 审批状态更新 ====================

    @Override
    public int updateApprovalStatus(String processInstanceId, String approvalStatus) {
        if (StringUtils.isBlank(processInstanceId)) {
            throw new RuntimeException("流程实例 ID 不能为空");
        }
        ApprovalStatus status = ApprovalStatus.getByCode(approvalStatus);
        if (status == null) {
            throw new RuntimeException("无效的审批状态: " + approvalStatus);
        }
        return formDataMapper.updateApprovalStatusByProcessInstanceId(processInstanceId, approvalStatus);
    }

    @Override
    public List<Map<String, Object>> getGroupStatsByApprovalStatus(String submitUser, String approvalStatus) {
        return formDataMapper.selectGroupStatsByApprovalStatus(submitUser, approvalStatus);
    }

    @Override
    public FormDataVO getDetailById(Long id) {
        FormData record = formDataMapper.selectById(id);
        if (record == null) {
            return null;
        }
        return loadFormDataVO(record);
    }

    // ==================== 通用数据列表查询 ====================

    @Override
    public List<FormFieldMappingVO> getColumns(Long formDefinitionId) {
        return fieldMappingService.listByFormDefinitionId(formDefinitionId);
    }

    @Override
    public List<Map<String, Object>> listBizData(BizDataListReq req) {
        FormDefinition formDef = formDefinitionMapper.selectById(req.getFormDefinitionId());
        if (formDef == null) {
            throw new RuntimeException("表单定义不存在，id=" + req.getFormDefinitionId());
        }

        if ("table".equals(formDef.getEngineType())) {
            return listBizDataFromTable(formDef, req);
        } else {
            return listBizDataFromJson(formDef, req);
        }
    }

    @Override
    public long countBizData(BizDataListReq req) {
        FormDefinition formDef = formDefinitionMapper.selectById(req.getFormDefinitionId());
        if (formDef == null) {
            throw new RuntimeException("表单定义不存在，id=" + req.getFormDefinitionId());
        }

        if ("table".equals(formDef.getEngineType())) {
            return countBizDataFromTable(formDef, req);
        } else {
            return countBizDataFromJson(formDef, req);
        }
    }

    /**
     * 表结构引擎：从物理业务表查询数据列表
     */
    private List<Map<String, Object>> listBizDataFromTable(FormDefinition formDef, BizDataListReq req) {
        String tableName = "form_biz_" + formDef.getFormKey();
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formDef.getFormKey());

        // 只取主表字段映射
        List<FormFieldMapping> mainMappings = mappings.stream()
                .filter(m -> m.getDetailKey() == null || m.getDetailKey().isEmpty())
                .collect(Collectors.toList());

        // 构建已知列名集合（用于 SQL 注入防护）
        Set<String> validColumns = new HashSet<>();
        Map<String, String> columnToFieldId = new LinkedHashMap<>();
        for (FormFieldMapping m : mainMappings) {
            validColumns.add(m.getColumnName());
            columnToFieldId.put(m.getColumnName(), m.getFieldId());
        }
        // 固定列也是合法列
        List<String> fixedColumns = List.of("id", "process_instance_id", "process_definition_key",
                "form_definition_id",
                "submit_user", "submit_time", "comment", "action",
                "status", "current_assignee", "current_task_name",
                "dept_id", "dept_name", "create_by", "create_time",
                "update_by", "update_time");
        validColumns.addAll(fixedColumns);

        // 构建 SELECT 列
        List<String> selectCols = new ArrayList<>(fixedColumns);
        for (FormFieldMapping m : mainMappings) {
            selectCols.add(m.getColumnName());
        }
        String columnStr = selectCols.stream().map(c -> "`" + c + "`").collect(Collectors.joining(", "));

        StringBuilder sql = new StringBuilder("SELECT " + columnStr + " FROM `" + tableName + "`");
        List<Object> params = new ArrayList<>();

        // WHERE 筛选
        List<String> whereClauses = buildWhereClausesForTable(req.getFilters(), validColumns, columnToFieldId, mainMappings, params);
        if (!whereClauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", whereClauses));
        }

        // ORDER BY 排序
        appendOrderByForTable(sql, req.getSortField(), req.getSortOrder(), validColumns, columnToFieldId);

        // LIMIT 分页
        int pageNum = req.getPageNum() != null && req.getPageNum() > 0 ? req.getPageNum() : 1;
        int pageSize = req.getPageSize() != null && req.getPageSize() > 0 ? req.getPageSize() : 10;
        int offset = (pageNum - 1) * pageSize;
        sql.append(" LIMIT ?, ?");
        params.add(offset);
        params.add(pageSize);

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            // 将列名转换为 fieldId（camelCase）
            return rows.stream()
                    .map(row -> convertBizRow(row, columnToFieldId))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询业务表数据失败, table={}: {}", tableName, e.getMessage(), e);
            return List.of();
        }
    }

    /**
     * 表结构引擎：统计总数
     */
    private long countBizDataFromTable(FormDefinition formDef, BizDataListReq req) {
        String tableName = "form_biz_" + formDef.getFormKey();
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formDef.getFormKey());

        List<FormFieldMapping> mainMappings = mappings.stream()
                .filter(m -> m.getDetailKey() == null || m.getDetailKey().isEmpty())
                .collect(Collectors.toList());

        Set<String> validColumns = new HashSet<>();
        Map<String, String> columnToFieldId = new LinkedHashMap<>();
        for (FormFieldMapping m : mainMappings) {
            validColumns.add(m.getColumnName());
            columnToFieldId.put(m.getColumnName(), m.getFieldId());
        }
        validColumns.addAll(List.of("id", "process_instance_id", "process_definition_key",
                "form_definition_id",
                "submit_user", "submit_time", "comment", "action",
                "status", "current_assignee", "current_task_name",
                "dept_id", "dept_name", "create_by", "create_time",
                "update_by", "update_time"));

        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM `" + tableName + "`");
        List<Object> params = new ArrayList<>();

        List<String> whereClauses = buildWhereClausesForTable(req.getFilters(), validColumns, columnToFieldId, mainMappings, params);
        if (!whereClauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", whereClauses));
        }

        try {
            Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
            return count != null ? count : 0;
        } catch (Exception e) {
            log.error("统计业务表数据失败, table={}: {}", tableName, e.getMessage(), e);
            return 0;
        }
    }

    /**
     * 构建 WHERE 子句（表结构引擎）
     * filters 的 key 为 fieldId（camelCase），需转换为 columnName
     */
    private List<String> buildWhereClausesForTable(Map<String, String> filters, Set<String> validColumns,
                                                    Map<String, String> columnToFieldId,
                                                    List<FormFieldMapping> mainMappings, List<Object> params) {
        List<String> whereClauses = new ArrayList<>();
        if (filters == null || filters.isEmpty()) {
            return whereClauses;
        }

        // 构建 fieldId → columnName 反向映射
        Map<String, String> fieldIdToColumn = new LinkedHashMap<>();
        for (FormFieldMapping m : mainMappings) {
            fieldIdToColumn.put(m.getFieldId(), m.getColumnName());
        }
        // 固定列的 fieldId 就是列名本身
        for (String col : List.of("id", "process_instance_id", "process_definition_key",
                "form_definition_id",
                "submit_user", "submit_time", "comment", "action",
                "status", "current_assignee", "current_task_name",
                "dept_id", "dept_name", "create_by")) {
            fieldIdToColumn.put(col, col);
        }

        for (Map.Entry<String, String> entry : filters.entrySet()) {
            String fieldId = entry.getKey();
            String value = entry.getValue();
            if (value == null || value.isEmpty()) {
                continue;
            }

            String columnName = fieldIdToColumn.get(fieldId);
            if (columnName == null || !validColumns.contains(columnName)) {
                // 跳过无效的筛选字段，防止 SQL 注入
                continue;
            }

            whereClauses.add("`" + columnName + "` LIKE ?");
            params.add("%" + value + "%");
        }
        return whereClauses;
    }

    /**
     * 追加 ORDER BY 子句（表结构引擎）
     * sortField 为 fieldId（camelCase），需转换为 columnName
     */
    private void appendOrderByForTable(StringBuilder sql, String sortField, String sortOrder,
                                        Set<String> validColumns, Map<String, String> columnToFieldId) {
        if (sortField == null || sortField.isEmpty()) {
            sql.append(" ORDER BY `create_time` DESC");
            return;
        }

        // 构建 fieldId → columnName 反向映射
        Map<String, String> fieldIdToColumn = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : columnToFieldId.entrySet()) {
            fieldIdToColumn.put(entry.getValue(), entry.getKey());
        }
        // 固定列
        for (String col : List.of("id", "process_instance_id", "process_definition_key",
                "status", "current_assignee", "current_task_name",
                "dept_id", "dept_name", "create_by", "create_time", "update_by", "update_time")) {
            fieldIdToColumn.put(col, col);
        }

        String columnName = fieldIdToColumn.get(sortField);
        if (columnName == null || !validColumns.contains(columnName)) {
            sql.append(" ORDER BY `create_time` DESC");
            return;
        }

        String direction = "asc".equalsIgnoreCase(sortOrder) ? "ASC" : "DESC";
        sql.append(" ORDER BY `").append(columnName).append("` ").append(direction);
    }

    /**
     * 将物理表行数据转换为前端友好格式（columnName → fieldId + 固定列保留）
     */
    private Map<String, Object> convertBizRow(Map<String, Object> row, Map<String, String> columnToFieldId) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            String colName = entry.getKey().toLowerCase();
            // 固定列直接保留
            if (List.of("id", "process_instance_id", "process_definition_key",
                    "form_definition_id",
                    "submit_user", "submit_time", "comment", "action",
                    "status", "current_assignee", "current_task_name",
                    "dept_id", "dept_name", "create_by", "create_time",
                    "update_by", "update_time")
                    .contains(colName)) {
                result.put(colName, entry.getValue());
            }
            // 业务列转换为 fieldId
            String fieldId = columnToFieldId.get(colName);
            if (fieldId != null) {
                result.put(fieldId, entry.getValue());
            }
        }
        return result;
    }

    /**
     * JSON 引擎：从 form_data 表查询并 JSON 解析
     */
    private List<Map<String, Object>> listBizDataFromJson(FormDefinition formDef, BizDataListReq req) {
        List<FormData> records = formDataMapper.selectByFormDefinitionId(req.getFormDefinitionId());

        // 解析每条记录的 JSON 数据
        List<Map<String, Object>> allRows = new ArrayList<>();
        for (FormData record : records) {
            Map<String, Object> row = parseJsonRecordToRow(record);
            if (row != null) {
                allRows.add(row);
            }
        }

        // 内存筛选
        if (req.getFilters() != null && !req.getFilters().isEmpty()) {
            allRows = allRows.stream().filter(row -> {
                for (Map.Entry<String, String> filter : req.getFilters().entrySet()) {
                    String fieldId = filter.getKey();
                    String filterValue = filter.getValue();
                    if (filterValue == null || filterValue.isEmpty()) {
                        continue;
                    }
                    Object val = row.get(fieldId);
                    if (val == null || !String.valueOf(val).toLowerCase().contains(filterValue.toLowerCase())) {
                        return false;
                    }
                }
                return true;
            }).collect(Collectors.toList());
        }

        // 内存排序
        if (req.getSortField() != null && !req.getSortField().isEmpty()) {
            String sortField = req.getSortField();
            boolean asc = "asc".equalsIgnoreCase(req.getSortOrder());
            allRows.sort((a, b) -> {
                Object va = a.get(sortField);
                Object vb = b.get(sortField);
                return compareValues(va, vb, asc);
            });
        }

        // 内存分页
        int pageNum = req.getPageNum() != null && req.getPageNum() > 0 ? req.getPageNum() : 1;
        int pageSize = req.getPageSize() != null && req.getPageSize() > 0 ? req.getPageSize() : 10;
        int offset = (pageNum - 1) * pageSize;
        if (offset >= allRows.size()) {
            return List.of();
        }
        int end = Math.min(offset + pageSize, allRows.size());
        return allRows.subList(offset, end);
    }

    /**
     * JSON 引擎：统计总数
     */
    private long countBizDataFromJson(FormDefinition formDef, BizDataListReq req) {
        List<FormData> records = formDataMapper.selectByFormDefinitionId(req.getFormDefinitionId());

        if (req.getFilters() == null || req.getFilters().isEmpty()) {
            return records.size();
        }

        // 需要解析 JSON 后筛选再统计
        long count = 0;
        for (FormData record : records) {
            Map<String, Object> row = parseJsonRecordToRow(record);
            if (row == null) {
                continue;
            }
            boolean match = true;
            for (Map.Entry<String, String> filter : req.getFilters().entrySet()) {
                String fieldId = filter.getKey();
                String filterValue = filter.getValue();
                if (filterValue == null || filterValue.isEmpty()) {
                    continue;
                }
                Object val = row.get(fieldId);
                if (val == null || !String.valueOf(val).toLowerCase().contains(filterValue.toLowerCase())) {
                    match = false;
                    break;
                }
            }
            if (match) {
                count++;
            }
        }
        return count;
    }

    /**
     * 将 form_data 记录解析为扁平行数据（JSON 引擎用）
     */
    private Map<String, Object> parseJsonRecordToRow(FormData record) {
        if (record.getFormDataJson() == null || record.getFormDataJson().isEmpty()) {
            return null;
        }
        JSONObject jsonObj = JSON.parseObject(record.getFormDataJson());
        if (jsonObj == null) {
            return null;
        }

        Map<String, Object> row = new LinkedHashMap<>();
        // 元数据字段
        row.put("id", record.getId());
        row.put("process_instance_id", record.getProcessInstanceId());
        row.put("status", record.getStatus());
        row.put("create_by", record.getSubmitUser());
        row.put("create_time", record.getSubmitTime());

        // 业务字段
        JSONObject formData = jsonObj.getJSONObject("formData");
        if (formData != null) {
            row.putAll(formData);
        }
        return row;
    }

    /**
     * 比较两个值（用于 JSON 引擎内存排序）
     */
    @SuppressWarnings("unchecked")
    private int compareValues(Object a, Object b, boolean asc) {
        if (a == null && b == null) return 0;
        if (a == null) return asc ? -1 : 1;
        if (b == null) return asc ? 1 : -1;

        int result;
        if (a instanceof Comparable && b instanceof Comparable && a.getClass().equals(b.getClass())) {
            result = ((Comparable<Object>) a).compareTo(b);
        } else {
            result = String.valueOf(a).compareTo(String.valueOf(b));
        }
        return asc ? result : -result;
    }

    // ==================== 物理表操作（主表） ====================

    /**
     * 更新主表业务字段（审批节点提交时调用）
     */
    private void updateMainTableData(String formKey, FormDataSaveReq req) {
        String tableName = "form_biz_" + formKey;
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formKey);
        List<FormFieldMapping> mainMappings = mappings.stream()
                .filter(m -> m.getDetailKey() == null || m.getDetailKey().isEmpty())
                .collect(Collectors.toList());

        if (req.getFormData() == null || req.getFormData().isEmpty()) {
            return;
        }

        List<String> setClauses = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        for (FormFieldMapping mapping : mainMappings) {
            Object val = req.getFormData().get(mapping.getFieldId());
            if (val != null) {
                setClauses.add("`" + mapping.getColumnName() + "` = ?");
                params.add(convertValueForDb(val));
            }
        }

        if (setClauses.isEmpty()) {
            return;
        }

        String sql = "UPDATE `" + tableName + "` SET " + String.join(", ", setClauses)
                + " WHERE process_instance_id = ?";
        params.add(req.getProcessInstanceId());

        try {
            jdbcTemplate.update(sql, params.toArray());
        } catch (Exception e) {
            log.error("更新主表数据失败, table={}: {}", tableName, e.getMessage(), e);
            throw new RuntimeException("更新主表数据失败: " + e.getMessage(), e);
        }
    }

    /**
     * 按 mainId 删除明细表数据（更新明细时先删后插）
     */
    private void deleteDetailTableDataByMainId(String formKey, String detailKey, Long mainId) {
        String tableName = "form_biz_" + formKey + "_detail_" + detailKey;
        String sql = "DELETE FROM `" + tableName + "` WHERE main_id = ?";
        try {
            jdbcTemplate.update(sql, mainId);
        } catch (Exception e) {
            log.error("删除明细表数据失败, table={}: {}", tableName, e.getMessage(), e);
        }
    }

    /**
     * 写入主表数据
     *
     * @return 主表自增 ID
     */
    private Long insertMainTableData(String formKey, FormDataSaveReq req, Long formDataId) {
        String tableName = "form_biz_" + formKey;
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formKey);

        // 分离主表字段映射（detailKey 为空的）
        List<FormFieldMapping> mainMappings = mappings.stream()
                .filter(m -> m.getDetailKey() == null || m.getDetailKey().isEmpty())
                .collect(Collectors.toList());

        // 构建列名和值
        List<String> columns = new ArrayList<>(List.of(
                "process_instance_id", "process_definition_key", "status",
                "current_assignee", "current_task_id", "current_task_name",
                "dept_id", "dept_name", "create_by"));
        List<Object> values = new ArrayList<>(List.of(
                req.getProcessInstanceId(),
                req.getProcessDefinitionKey() != null ? req.getProcessDefinitionKey() : "",
                "draft",  // 初始状态为草稿，由 Listener 更新
                req.getCurrentAssignee() != null ? req.getCurrentAssignee() : "",
                req.getCurrentTaskId() != null ? req.getCurrentTaskId() : "",
                req.getCurrentTaskName() != null ? req.getCurrentTaskName() : "",
                req.getDeptId() != null ? req.getDeptId() : "",
                req.getDeptName() != null ? req.getDeptName() : "",
                req.getSubmitUser() != null ? req.getSubmitUser() : ""));

        // 添加业务字段
        if (req.getFormData() != null) {
            for (FormFieldMapping mapping : mainMappings) {
                Object val = req.getFormData().get(mapping.getFieldId());
                if (val != null) {
                    columns.add(mapping.getColumnName());
                    values.add(convertValueForDb(val));
                }
            }
        }

        String columnStr = columns.stream().map(c -> "`" + c + "`").collect(Collectors.joining(", "));
        String placeholders = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
        String sql = "INSERT INTO `" + tableName + "` (" + columnStr + ") VALUES (" + placeholders + ")";

        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                for (int i = 0; i < values.size(); i++) {
                    ps.setObject(i + 1, values.get(i));
                }
                return ps;
            }, keyHolder);
            Number key = keyHolder.getKey();
            return key != null ? key.longValue() : null;
        } catch (Exception e) {
            log.error("写入主表数据失败, table={}: {}", tableName, e.getMessage(), e);
            throw new RuntimeException("写入主表数据失败: " + e.getMessage(), e);
        }
    }

    /**
     * 写入明细表数据
     */
    private void insertDetailTableData(String formKey, String detailKey, Long mainId,
                                       List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty() || mainId == null) {
            return;
        }

        String tableName = "form_biz_" + formKey + "_detail_" + detailKey;
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formKey);

        // 筛选该明细表的字段映射
        List<FormFieldMapping> detailMappings = mappings.stream()
                .filter(m -> detailKey.equals(m.getDetailKey()))
                .collect(Collectors.toList());

        for (int rowIdx = 0; rowIdx < rows.size(); rowIdx++) {
            Map<String, Object> row = rows.get(rowIdx);

            List<String> columns = new ArrayList<>(List.of("main_id", "sort_order"));
            List<Object> values = new ArrayList<>(List.of(mainId, rowIdx));

            for (FormFieldMapping mapping : detailMappings) {
                Object val = row.get(mapping.getFieldId());
                if (val != null) {
                    columns.add(mapping.getColumnName());
                    values.add(convertValueForDb(val));
                }
            }

            String columnStr = columns.stream().map(c -> "`" + c + "`").collect(Collectors.joining(", "));
            String placeholders = columns.stream().map(c -> "?").collect(Collectors.joining(", "));
            String sql = "INSERT INTO `" + tableName + "` (" + columnStr + ") VALUES (" + placeholders + ")";

            try {
                jdbcTemplate.update(sql, values.toArray());
            } catch (Exception e) {
                log.error("写入明细表数据失败, table={}, row={}: {}", tableName, rowIdx, e.getMessage(), e);
                throw new RuntimeException("写入明细表数据失败: " + e.getMessage(), e);
            }
        }
    }

    // ==================== 物理表查询 ====================

    /**
     * 从主表加载原始行数据
     */
    private Map<String, Object> loadMainTableRow(String formKey, String processInstanceId) {
        String tableName = "form_biz_" + formKey;
        String sql = "SELECT * FROM `" + tableName + "` WHERE process_instance_id = ? LIMIT 1";

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, processInstanceId);
            if (rows.isEmpty()) {
                return null;
            }
            return rows.get(0);
        } catch (Exception e) {
            log.error("查询主表数据失败, table={}, processInstanceId={}: {}",
                    tableName, processInstanceId, e.getMessage(), e);
            return null;
        }
    }

    /**
     * 从明细表加载数据（带 mainId）
     */
    private Map<String, List<Map<String, Object>>> loadDetailTableData(String formKey, Long mainId) {
        if (mainId == null) {
            return null;
        }

        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formKey);

        Set<String> detailKeys = mappings.stream()
                .map(FormFieldMapping::getDetailKey)
                .filter(dk -> dk != null && !dk.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (detailKeys.isEmpty()) {
            return null;
        }

        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>();
        for (String detailKey : detailKeys) {
            String tableName = "form_biz_" + formKey + "_detail_" + detailKey;
            String sql = "SELECT * FROM `" + tableName + "` WHERE main_id = ? ORDER BY sort_order ASC";

            try {
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, mainId);
                List<Map<String, Object>> converted = rows.stream()
                        .map(row -> convertRowToFormData(row, formKey, detailKey))
                        .collect(Collectors.toList());
                result.put(detailKey, converted);
            } catch (Exception e) {
                log.error("查询明细表数据失败, table={}: {}", tableName, e.getMessage(), e);
            }
        }
        return result.isEmpty() ? null : result;
    }

    /**
     * 将数据库行转换为 formData 格式（snake_case → camelCase via fieldMapping）
     */
    private Map<String, Object> convertRowToFormData(Map<String, Object> row, String formKey, String detailKey) {
        List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formKey);
        Map<String, Object> result = new LinkedHashMap<>();

        for (FormFieldMapping mapping : mappings) {
            // 过滤：主表字段 detailKey 为空，明细表字段 detailKey 匹配
            boolean isMainField = (mapping.getDetailKey() == null || mapping.getDetailKey().isEmpty());
            if (detailKey == null && !isMainField) {
                continue;
            }
            if (detailKey != null && !detailKey.equals(mapping.getDetailKey())) {
                continue;
            }

            String columnName = mapping.getColumnName();
            // 数据库列名可能是大写或小写，做不区分大小写匹配
            Object value = getValueIgnoreCase(row, columnName);
            if (value != null) {
                result.put(mapping.getFieldId(), value);
            }
        }
        return result;
    }

    /**
     * 不区分大小写获取 Map 中的值
     */
    private Object getValueIgnoreCase(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val != null) {
            return val;
        }
        val = map.get(key.toUpperCase());
        if (val != null) {
            return val;
        }
        return map.get(key.toLowerCase());
    }

    // ==================== 物理表删除（补偿用） ====================

    private void deleteMainTableData(String formKey, String processInstanceId) {
        String tableName = "form_biz_" + formKey;
        String sql = "DELETE FROM `" + tableName + "` WHERE process_instance_id = ?";
        try {
            jdbcTemplate.update(sql, processInstanceId);
        } catch (Exception e) {
            log.error("删除主表数据失败, table={}: {}", tableName, e.getMessage(), e);
        }
    }

    private void deleteDetailTableData(String formKey, String processInstanceId) {
        // 先查主表获取 id，再删明细表
        String mainTable = "form_biz_" + formKey;
        String selectSql = "SELECT id FROM `" + mainTable + "` WHERE process_instance_id = ?";
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(selectSql, processInstanceId);
            if (rows.isEmpty()) {
                return;
            }

            List<FormFieldMapping> mappings = fieldMappingService.listByFormKey(formKey);
            Set<String> detailKeys = mappings.stream()
                    .map(FormFieldMapping::getDetailKey)
                    .filter(dk -> dk != null && !dk.isEmpty())
                    .collect(Collectors.toSet());

            for (Map<String, Object> row : rows) {
                Object mainId = row.get("id");
                if (mainId == null) {
                    mainId = row.get("ID");
                }
                if (mainId != null) {
                    for (String detailKey : detailKeys) {
                        String detailTable = "form_biz_" + formKey + "_detail_" + detailKey;
                        String deleteSql = "DELETE FROM `" + detailTable + "` WHERE main_id = ?";
                        try {
                            jdbcTemplate.update(deleteSql, mainId);
                        } catch (Exception e) {
                            log.error("删除明细表数据失败, table={}: {}", detailTable, e.getMessage(), e);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("查询主表 ID 失败, table={}: {}", mainTable, e.getMessage(), e);
        }
    }

    // ==================== 转换方法 ====================

    private FormDataVO convertToVO(FormData entity, String formJson,
                                   Map<String, Object> formDataMap,
                                   Map<String, List<Map<String, Object>>> detailDataMap) {
        FormDataVO vo = new FormDataVO();
        vo.setId(entity.getId());
        vo.setProcessInstanceId(entity.getProcessInstanceId());
        vo.setFormDefinitionId(entity.getFormDefinitionId());
        vo.setFormJson(formJson);
        vo.setSubmitUser(entity.getSubmitUser());
        if (entity.getSubmitTime() != null) {
            vo.setSubmitTime(entity.getSubmitTime().toInstant().atZone(java.time.ZoneId.systemDefault())
                    .toLocalDateTime().format(DATE_FORMAT));
        }
        vo.setFormData(formDataMap);
        vo.setDetailData(detailDataMap);
        vo.setComment(entity.getComment());
        return vo;
    }

    private ApprovalCommentVO convertToCommentVO(FormData record) {
        ApprovalCommentVO vo = new ApprovalCommentVO();
        vo.setUserId(record.getSubmitUser());
        vo.setUserName(record.getSubmitUser());
        if (record.getSubmitTime() != null) {
            vo.setTime(record.getSubmitTime().toInstant().atZone(java.time.ZoneId.systemDefault())
                    .toLocalDateTime().format(DATE_FORMAT));
        }
        vo.setAction(record.getAction());
        vo.setComment(record.getComment());
        return vo;
    }

    /**
     * 将值转换为数据库兼容格式
     */
    private Object convertValueForDb(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof List || value instanceof Map) {
            return JSON.toJSONString(value);
        }
        return value;
    }
}
