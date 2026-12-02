package uz.kapitalbank.allocation.view;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cross-field checks shared by detail views.
 */
public final class FormChecks {

    private static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(100);

    private FormChecks() {
    }

    public static boolean endsBeforeStart(@Nullable LocalDate startDate, @Nullable LocalDate endDate) {
        return startDate != null && endDate != null && endDate.isBefore(startDate);
    }

    public static boolean notPercent(@Nullable BigDecimal value) {
        return value == null || value.signum() < 0 || value.compareTo(MAX_PERCENT) > 0;
    }

    /**
     * @return the value without trailing zeros and with a decimal comma
     */
    public static String percent(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
