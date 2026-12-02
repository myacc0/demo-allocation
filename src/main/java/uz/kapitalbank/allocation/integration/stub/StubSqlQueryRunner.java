package uz.kapitalbank.allocation.integration.stub;

import io.jmix.core.Messages;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.JdbcSelect;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryTarget;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.regex.Pattern;

/**
 * Runs queries of the {@code dwh_stub} data source in the application database, inside a read-only transaction
 * that is rolled back.
 */
@Component
public class StubSqlQueryRunner implements SqlQueryTarget {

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
    public String dataSourceCode() {
        return DataSourceCatalog.DEFAULT_SOURCE;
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
                return JdbcSelect.query(new JdbcTemplate(new SingleConnectionDataSource(connection, true)), query);
            } finally {
                connection.rollback();
                connection.setReadOnly(readOnly);
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException | RuntimeException e) {
            throw new SqlQueryException(
                    messages.formatMessage(StubSqlQueryRunner.class, "executionFailed", JdbcSelect.rootMessage(e)), e);
        }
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
}
