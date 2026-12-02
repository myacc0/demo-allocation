package uz.kapitalbank.allocation.integration;

import java.util.List;

/**
 * External data sources available to user queries.
 */
public interface DataSourceCatalog {

    String DEFAULT_SOURCE = "dwh_stub";

    List<CodeName> dataSources();
}
