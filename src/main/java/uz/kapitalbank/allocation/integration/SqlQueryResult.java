package uz.kapitalbank.allocation.integration;

import java.util.List;
import java.util.Map;

/**
 * Rows returned by {@link SqlQueryRunner}. Column names are lower-case.
 *
 * @param executedSql query text with parameter values, kept for the run journal
 */
public record SqlQueryResult(List<String> columns, List<Map<String, Object>> rows, String executedSql) {
}
