package uz.kapitalbank.allocation.integration;

/**
 * Runs user-written read-only SQL in an external data source.
 * <p>
 * The prototype implementation is a stub; the target implementation comes from the UMIDA data quality module.
 *
 * @throws SqlQueryException when the query is not a {@code SELECT}, fails or exceeds the timeout
 */
public interface SqlQueryRunner {

    SqlQueryResult run(SqlQuery query);
}
