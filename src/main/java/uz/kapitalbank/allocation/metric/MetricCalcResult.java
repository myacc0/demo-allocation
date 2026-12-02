package uz.kapitalbank.allocation.metric;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Outcome of a metric calculation for a period.
 *
 * @param rowsTotal   rows returned by the query or produced by the formula
 * @param rowsValid   rows that became metric values
 * @param rowsError   rows rejected with an error
 * @param preview     first rows: rejected ones first, then valid ones
 * @param executedSql executed query text, {@code null} for a formula
 */
public record MetricCalcResult(int rowsTotal, int rowsValid, int rowsError, List<PreviewRow> preview,
                               @Nullable String executedSql) {

    /**
     * Row of the calculation preview.
     */
    public record PreviewRow(@Nullable String objectCode, @Nullable String linkedObjectCode,
                             @Nullable String subjectCode, @Nullable LocalDate periodStart,
                             @Nullable BigDecimal value, @Nullable String error) {
    }
}
