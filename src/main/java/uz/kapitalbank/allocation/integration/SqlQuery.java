package uz.kapitalbank.allocation.integration;

import java.time.Duration;
import java.util.Map;

/**
 * User-written read-only query to run in an external data source.
 *
 * @param dataSourceCode code from {@link DataSourceCatalog}
 * @param sql            {@code SELECT} or {@code WITH ... SELECT} text with named parameters like {@code :period_start}
 * @param parameters     values of named parameters
 * @param timeout        statement timeout
 * @param maxRows        row limit, {@code 0} means no limit
 */
public record SqlQuery(String dataSourceCode, String sql, Map<String, Object> parameters, Duration timeout, int maxRows) {

    public static final Duration CHECK_TIMEOUT = Duration.ofSeconds(60);
    public static final Duration RUN_TIMEOUT = Duration.ofMinutes(30);
}
