package com.yx.form.domain.vo;

import java.util.List;

/**
 * 表结构预览响应对象
 *
 * @author YX
 */
public class TablePreviewVO {

    /** 存储引擎类型 */
    private String engineType;

    /** 主表预览 */
    private MainTablePreview mainTable;

    /** 明细表预览列表 */
    private List<DetailTablePreview> detailTables;

    public String getEngineType() {
        return engineType;
    }

    public void setEngineType(String engineType) {
        this.engineType = engineType;
    }

    public MainTablePreview getMainTable() {
        return mainTable;
    }

    public void setMainTable(MainTablePreview mainTable) {
        this.mainTable = mainTable;
    }

    public List<DetailTablePreview> getDetailTables() {
        return detailTables;
    }

    public void setDetailTables(List<DetailTablePreview> detailTables) {
        this.detailTables = detailTables;
    }

    /**
     * 主表预览
     */
    public static class MainTablePreview {

        /** 表名：form_biz_{formKey} */
        private String tableName;

        /** 固定字段列表 */
        private List<ColumnPreview> fixedColumns;

        /** 业务字段列表 */
        private List<ColumnPreview> bizColumns;

        public String getTableName() {
            return tableName;
        }

        public void setTableName(String tableName) {
            this.tableName = tableName;
        }

        public List<ColumnPreview> getFixedColumns() {
            return fixedColumns;
        }

        public void setFixedColumns(List<ColumnPreview> fixedColumns) {
            this.fixedColumns = fixedColumns;
        }

        public List<ColumnPreview> getBizColumns() {
            return bizColumns;
        }

        public void setBizColumns(List<ColumnPreview> bizColumns) {
            this.bizColumns = bizColumns;
        }
    }

    /**
     * 明细表预览
     */
    public static class DetailTablePreview {

        /** 明细标识 */
        private String detailKey;

        /** 表名：form_biz_{formKey}_detail_{detailKey} */
        private String tableName;

        /** 固定字段列表 */
        private List<ColumnPreview> fixedColumns;

        /** 业务字段列表 */
        private List<ColumnPreview> bizColumns;

        public String getDetailKey() {
            return detailKey;
        }

        public void setDetailKey(String detailKey) {
            this.detailKey = detailKey;
        }

        public String getTableName() {
            return tableName;
        }

        public void setTableName(String tableName) {
            this.tableName = tableName;
        }

        public List<ColumnPreview> getFixedColumns() {
            return fixedColumns;
        }

        public void setFixedColumns(List<ColumnPreview> fixedColumns) {
            this.fixedColumns = fixedColumns;
        }

        public List<ColumnPreview> getBizColumns() {
            return bizColumns;
        }

        public void setBizColumns(List<ColumnPreview> bizColumns) {
            this.bizColumns = bizColumns;
        }
    }

    /**
     * 列预览
     */
    public static class ColumnPreview {

        /** 列名 */
        private String columnName;

        /** 列类型 */
        private String columnType;

        /** 注释 */
        private String comment;

        public String getColumnName() {
            return columnName;
        }

        public void setColumnName(String columnName) {
            this.columnName = columnName;
        }

        public String getColumnType() {
            return columnType;
        }

        public void setColumnType(String columnType) {
            this.columnType = columnType;
        }

        public String getComment() {
            return comment;
        }

        public void setComment(String comment) {
            this.comment = comment;
        }
    }
}
