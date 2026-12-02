package uz.kapitalbank.allocation.engine;

import org.jspecify.annotations.Nullable;
import uz.kapitalbank.allocation.entity.StepStatus;

import java.math.BigDecimal;
import java.util.List;

/**
 * Outcome of a model calculation for a period.
 *
 * @param controlFailed {@code true} when a step distributed more than its donors had and the result was not saved
 * @param resultRows    number of saved result rows, {@code 0} when the result was not saved
 */
public record ModelRunResult(boolean controlFailed, long resultRows, List<StepOutcome> steps) {

    /**
     * Control figures of one step.
     */
    public record StepOutcome(int stepNo, String stepName, StepStatus status, long donors, long receivers,
                              BigDecimal amountSource, BigDecimal amountAllocated, BigDecimal amountUnallocated,
                              long durationMs, @Nullable String message) {

        public StepOutcome withMessage(String newMessage) {
            return new StepOutcome(stepNo, stepName, status, donors, receivers, amountSource, amountAllocated,
                    amountUnallocated, durationMs, newMessage);
        }
    }
}
