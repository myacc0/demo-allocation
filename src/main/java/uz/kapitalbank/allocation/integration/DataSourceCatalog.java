package uz.kapitalbank.allocation.integration;

import java.util.List;

/**
 * External data sources available to user queries.
 */
public interface DataSourceCatalog {

    /**
     * Stub DWH in the application database, used by metric queries.
     */
    String DEFAULT_SOURCE = "dwh_stub";

    /**
     * StarRocks DWH, used by the load queries of automatic object groups.
     */
    String STARROCKS_SOURCE = "starrocks";

    List<CodeName> dataSources();
}
