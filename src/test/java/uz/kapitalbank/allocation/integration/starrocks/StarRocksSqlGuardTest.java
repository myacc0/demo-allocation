package uz.kapitalbank.allocation.integration.starrocks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class StarRocksSqlGuardTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "select id as object_code, name as object_name from department",
            "-- отделы\nSELECT id AS object_code, name AS object_name FROM department",
            "/* комментарий */ select 1",
            "select /*+ SET_VAR(query_timeout=5) */ 1",
            "with d as (select 1 as x) select x from d",
            "select 'delete; drop' as object_code",
            "select `delete`, `set` from t",
            "select 'it''s', 'it\\'s', \"a\\\"b\" from t",
            "select replace(name, ';', ' ') from t",
            "select 1;",
            "select 1; -- конец"})
    void allowsSingleSelect(String sql) {
        assertThat(StarRocksSqlGuard.violation(sql)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "delete from department",
            "with x as (select 1) insert into t select * from x",
            "select * into outfile 'file:///tmp/x' from t",
            "/* select */ update t set a = 1",
            "show tables",
            "export table t to 's3://bucket/x'",
            "kill query 1",
            "select 1 from t where a = 1 # \n union all delete from t"})
    void rejectsEverythingExceptSelect(String sql) {
        assertThat(StarRocksSqlGuard.violation(sql)).isEqualTo(StarRocksSqlGuard.SELECT_ONLY);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "select 1; select 2",
            "select 1 # комментарий в MySQL, но не в StarRocks\n; select 2",
            // StarRocks reads \' as an escaped quote, so the literal ends before the second statement
            "select 'x\\' , '; select 2; -- '"})
    void rejectsSeveralStatements(String sql) {
        assertThat(StarRocksSqlGuard.violation(sql)).isEqualTo(StarRocksSqlGuard.SINGLE_STATEMENT);
    }

    @Test
    void rejectsEmptyQuery() {
        assertThat(StarRocksSqlGuard.violation(null)).isEqualTo(StarRocksSqlGuard.SELECT_ONLY);
        assertThat(StarRocksSqlGuard.violation("  ")).isEqualTo(StarRocksSqlGuard.SELECT_ONLY);
    }

    @Test
    void keepsUnterminatedLiteralAsCode() {
        assertThat(StarRocksSqlGuard.violation("select 'abc; drop table t")).isNotNull();
        assertThat(StarRocksSqlGuard.violation("select 1 /* ; drop table t")).isNotNull();
    }

    @Test
    void handlesLongLiteral() {
        assertThat(StarRocksSqlGuard.violation("select '" + "а".repeat(200_000) + "' as object_code")).isNull();
    }
}
