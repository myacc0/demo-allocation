package uz.kapitalbank.allocation.integration;

import java.util.List;

/**
 * External data sources available to user queries.
 */
public interface DataSourceCatalog {

    /**
     * Stub DWH in the application database: the {@code dwh_stub} schema with the demo tables.
     * No query of the application uses it.
     */
    String DEFAULT_SOURCE = "dwh_stub";

    /**
     * StarRocks DWH, used by the load queries of automatic object groups and by metric queries.
     */
    String STARROCKS_SOURCE = "starrocks";

    List<CodeName> dataSources();
}
