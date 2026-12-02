package uz.kapitalbank.allocation.run;

import org.jspecify.annotations.Nullable;

/**
 * Result of a test run that changed nothing, as written to the journal.
 *
 * @param errorText reason of the failure, {@code null} for a successful run
 */
public record TestOutcome(@Nullable Long rowsTotal, @Nullable Long rowsError, @Nullable String executedSql,
                          @Nullable String errorText) {

    public static TestOutcome success(long rowsTotal, long rowsError, @Nullable String executedSql) {
        return new TestOutcome(rowsTotal, rowsError, executedSql, null);
    }

    public static TestOutcome failure(@Nullable String executedSql, String errorText) {
        return new TestOutcome(null, null, executedSql, errorText);
    }
}
