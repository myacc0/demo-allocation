package uz.kapitalbank.allocation.integration;

/**
 * Runs user-written read-only SQL in an external data source.
 * <p>
 * {@link RoutingSqlQueryRunner} sends each query to the {@link SqlQueryTarget} of its data source.
 *
 * @throws SqlQueryException when the query is not a {@code SELECT}, fails or exceeds the timeout
 */
public interface SqlQueryRunner {

    SqlQueryResult run(SqlQuery query);
}
