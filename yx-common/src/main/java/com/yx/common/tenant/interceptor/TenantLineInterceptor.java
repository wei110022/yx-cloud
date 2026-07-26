package com.yx.common.tenant.interceptor;

import java.sql.Connection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.yx.common.core.constant.TenantConstants;
import com.yx.common.tenant.config.TenantProperties;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.Values;
import net.sf.jsqlparser.statement.update.Update;

/**
 * 多租户数据隔离拦截器。
 * 在 StatementHandler.prepare 阶段用 JSqlParser 改写 SQL，
 * 对白名单业务表自动注入 tenant_id 条件/字段。
 * 超级管理员（tenant_id=0）、白名单外的表一律放行。
 *
 * @author YX
 */
@Intercepts({
        @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class})
})
public class TenantLineInterceptor implements Interceptor
{
    private static final Logger log = LoggerFactory.getLogger(TenantLineInterceptor.class);

    private final TenantProperties tenantProperties;

    /** 需隔离的表（小写） */
    private final Set<String> tenantTables;

    /** 忽略的表（小写） */
    private final Set<String> ignoreTables;

    public TenantLineInterceptor(TenantProperties tenantProperties)
    {
        this.tenantProperties = tenantProperties;
        this.tenantTables = toLowerSet(tenantProperties.getTenantTables());
        this.ignoreTables = toLowerSet(tenantProperties.getIgnoreTables());
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable
    {
        if (!Boolean.TRUE.equals(tenantProperties.getEnable()))
        {
            return invocation.proceed();
        }

        Long tenantId = resolveTenantId();
        if (tenantId == null)
        {
            // 无租户上下文时不改写，交由业务层/白名单表自行处理
            return invocation.proceed();
        }
        // 超管跳过隔离
        if (com.yx.common.core.constant.TenantConstants.SUPER_TENANT_ID.equals(tenantId))
        {
            return invocation.proceed();
        }

        StatementHandler statementHandler = (StatementHandler) invocation.getTarget();
        BoundSql boundSql = statementHandler.getBoundSql();
        String originalSql = boundSql.getSql();
        String newSql = rewrite(originalSql, tenantId);
        if (newSql != null && !newSql.equals(originalSql))
        {
            SystemMetaObject.forObject(boundSql).setValue("sql", newSql);
        }
        return invocation.proceed();
    }

    /**
     * 解析当前租户ID。优先级：
     * 1. ThreadLocal 覆盖值（仅 initTenant 等临时切换场景使用）
     * 2. 请求头 X-Tenant-Id（主通道，网关注入）
     */
    private Long resolveTenantId()
    {
        // 优先：ThreadLocal 覆盖值（临时切换场景）
        Long override = TENANT_OVERRIDE.get();
        if (override != null)
        {
            return override;
        }
        // 主通道：从请求头读取
        try
        {
            jakarta.servlet.http.HttpServletRequest request =
                    com.yx.common.core.utils.ServletUtils.getRequest();
            if (request != null)
            {
                String header = request.getHeader("X-Tenant-Id");
                if (header != null && !header.isEmpty())
                {
                    return Long.valueOf(header);
                }
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    /** ThreadLocal 覆盖，仅供 initTenant 等临时切换租户场景使用 */
    private static final ThreadLocal<Long> TENANT_OVERRIDE = new ThreadLocal<>();

    /**
     * 临时设置租户覆盖值（供 initTenant 等场景使用）。使用后必须调用 clearTenantOverride。
     */
    public static void setTenantOverride(Long tenantId)
    {
        TENANT_OVERRIDE.set(tenantId);
    }

    /**
     * 清除租户覆盖值。
     */
    public static void clearTenantOverride()
    {
        TENANT_OVERRIDE.remove();
    }

    /**
     * 改写 SQL，注入租户条件。失败时返回原 SQL（记录告警）。
     */
    private String rewrite(String sql, Long tenantId)
    {
        try
        {
            Statement statement = CCJSqlParserUtil.parse(sql);
            if (statement instanceof Select)
            {
                processSelect((Select) statement, tenantId);
            }
            else if (statement instanceof Update)
            {
                processUpdate((Update) statement, tenantId);
            }
            else if (statement instanceof Delete)
            {
                processDelete((Delete) statement, tenantId);
            }
            else if (statement instanceof Insert)
            {
                processInsert((Insert) statement, tenantId);
            }
            else
            {
                return sql;
            }
            return statement.toString();
        }
        catch (Exception e)
        {
            log.warn("多租户SQL改写失败，使用原SQL执行, sql={}", sql, e);
            return sql;
        }
    }

    private void processSelect(Select selectBody, Long tenantId)
    {
        if (selectBody instanceof PlainSelect)
        {
            PlainSelect plainSelect = (PlainSelect) selectBody;
            FromItem fromItem = plainSelect.getFromItem();
            // 仅对主表(FROM)注入租户条件。
            // 不处理 JOIN 表：将条件放入 WHERE 会破坏 LEFT JOIN 语义
            // （如登录查询 sys_user LEFT JOIN sys_dept，dept 为空的用户会被过滤，导致无法登录）。
            // 主表过滤已足以保证结果按租户隔离。
            if (fromItem instanceof Table)
            {
                Table table = (Table) fromItem;
                if (needTenant(table.getName()))
                {
                    plainSelect.setWhere(appendTenant(plainSelect.getWhere(), table, tenantId));
                }
            }
        }
        else if (selectBody instanceof SetOperationList)
        {
            SetOperationList operationList = (SetOperationList) selectBody;
            List<Select> selects = operationList.getSelects();
            if (selects != null)
            {
                for (Select sb : selects)
                {
                    processSelect(sb, tenantId);
                }
            }
        }
    }

    private void processUpdate(Update update, Long tenantId)
    {
        Table table = update.getTable();
        if (needTenant(table.getName()))
        {
            update.setWhere(appendTenant(update.getWhere(), table, tenantId));
        }
    }

    private void processDelete(Delete delete, Long tenantId)
    {
        Table table = delete.getTable();
        if (needTenant(table.getName()))
        {
            delete.setWhere(appendTenant(delete.getWhere(), table, tenantId));
        }
    }

    private void processInsert(Insert insert, Long tenantId)
    {
        Table table = insert.getTable();
        if (!needTenant(table.getName()))
        {
            return;
        }
        ExpressionList<Column> columns = insert.getColumns();
        if (columns == null || columns.getExpressions() == null)
        {
            return;
        }
        List<Column> columnList = columns.getExpressions();
        // 已包含 tenant_id 列则不重复注入
        for (Column column : columnList)
        {
            if (TenantConstants.TENANT_COLUMN.equalsIgnoreCase(column.getColumnName()))
            {
                return;
            }
        }
        // 仅处理简单单行 VALUES 插入；INSERT...SELECT 或批量多行插入跳过
        Values values = insert.getValues();
        if (values == null || values.getExpressions() == null)
        {
            return;
        }
        List<?> valueList = values.getExpressions().getExpressions();
        if (valueList == null || valueList.size() != columnList.size())
        {
            return;
        }
        for (Object value : valueList)
        {
            if (value instanceof ExpressionList)
            {
                // 多行 VALUES，列数与值数无法一一对应，跳过
                return;
            }
        }
        columns.addExpression(new Column(TenantConstants.TENANT_COLUMN));
        values.addExpressions(new LongValue(tenantId));
    }

    /**
     * 在 where 上追加 tenant_id 条件。
     */
    private Expression appendTenant(Expression where, Table table, Long tenantId)
    {
        EqualsTo equalsTo = new EqualsTo();
        equalsTo.setLeftExpression(buildTenantColumn(table));
        equalsTo.setRightExpression(new LongValue(tenantId));
        if (where == null)
        {
            return equalsTo;
        }
        if (where instanceof net.sf.jsqlparser.expression.operators.conditional.OrExpression)
        {
            return new AndExpression(new Parenthesis(where), equalsTo);
        }
        return new AndExpression(where, equalsTo);
    }

    /**
     * 构造带表别名的 tenant_id 列，避免多表歧义。
     */
    private Column buildTenantColumn(Table table)
    {
        String prefix = table.getAlias() != null ? table.getAlias().getName() : table.getName();
        return new Column(new Table(prefix), TenantConstants.TENANT_COLUMN);
    }

    /**
     * 是否需要对该表做租户隔离。
     */
    private boolean needTenant(String tableName)
    {
        if (tableName == null)
        {
            return false;
        }
        String name = tableName.replace("`", "").toLowerCase(Locale.ROOT);
        if (ignoreTables.contains(name))
        {
            return false;
        }
        return tenantTables.contains(name);
    }

    private Set<String> toLowerSet(List<String> list)
    {
        Set<String> set = new HashSet<>();
        if (list != null)
        {
            for (String s : list)
            {
                if (s != null)
                {
                    set.add(s.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return set;
    }

    @Override
    public Object plugin(Object target)
    {
        if (target instanceof StatementHandler)
        {
            return Plugin.wrap(target, this);
        }
        return target;
    }
}
