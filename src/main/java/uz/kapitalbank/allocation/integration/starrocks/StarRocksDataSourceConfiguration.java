package uz.kapitalbank.allocation.integration.starrocks;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Connection pool of the StarRocks DWH, set by the {@code starrocks.datasource.*} properties.
 * <p>
 * The beans are not default candidates: injecting a {@code DataSource} by type still gives the application
 * database, StarRocks is injected only by the {@link #DATA_SOURCE} qualifier. The pool connects on first use,
 * so the application starts when StarRocks is down.
 */
@Configuration(proxyBeanMethods = false)
public class StarRocksDataSourceConfiguration {

    public static final String DATA_SOURCE = "starrocksDataSource";
    private static final String PROPERTIES = "starrocksDataSourceProperties";

    @Bean(name = PROPERTIES, defaultCandidate = false)
    @ConfigurationProperties("starrocks.datasource")
    DataSourceProperties starrocksDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = DATA_SOURCE, defaultCandidate = false)
    @ConfigurationProperties("starrocks.datasource.hikari")
    HikariDataSource starrocksDataSource(@Qualifier(PROPERTIES) DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }
}
