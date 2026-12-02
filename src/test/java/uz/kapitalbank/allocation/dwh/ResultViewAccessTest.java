package uz.kapitalbank.allocation.dwh;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ResultViewAccessTest {

    @Autowired
    DataSource dataSource;

    @Test
    void readerSeesResultViewOnly() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        assertThat(asReader(jdbc, "SELECT count(*) FROM alloc.v_alloc_result")).isTrue();
        assertThat(asReader(jdbc, "SELECT count(*) FROM alloc.alloc_result")).isFalse();
        assertThat(asReader(jdbc, "SELECT count(*) FROM alloc.metric")).isFalse();
    }

    private static boolean asReader(JdbcTemplate jdbc, String query) {
        return Boolean.TRUE.equals(jdbc.execute((ConnectionCallback<Boolean>) connection -> canRead(connection, query)));
    }

    private static boolean canRead(Connection connection, String query) throws SQLException {
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET LOCAL ROLE alloc_dwh_reader");
            statement.execute(query);
            return true;
        } catch (SQLException denied) {
            return false;
        } finally {
            connection.rollback();
            connection.setAutoCommit(autoCommit);
        }
    }
}
