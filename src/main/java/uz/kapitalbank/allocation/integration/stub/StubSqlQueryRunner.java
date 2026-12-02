package uz.kapitalbank.allocation.integration.stub;

import io.jmix.core.Messages;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryRunner;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class StubSqlQueryRunner implements SqlQueryRunner {

    private static final Pattern COMMENTS_AND_LITERALS = Pattern.compile(
            "--[^\\n]*|/\\*.*?\\*/|'(?:[^']|'')*'|\"(?:[^\"]|\"\")*\"", Pattern.DOTALL);
    private static final Pattern READ_ONLY_START = Pattern.compile("^\\s*(select|with)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(insert|update|delete|merge|drop|alter|create|truncate|grant|revoke|call|into|copy|lock|set|do)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STATEMENT_SEPARATOR = Pattern.compile(";\\s*\\S");

    private final DataSource dataSource;
    private final Messages messages;

    public StubSqlQueryRunner(DataSource dataSource, Messages messages) {
        this.dataSource = dataSource;
        this.messages = messages;
    }

    @Override
    public SqlQueryResult run(SqlQuery query) {
        if (!DataSourceCatalog.DEFAULT_SOURCE.equals(query.dataSourceCode())) {
            throw new SqlQueryException(
                    messages.formatMessage(StubSqlQueryRunner.class, "unknownDataSource", query.dataSourceCode()));
        }
        checkReadOnly(query.sql());
        try (Connection connection = dataSource.getConnection()) {
            boolean autoCommit = connection.getAutoCommit();
            boolean readOnly = connection.isReadOnly();
            connection.setAutoCommit(false);
            connection.setReadOnly(true);
            try {
                return execute(connection, query);
            } finally {
                connection.rollback();
                connection.setReadOnly(readOnly);
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException | RuntimeException e) {
            throw new SqlQueryException(
                    messages.formatMessage(StubSqlQueryRunner.class, "executionFailed", rootMessage(e)), e);
        }
    }

    private static SqlQueryResult execute(Connection connection, SqlQuery query) {
        JdbcTemplate jdbc = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
        jdbc.setQueryTimeout((int) query.timeout().toSeconds());
        jdbc.setMaxRows(query.maxRows());
        List<String> columns = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        new NamedParameterJdbcTemplate(jdbc).query(query.sql(), new MapSqlParameterSource(query.parameters()),
                (ResultSet rs) -> {
                    ResultSetMetaData meta = rs.getMetaData();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        columns.add(meta.getColumnLabel(i).toLowerCase(Locale.ROOT));
                    }
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        for (int i = 1; i <= columns.size(); i++) {
                            row.put(columns.get(i - 1), rs.getObject(i));
                        }
                        rows.add(row);
                    }
                    return null;
                });
        return new SqlQueryResult(columns, rows, executedSql(query));
    }

    private void checkReadOnly(String sql) {
        String code = sql == null ? "" : COMMENTS_AND_LITERALS.matcher(sql).replaceAll(" ");
        if (!READ_ONLY_START.matcher(code).find() || FORBIDDEN.matcher(code).find()) {
            throw new SqlQueryException(messages.getMessage(StubSqlQueryRunner.class, "selectOnly"));
        }
        if (STATEMENT_SEPARATOR.matcher(code).find()) {
            throw new SqlQueryException(messages.getMessage(StubSqlQueryRunner.class, "singleStatement"));
        }
    }

    private static String executedSql(SqlQuery query) {
        if (query.parameters().isEmpty()) {
            return query.sql();
        }
        String params = query.parameters().entrySet().stream()
                .map(e -> "-- :" + e.getKey() + " = " + e.getValue())
                .collect(Collectors.joining("\n"));
        return params + "\n" + query.sql();
    }

    private static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage();
    }
}
