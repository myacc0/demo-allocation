package uz.kapitalbank.allocation.integration.stub;

import io.jmix.core.Messages;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;

import java.util.List;

@Component
public class StubDataSourceCatalog implements DataSourceCatalog {

    private final Messages messages;

    public StubDataSourceCatalog(Messages messages) {
        this.messages = messages;
    }

    @Override
    public List<CodeName> dataSources() {
        return List.of(
                new CodeName(DEFAULT_SOURCE, messages.getMessage(StubDataSourceCatalog.class, "dataSourceName")),
                new CodeName(STARROCKS_SOURCE, messages.getMessage(StubDataSourceCatalog.class, "starrocksSourceName")));
    }
}
