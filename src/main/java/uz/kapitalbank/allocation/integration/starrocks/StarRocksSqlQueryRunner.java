package uz.kapitalbank.allocation.integration.starrocks;

import io.jmix.core.Messages;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.JdbcSelect;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryTarget;

import javax.sql.DataSource;

/**
 * Runs queries of the {@code starrocks} data source in the StarRocks DWH.
 * <p>
 * StarRocks has no read-only transactions, and the DWH account may be allowed to change data,
 * so {@link StarRocksSqlGuard} is what keeps the query read-only.
 */
@Component
public class StarRocksSqlQueryRunner implements SqlQueryTarget {

    private final DataSource dataSource;
    private final Messages messages;

    public StarRocksSqlQueryRunner(@Qualifier(StarRocksDataSourceConfiguration.DATA_SOURCE) DataSource dataSource,
                                   Messages messages) {
        this.dataSource = dataSource;
        this.messages = messages;
    }

    @Override
    public String dataSourceCode() {
        return DataSourceCatalog.STARROCKS_SOURCE;
    }

    @Override
    public SqlQueryResult run(SqlQuery query) {
        String violation = StarRocksSqlGuard.violation(query.sql());
        if (violation != null) {
            throw new SqlQueryException(messages.getMessage(StarRocksSqlQueryRunner.class, violation));
        }
        try {
            return JdbcSelect.query(new JdbcTemplate(dataSource), query);
        } catch (RuntimeException e) {
            throw new SqlQueryException(messages.formatMessage(
                    StarRocksSqlQueryRunner.class, "executionFailed", JdbcSelect.rootMessage(e)), e);
        }
    }
}
