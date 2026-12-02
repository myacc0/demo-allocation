package uz.kapitalbank.allocation.integration;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Runs an already checked {@link SqlQuery} through JDBC and collects its rows, shared by the {@link SqlQueryTarget}s.
 */
public final class JdbcSelect {

    private JdbcSelect() {
    }

    /**
     * Applies the query's timeout and row limit to {@code jdbc} and returns the rows with lower-case column names.
     */
    public static SqlQueryResult query(JdbcTemplate jdbc, SqlQuery query) {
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

    /**
     * Message of the innermost cause, which is what the data source said.
     */
    public static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage();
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
}
