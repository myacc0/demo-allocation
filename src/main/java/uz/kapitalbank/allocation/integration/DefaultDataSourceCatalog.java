package uz.kapitalbank.allocation.integration;

import io.jmix.core.Messages;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The data sources user queries run in: the StarRocks DWH only.
 */
@Component
public class DefaultDataSourceCatalog implements DataSourceCatalog {

    private final Messages messages;

    public DefaultDataSourceCatalog(Messages messages) {
        this.messages = messages;
    }

    @Override
    public List<CodeName> dataSources() {
        return List.of(new CodeName(STARROCKS_SOURCE,
                messages.getMessage(DefaultDataSourceCatalog.class, "starrocksSourceName")));
    }
}
