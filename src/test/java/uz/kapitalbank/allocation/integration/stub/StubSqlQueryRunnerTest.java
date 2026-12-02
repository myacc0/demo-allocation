package uz.kapitalbank.allocation.integration.stub;

import io.jmix.core.Messages;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class StubSqlQueryRunnerTest {

    DriverManagerDataSource dataSource = new DriverManagerDataSource("jdbc:hsqldb:mem:stub_runner", "sa", "");
    StubSqlQueryRunner runner = new StubSqlQueryRunner(dataSource, mock(Messages.class));

    @BeforeEach
    void setUp() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("drop table if exists atm");
        jdbc.execute("create table atm (terminal_id varchar(20), terminal_name varchar(100))");
        jdbc.update("insert into atm values ('1', 'Банкомат; update')");
    }

    @Test
    void returnsLowerCaseColumnsAndRows() {
        SqlQueryResult result = runner.run(query(
                "-- банкоматы\nselect terminal_id as OBJECT_CODE, terminal_name as object_name from atm where terminal_id = :id",
                Map.of("id", "1")));

        assertThat(result.columns()).containsExactly("object_code", "object_name");
        assertThat(result.rows()).singleElement()
                .satisfies(row -> assertThat(row).containsEntry("object_name", "Банкомат; update"));
        assertThat(result.executedSql()).contains(":id = 1");
    }

    @Test
    void reportsColumnsOfEmptyResult() {
        SqlQueryResult result = runner.run(query("select terminal_id as object_code from atm where 1 = 0", Map.of()));

        assertThat(result.columns()).containsExactly("object_code");
        assertThat(result.rows()).isEmpty();
    }

    @Test
    void allowsForbiddenWordsInsideLiterals() {
        SqlQueryResult result = runner.run(query("select 'delete; drop' as object_code from atm", Map.of()));

        assertThat(result.rows()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "delete from atm",
            "with x as (select 1 from atm) delete from atm",
            "select 1 from atm; select 2 from atm",
            "select terminal_id into copy_of_atm from atm",
            "/* select */ update atm set terminal_name = 'x'"})
    void rejectsEverythingExceptSingleSelect(String sql) {
        assertThatThrownBy(() -> runner.run(query(sql, Map.of()))).isInstanceOf(SqlQueryException.class);

        assertThat(new JdbcTemplate(dataSource).queryForObject("select count(*) from atm", Integer.class)).isEqualTo(1);
    }

    @Test
    void rejectsUnknownDataSource() {
        SqlQuery query = new SqlQuery("other", "select 1 from atm", Map.of(), SqlQuery.CHECK_TIMEOUT, 0);

        assertThatThrownBy(() -> runner.run(query)).isInstanceOf(SqlQueryException.class);
    }

    private static SqlQuery query(String sql, Map<String, Object> parameters) {
        return new SqlQuery(DataSourceCatalog.DEFAULT_SOURCE, sql, parameters, SqlQuery.CHECK_TIMEOUT, 0);
    }
}
