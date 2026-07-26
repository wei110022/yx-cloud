package com.yx.form.service.impl;

import com.yx.form.domain.FormFieldMapping;
import com.yx.form.domain.vo.TablePreviewVO;
import com.yx.form.domain.vo.TablePreviewVO.ColumnPreview;
import com.yx.form.domain.vo.TablePreviewVO.DetailTablePreview;
import com.yx.form.domain.vo.TablePreviewVO.MainTablePreview;
import com.yx.form.domain.vo.TableSyncResultVO;
import com.yx.form.mapper.FormFieldMappingMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 动态业务表管理组件
 * <p>
 * 负责根据 FormFieldMapping 动态创建和同步物理业务表结构。
 * 使用 JdbcTemplate 执行 DDL 操作（CREATE TABLE / ALTER TABLE）。
 *
 * @author YX
 */
@Component
public class BizTableManager {

    private static final Logger log = LoggerFactory.getLogger(BizTableManager.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FormFieldMappingMapper formFieldMappingMapper;

    // ==================== 主表固定字段定义 ====================

    private static final List<String> MAIN_TABLE_FIXED_COLUMNS_DDL = List.of(
            "`id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键'",
            "`process_instance_id` VARCHAR(64) DEFAULT NULL COMMENT '流程实例 ID'",
            "`process_definition_key` VARCHAR(200) DEFAULT NULL COMMENT '流程定义标识'",
            "`form_definition_id` BIGINT DEFAULT NULL COMMENT '表单定义 ID'",
            "`submit_user` VARCHAR(64) DEFAULT NULL COMMENT '提交人'",
            "`submit_time` DATETIME DEFAULT NULL COMMENT '提交时间'",
            "`comment` VARCHAR(2000) DEFAULT NULL COMMENT '审批意见'",
            "`action` VARCHAR(20) DEFAULT NULL COMMENT '审批动作（approve/reject/submit）'",
            "`status` VARCHAR(20) DEFAULT 'draft' COMMENT '流程状态'",
            "`current_assignee` VARCHAR(64) DEFAULT NULL COMMENT '当前处理人'",
            "`current_task_id` VARCHAR(64) DEFAULT NULL COMMENT '当前处理任务 ID'",
            "`current_task_name` VARCHAR(200) DEFAULT NULL COMMENT '当前处理节点名称'",
            "`dept_id` VARCHAR(64) DEFAULT NULL COMMENT '部门 ID'",
            "`dept_name` VARCHAR(200) DEFAULT NULL COMMENT '部门名称'",
            "`create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人'",
            "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'",
            "`update_by` VARCHAR(64) DEFAULT NULL COMMENT '最后更新人'",
            "`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间'"
    );

    private static final Set<String> MAIN_TABLE_FIXED_COLUMN_NAMES = Set.of(
            "id", "process_instance_id", "process_definition_key",
            "form_definition_id",
            "submit_user", "submit_time", "comment", "action",
            "status", "current_assignee", "current_task_id", "current_task_name",
            "dept_id", "dept_name", "create_by", "create_time",
            "update_by", "update_time"
    );

    // ==================== 明细表固定字段定义 ====================

    private static final List<String> DETAIL_TABLE_FIXED_COLUMNS_DDL = List.of(
            "`id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键'",
            "`main_id` BIGINT NOT NULL COMMENT '主表 ID'",
            "`sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序号'",
            "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'"
    );

    private static final Set<String> DETAIL_TABLE_FIXED_COLUMN_NAMES = Set.of(
            "id", "main_id", "sort_order", "create_time"
    );

    // ==================== 主表固定字段预览 ====================

    private static final List<ColumnPreview> MAIN_FIXED_PREVIEWS = List.of(
            buildPreview("id", "BIGINT NOT NULL AUTO_INCREMENT", "主键"),
            buildPreview("process_instance_id", "VARCHAR(64)", "流程实例 ID"),
            buildPreview("process_definition_key", "VARCHAR(200)", "流程定义标识"),
            buildPreview("form_definition_id", "BIGINT", "表单定义 ID"),
            buildPreview("submit_user", "VARCHAR(64)", "提交人"),
            buildPreview("submit_time", "DATETIME", "提交时间"),
            buildPreview("comment", "VARCHAR(2000)", "审批意见"),
            buildPreview("action", "VARCHAR(20)", "审批动作"),
            buildPreview("status", "VARCHAR(20) DEFAULT 'draft'", "流程状态"),
            buildPreview("current_assignee", "VARCHAR(64)", "当前处理人"),
            buildPreview("current_task_id", "VARCHAR(64)", "当前处理任务 ID"),
            buildPreview("current_task_name", "VARCHAR(200)", "当前处理节点名称"),
            buildPreview("dept_id", "VARCHAR(64)", "部门 ID"),
            buildPreview("dept_name", "VARCHAR(200)", "部门名称"),
            buildPreview("create_by", "VARCHAR(64)", "创建人"),
            buildPreview("create_time", "DATETIME DEFAULT CURRENT_TIMESTAMP", "创建时间"),
            buildPreview("update_by", "VARCHAR(64)", "最后更新人"),
            buildPreview("update_time", "DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP", "最后更新时间")
    );

    private static final List<ColumnPreview> DETAIL_FIXED_PREVIEWS = List.of(
            buildPreview("id", "BIGINT NOT NULL AUTO_INCREMENT", "主键"),
            buildPreview("main_id", "BIGINT NOT NULL", "主表 ID"),
            buildPreview("sort_order", "INT NOT NULL DEFAULT 0", "排序号"),
            buildPreview("create_time", "DATETIME DEFAULT CURRENT_TIMESTAMP", "创建时间")
    );

    // ==================== 公开方法 ====================

    /**
     * 同步物理表结构
     *
     * @param formKey    表单标识
     * @param engineType 存储引擎类型（table / json）
     * @param mappings   字段映射列表（非删除的）
     * @return 同步结果
     */
    public TableSyncResultVO syncTable(String formKey, String engineType, List<FormFieldMapping> mappings) {
        TableSyncResultVO result = new TableSyncResultVO();

        // JSON 引擎跳过建表逻辑
        if ("json".equals(engineType)) {
            result.addOperation("JSON 引擎，跳过物理表创建");
            log.info("表单 [{}] 使用 JSON 引擎，跳过物理表同步", formKey);
            return result;
        }

        // 分离主表字段和明细表字段
        List<FormFieldMapping> mainFields = new ArrayList<>();
        Map<String, List<FormFieldMapping>> detailFieldsMap = new LinkedHashMap<>();

        for (FormFieldMapping m : mappings) {
            if (m.getDetailKey() == null || m.getDetailKey().isEmpty()) {
                mainFields.add(m);
            } else {
                detailFieldsMap.computeIfAbsent(m.getDetailKey(), k -> new ArrayList<>()).add(m);
            }
        }

        // 同步主表
        String mainTableName = "form_biz_" + formKey;
        syncSingleTable(mainTableName, mainFields, true, result);

        if (!result.isSuccess()) {
            return result;
        }

        // 同步每个明细表
        for (Map.Entry<String, List<FormFieldMapping>> entry : detailFieldsMap.entrySet()) {
            String detailKey = entry.getKey();
            String detailTableName = "form_biz_" + formKey + "_detail_" + detailKey;
            syncSingleTable(detailTableName, entry.getValue(), false, result);

            if (!result.isSuccess()) {
                return result;
            }
        }

        return result;
    }

    /**
     * 预览表结构（不执行 DDL）
     *
     * @param formKey    表单标识
     * @param engineType 存储引擎类型
     * @param mappings   字段映射列表（非删除的）
     * @return 表结构预览
     */
    public TablePreviewVO previewTable(String formKey, String engineType, List<FormFieldMapping> mappings) {
        TablePreviewVO preview = new TablePreviewVO();
        preview.setEngineType(engineType);

        // 分离主表字段和明细表字段
        List<FormFieldMapping> mainFields = new ArrayList<>();
        Map<String, List<FormFieldMapping>> detailFieldsMap = new LinkedHashMap<>();

        for (FormFieldMapping m : mappings) {
            if (m.getDetailKey() == null || m.getDetailKey().isEmpty()) {
                mainFields.add(m);
            } else {
                detailFieldsMap.computeIfAbsent(m.getDetailKey(), k -> new ArrayList<>()).add(m);
            }
        }

        // 主表预览
        MainTablePreview mainPreview = new MainTablePreview();
        mainPreview.setTableName("form_biz_" + formKey);
        mainPreview.setFixedColumns(new ArrayList<>(MAIN_FIXED_PREVIEWS));
        mainPreview.setBizColumns(mainFields.stream()
                .map(this::mappingToPreview)
                .collect(Collectors.toList()));
        preview.setMainTable(mainPreview);

        // 明细表预览
        List<DetailTablePreview> detailPreviews = new ArrayList<>();
        for (Map.Entry<String, List<FormFieldMapping>> entry : detailFieldsMap.entrySet()) {
            DetailTablePreview dp = new DetailTablePreview();
            dp.setDetailKey(entry.getKey());
            dp.setTableName("form_biz_" + formKey + "_detail_" + entry.getKey());
            dp.setFixedColumns(new ArrayList<>(DETAIL_FIXED_PREVIEWS));
            dp.setBizColumns(entry.getValue().stream()
                    .map(this::mappingToPreview)
                    .collect(Collectors.toList()));
            detailPreviews.add(dp);
        }
        preview.setDetailTables(detailPreviews);

        return preview;
    }

    // ==================== 内部方法 ====================

    /**
     * 同步单张表（主表或明细表）
     */
    private void syncSingleTable(String tableName, List<FormFieldMapping> bizFields,
                                 boolean isMainTable, TableSyncResultVO result) {
        boolean exists = tableExists(tableName);

        if (!exists) {
            // 创建新表
            createTable(tableName, bizFields, isMainTable, result);
        } else {
            // 表已存在，对比字段差异
            alterTable(tableName, bizFields, isMainTable, result);
        }
    }

    /**
     * 检查表是否存在
     */
    private boolean tableExists(String tableName) {
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, tableName);
        return count != null && count > 0;
    }

    /**
     * 获取表的现有列信息（列名 → 列类型）
     */
    private Map<String, String> getExistingColumns(String tableName) {
        String sql = "SELECT COLUMN_NAME, COLUMN_TYPE FROM INFORMATION_SCHEMA.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, tableName);
        Map<String, String> columns = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String colName = ((String) row.get("COLUMN_NAME")).toLowerCase();
            String colType = ((String) row.get("COLUMN_TYPE")).toUpperCase();
            columns.put(colName, colType);
        }
        return columns;
    }

    /**
     * 创建新表
     */
    private void createTable(String tableName, List<FormFieldMapping> bizFields,
                             boolean isMainTable, TableSyncResultVO result) {
        StringBuilder ddl = new StringBuilder();
        ddl.append("CREATE TABLE `").append(tableName).append("` (\n");

        // 固定字段
        List<String> fixedDdl = isMainTable ? MAIN_TABLE_FIXED_COLUMNS_DDL : DETAIL_TABLE_FIXED_COLUMNS_DDL;
        for (String col : fixedDdl) {
            ddl.append("  ").append(col).append(",\n");
        }

        // 业务字段
        for (FormFieldMapping field : bizFields) {
            ddl.append("  `").append(field.getColumnName()).append("` ")
                    .append(field.getColumnType())
                    .append(" DEFAULT NULL COMMENT '").append(escapeSql(field.getFieldName())).append("',\n");
        }

        // 主键
        ddl.append("  PRIMARY KEY (`id`)");

        // 索引
        if (isMainTable) {
            ddl.append(",\n  KEY `idx_process_instance_id` (`process_instance_id`)");
            ddl.append(",\n  KEY `idx_status` (`status`)");
        } else {
            ddl.append(",\n  KEY `idx_main_id` (`main_id`)");
        }

        ddl.append("\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态业务表'");

        String sql = ddl.toString();
        log.info("创建表 [{}]:\n{}", tableName, sql);

        try {
            jdbcTemplate.execute(sql);
            result.addOperation("CREATE TABLE " + tableName);
        } catch (Exception e) {
            log.error("创建表 [{}] 失败: {}", tableName, e.getMessage(), e);
            result.addError("创建表 " + tableName + " 失败: " + e.getMessage());
        }
    }

    /**
     * 对比并修改已有表结构
     */
    private void alterTable(String tableName, List<FormFieldMapping> bizFields,
                            boolean isMainTable, TableSyncResultVO result) {
        Map<String, String> existingColumns = getExistingColumns(tableName);
        Set<String> fixedNames = isMainTable ? MAIN_TABLE_FIXED_COLUMN_NAMES : DETAIL_TABLE_FIXED_COLUMN_NAMES;

        for (FormFieldMapping field : bizFields) {
            String colName = field.getColumnName().toLowerCase();

            // 跳过固定字段
            if (fixedNames.contains(colName)) {
                continue;
            }

            if (!existingColumns.containsKey(colName)) {
                // 新增字段
                addColumn(tableName, field, result);
            } else {
                // 字段已存在，检查类型是否需要修改
                String existingType = existingColumns.get(colName);
                String targetType = field.getColumnType().toUpperCase();

                if (!isTypeEqual(existingType, targetType)) {
                    // 类型不同，检查兼容性
                    if (isTypeCompatible(existingType, targetType)) {
                        modifyColumn(tableName, field, result);
                    } else {
                        result.addError("字段 " + field.getFieldName() + "（" + colName + "）类型不兼容: "
                                + existingType + " → " + targetType + "，无法自动修改");
                    }
                }
            }
        }
    }

    /**
     * ALTER TABLE ADD COLUMN
     */
    private void addColumn(String tableName, FormFieldMapping field, TableSyncResultVO result) {
        String sql = "ALTER TABLE `" + tableName + "` ADD COLUMN `" + field.getColumnName() + "` "
                + field.getColumnType() + " DEFAULT NULL COMMENT '" + escapeSql(field.getFieldName()) + "'";
        log.info("新增列 [{}.{}]: {}", tableName, field.getColumnName(), sql);

        try {
            jdbcTemplate.execute(sql);
            result.addOperation("ADD COLUMN " + tableName + "." + field.getColumnName());
        } catch (Exception e) {
            log.error("新增列 [{}.{}] 失败: {}", tableName, field.getColumnName(), e.getMessage(), e);
            result.addError("新增列 " + tableName + "." + field.getColumnName() + " 失败: " + e.getMessage());
        }
    }

    /**
     * ALTER TABLE MODIFY COLUMN
     */
    private void modifyColumn(String tableName, FormFieldMapping field, TableSyncResultVO result) {
        String sql = "ALTER TABLE `" + tableName + "` MODIFY COLUMN `" + field.getColumnName() + "` "
                + field.getColumnType() + " DEFAULT NULL COMMENT '" + escapeSql(field.getFieldName()) + "'";
        log.info("修改列 [{}.{}]: {}", tableName, field.getColumnName(), sql);

        try {
            jdbcTemplate.execute(sql);
            result.addOperation("MODIFY COLUMN " + tableName + "." + field.getColumnName());
        } catch (Exception e) {
            log.error("修改列 [{}.{}] 失败: {}", tableName, field.getColumnName(), e.getMessage(), e);
            result.addError("修改列 " + tableName + "." + field.getColumnName() + " 失败: " + e.getMessage());
        }
    }

    // ==================== 类型兼容性检查 ====================

    /**
     * 判断两个列类型是否等价（忽略大小写和空格差异）
     */
    private boolean isTypeEqual(String existingType, String targetType) {
        return normalizeType(existingType).equals(normalizeType(targetType));
    }

    /**
     * 判断类型修改是否兼容
     * <p>
     * 兼容规则：
     * - VARCHAR(N) → VARCHAR(M) where M >= N：兼容（扩大长度）
     * - TEXT → TEXT：兼容（无变化）
     * - INT → BIGINT：兼容（数值扩大）
     * - 其他类型变更：不兼容
     */
    private boolean isTypeCompatible(String existingType, String targetType) {
        String normExisting = normalizeType(existingType);
        String normTarget = normalizeType(targetType);

        // 完全相同
        if (normExisting.equals(normTarget)) {
            return true;
        }

        // VARCHAR(N) → VARCHAR(M) where M >= N
        if (normExisting.startsWith("VARCHAR(") && normTarget.startsWith("VARCHAR(")) {
            int existingLen = extractVarcharLength(normExisting);
            int targetLen = extractVarcharLength(normTarget);
            return targetLen >= existingLen;
        }

        // INT → BIGINT
        if (normExisting.equals("INT") && normTarget.equals("BIGINT")) {
            return true;
        }

        // INT(N) → BIGINT
        if (normExisting.startsWith("INT(") && normTarget.equals("BIGINT")) {
            return true;
        }

        // INT → BIGINT(N)
        if (normExisting.equals("INT") && normTarget.startsWith("BIGINT(")) {
            return true;
        }

        // INT(N) → BIGINT(M)
        if (normExisting.startsWith("INT(") && normTarget.startsWith("BIGINT(")) {
            return true;
        }

        // DECIMAL(A,B) → DECIMAL(C,D) where C >= A and D >= B
        if (normExisting.startsWith("DECIMAL(") && normTarget.startsWith("DECIMAL(")) {
            int[] existingParts = extractDecimalParts(normExisting);
            int[] targetParts = extractDecimalParts(normTarget);
            if (existingParts != null && targetParts != null) {
                return targetParts[0] >= existingParts[0] && targetParts[1] >= existingParts[1];
            }
        }

        // 其他类型变更不兼容
        return false;
    }

    /**
     * 标准化类型字符串（去除空格，转大写）
     */
    private String normalizeType(String type) {
        if (type == null) {
            return "";
        }
        return type.replaceAll("\\s+", "").toUpperCase();
    }

    /**
     * 从 VARCHAR(N) 中提取长度 N
     */
    private int extractVarcharLength(String type) {
        try {
            int start = type.indexOf('(');
            int end = type.indexOf(')');
            if (start >= 0 && end > start) {
                return Integer.parseInt(type.substring(start + 1, end));
            }
        } catch (NumberFormatException e) {
            // ignore
        }
        return 0;
    }

    /**
     * 从 DECIMAL(A,B) 中提取精度和小数位
     */
    private int[] extractDecimalParts(String type) {
        try {
            int start = type.indexOf('(');
            int end = type.indexOf(')');
            if (start >= 0 && end > start) {
                String inner = type.substring(start + 1, end);
                String[] parts = inner.split(",");
                if (parts.length == 2) {
                    return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
                }
            }
        } catch (NumberFormatException e) {
            // ignore
        }
        return null;
    }

    // ==================== 工具方法 ====================

    /**
     * 转义 SQL 字符串中的单引号
     */
    private String escapeSql(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("'", "''");
    }

    /**
     * 将 FormFieldMapping 转为 ColumnPreview
     */
    private ColumnPreview mappingToPreview(FormFieldMapping mapping) {
        ColumnPreview cp = new ColumnPreview();
        cp.setColumnName(mapping.getColumnName());
        cp.setColumnType(mapping.getColumnType());
        cp.setComment(mapping.getFieldName());
        return cp;
    }

    private static ColumnPreview buildPreview(String columnName, String columnType, String comment) {
        ColumnPreview cp = new ColumnPreview();
        cp.setColumnName(columnName);
        cp.setColumnType(columnType);
        cp.setComment(comment);
        return cp;
    }
}
