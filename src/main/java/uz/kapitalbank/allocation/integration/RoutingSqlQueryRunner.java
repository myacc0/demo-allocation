package uz.kapitalbank.allocation.integration;

import io.jmix.core.Messages;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sends a query to the {@link SqlQueryTarget} with the query's data source code.
 */
@Component
public class RoutingSqlQueryRunner implements SqlQueryRunner {

    private final Map<String, SqlQueryTarget> targets;
    private final Messages messages;

    public RoutingSqlQueryRunner(List<SqlQueryTarget> targets, Messages messages) {
        this.targets = targets.stream().collect(Collectors.toMap(SqlQueryTarget::dataSourceCode, Function.identity()));
        this.messages = messages;
    }

    @Override
    public SqlQueryResult run(SqlQuery query) {
        SqlQueryTarget target = targets.get(query.dataSourceCode());
        if (target == null) {
            throw new SqlQueryException(
                    messages.formatMessage(RoutingSqlQueryRunner.class, "unknownDataSource", query.dataSourceCode()));
        }
        return target.run(query);
    }
}
