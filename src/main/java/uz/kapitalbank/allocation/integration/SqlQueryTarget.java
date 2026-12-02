package uz.kapitalbank.allocation.integration;

/**
 * One external data source that runs user-written read-only queries.
 * {@link RoutingSqlQueryRunner} sends every {@link SqlQuery} to the target with its data source code.
 */
public interface SqlQueryTarget {

    /**
     * @return code from {@link DataSourceCatalog}
     */
    String dataSourceCode();

    /**
     * @throws SqlQueryException when the query is not a single {@code SELECT}, fails or exceeds the timeout
     */
    SqlQueryResult run(SqlQuery query);
}
