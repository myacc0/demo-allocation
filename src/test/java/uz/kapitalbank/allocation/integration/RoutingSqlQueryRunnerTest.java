package uz.kapitalbank.allocation.integration;

import io.jmix.core.Messages;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class RoutingSqlQueryRunnerTest {

    private static final String OTHER_SOURCE = "other_dwh";

    RoutingSqlQueryRunner runner = new RoutingSqlQueryRunner(
            List.of(target(OTHER_SOURCE), target(DataSourceCatalog.STARROCKS_SOURCE)),
            mock(Messages.class));

    @Test
    void sendsQueryToTargetOfItsDataSource() {
        assertThat(runner.run(query(DataSourceCatalog.STARROCKS_SOURCE)).executedSql())
                .isEqualTo(DataSourceCatalog.STARROCKS_SOURCE);
        assertThat(runner.run(query(OTHER_SOURCE)).executedSql())
                .isEqualTo(OTHER_SOURCE);
    }

    @Test
    void rejectsUnknownDataSource() {
        assertThatThrownBy(() -> runner.run(query("unknown"))).isInstanceOf(SqlQueryException.class);
    }

    private static SqlQuery query(String dataSourceCode) {
        return new SqlQuery(dataSourceCode, "select 1", Map.of(), SqlQuery.CHECK_TIMEOUT, 0);
    }

    private static SqlQueryTarget target(String code) {
        return new SqlQueryTarget() {
            @Override
            public String dataSourceCode() {
                return code;
            }

            @Override
            public SqlQueryResult run(SqlQuery query) {
                return new SqlQueryResult(List.of(), List.of(), code);
            }
        };
    }
}
