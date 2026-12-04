package uz.kapitalbank.allocation.integration;

import java.util.List;

/**
 * External data sources available to user queries.
 */
public interface DataSourceCatalog {

    /**
     * StarRocks DWH, used by the load queries of automatic object groups and by metric queries.
     */
    String STARROCKS_SOURCE = "starrocks";

    List<CodeName> dataSources();
}
